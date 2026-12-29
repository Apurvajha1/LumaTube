package com.lumatube.app.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumatube.app.data.local.SettingsDataStore
import com.lumatube.app.data.model.StartupTab
import com.lumatube.app.data.model.ThemeMode
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.data.remote.InnerTubeAuthClient
import com.lumatube.app.data.remote.YouTubeRepository
import com.lumatube.app.data.repository.LibraryRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HomeFeedTab(val label: String, val query: String? = null) {
    FOR_YOU("For You", null),
    TRENDING("Trending", null),
    SUBSCRIPTIONS("Subscriptions", null),
    MUSIC("Music", "new music videos 2026"),
    GAMING("Gaming", "gaming highlights walkthrough"),
    TECH("Tech", "latest tech reviews smartphones"),
    NEWS("News", "world news today"),
    LEARNING("Learning", "science documentary explained")
}

@Immutable
data class HomeUiState(
    val selectedTab: HomeFeedTab = HomeFeedTab.FOR_YOU,
    val videos: List<VideoItem> = emptyList(),
    val subscriptionCount: Int = 0,
    val compactCards: Boolean = false,
    val mutedKeywords: Set<String> = emptySet(),
    val mutedChannels: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.OLED_DARK,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val nextPageToken: String? = null,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val youTubeRepository: YouTubeRepository,
    private val libraryRepository: LibraryRepository,
    private val settingsDataStore: SettingsDataStore,
    private val innerTubeAuthClient: InnerTubeAuthClient? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val cache = mutableMapOf<HomeFeedTab, Pair<List<VideoItem>, String?>>()
    private var lastCookieHash: Int = 0
    private var lastForYouWasAuthFeed: Boolean = false

    init {
        viewModelScope.launch {
            libraryRepository.subscriptions.collect { subs ->
                _uiState.update { it.copy(subscriptionCount = subs.size) }
            }
        }
        viewModelScope.launch {
            settingsDataStore.settings.collect { settings ->
                _uiState.update {
                    it.copy(
                        compactCards = settings.compactCards,
                        mutedKeywords = settings.mutedKeywords,
                        mutedChannels = settings.mutedChannels,
                        themeMode = settings.themeMode
                    )
                }
            }
        }
        viewModelScope.launch {
            val initialSettings = settingsDataStore.settings.first()
            val initialTab = when (initialSettings.startupTab) {
                StartupTab.FOR_YOU -> HomeFeedTab.FOR_YOU
                StartupTab.TRENDING -> HomeFeedTab.TRENDING
                StartupTab.SUBSCRIPTIONS -> HomeFeedTab.SUBSCRIPTIONS
            }
            _uiState.update { it.copy(selectedTab = initialTab) }
            lastCookieHash = settingsDataStore.googleCookie.first().hashCode()
            loadTab(initialTab, refresh = false)

            // Refresh For You automatically when the user signs in or signs out
            settingsDataStore.googleCookie
                .distinctUntilChanged()
                .collect { cookie ->
                    val newHash = cookie.hashCode()
                    if (newHash != lastCookieHash) {
                        lastCookieHash = newHash
                        cache.remove(HomeFeedTab.FOR_YOU)
                        if (_uiState.value.selectedTab == HomeFeedTab.FOR_YOU) {
                            loadTab(HomeFeedTab.FOR_YOU, refresh = true)
                        }
                    }
                }
        }
    }

    fun selectTab(tab: HomeFeedTab) {
        if (_uiState.value.selectedTab == tab) return
        _uiState.update { it.copy(selectedTab = tab, errorMessage = null) }
        val cached = cache[tab]
        if (cached != null && cached.first.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    videos = filterVideos(cached.first),
                    nextPageToken = cached.second,
                    isLoading = false,
                    errorMessage = null
                )
            }
        } else {
            loadTab(tab, refresh = false)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
    }

    fun refresh() = loadTab(_uiState.value.selectedTab, refresh = true)
    fun retry() = loadTab(_uiState.value.selectedTab, refresh = false)

    fun loadMore() {
        val current = _uiState.value
        val tab = current.selectedTab
        if (tab == HomeFeedTab.SUBSCRIPTIONS || current.isLoadingMore) return
        val token = current.nextPageToken ?: return

        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            val result = when {
                tab == HomeFeedTab.FOR_YOU && lastForYouWasAuthFeed -> {
                    val cookie = settingsDataStore.googleCookie.first()
                    val client = innerTubeAuthClient
                    if (cookie.isNotBlank() && client != null) {
                        client.fetchHomeFeed(cookie, continuation = token)
                    } else {
                        youTubeRepository.getTrending(null)
                    }
                }
                tab == HomeFeedTab.FOR_YOU -> {
                    // Fetch more related recommendations from older history entries instead of dumping Trending
                    loadMoreRelatedFromHistory(token)
                }
                tab == HomeFeedTab.TRENDING -> youTubeRepository.getTrending(token)
                else -> youTubeRepository.getCategoryFeed(tab.query.orEmpty(), token)
            }

            result.onSuccess { paged ->
                val watchedIds = libraryRepository.watchHistory.first().map { it.videoId }.toSet()
                val existing = cache[tab]?.first.orEmpty()
                val incoming = if (tab == HomeFeedTab.FOR_YOU) {
                    paged.items.filterNot { it.id in watchedIds }
                } else {
                    paged.items
                }
                val merged = (existing + incoming).distinctBy { it.id }
                cache[tab] = merged to paged.nextPageToken
                _uiState.update {
                    it.copy(
                        videos = filterVideos(merged),
                        nextPageToken = paged.nextPageToken,
                        isLoadingMore = false
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    private suspend fun loadMoreRelatedFromHistory(offsetToken: String): Result<com.lumatube.app.data.model.PagedVideos> = runCatching {
        val offset = offsetToken.removePrefix("hist:").toIntOrNull() ?: 3
        val history = libraryRepository.watchHistory.first()
        val slice = history.drop(offset).take(3)
        if (slice.isEmpty()) return@runCatching com.lumatube.app.data.model.PagedVideos(emptyList(), null)

        val related = coroutineScope {
            slice.map { item ->
                async {
                    youTubeRepository.getVideoDetails("https://www.youtube.com/watch?v=${item.videoId}")
                        .getOrNull()
                        ?.relatedVideos
                        .orEmpty()
                }
            }.awaitAll().flatten()
        }
        val nextOffset = if (history.size > offset + 3) "hist:${offset + 3}" else null
        com.lumatube.app.data.model.PagedVideos(
            items = diversifyByChannel(related.distinctBy { it.id }),
            nextPageToken = nextOffset
        )
    }

    private fun filterVideos(items: List<VideoItem>): List<VideoItem> {
        val mutedKw = _uiState.value.mutedKeywords
        val mutedCh = _uiState.value.mutedChannels
        return items
            .distinctBy { it.id }
            .filterNot { it.isShort }
            .filterNot { video ->
                val titleLower = video.title.lowercase()
                val channelLower = video.channelName.lowercase()
                (mutedKw.isNotEmpty() && mutedKw.any { kw -> kw.isNotBlank() && titleLower.contains(kw) }) ||
                    (mutedCh.isNotEmpty() && mutedCh.any { ch -> ch.isNotBlank() && channelLower.contains(ch) })
            }
    }

    /** Prevents a single channel from dominating the For You feed. */
    private fun diversifyByChannel(items: List<VideoItem>, maxPerChannel: Int = 2): List<VideoItem> {
        val counts = mutableMapOf<String, Int>()
        val primary = mutableListOf<VideoItem>()
        val overflow = mutableListOf<VideoItem>()
        for (item in items) {
            val key = item.channelName.lowercase().ifBlank { item.channelUrl }
            val c = counts.getOrDefault(key, 0)
            if (c < maxPerChannel) {
                counts[key] = c + 1
                primary.add(item)
            } else {
                overflow.add(item)
            }
        }
        return primary + overflow
    }

    private suspend fun buildForYouFeed(refresh: Boolean): Result<Pair<List<VideoItem>, String?>> = runCatching {
        val cookie = settingsDataStore.googleCookie.first()
        val client = innerTubeAuthClient

        // 1. If signed in, sync latest YouTube app watch history into Room AND load real FEwhat_to_watch
        if (cookie.isNotBlank() && client != null) {
            runCatching {
                val localHistory = libraryRepository.watchHistory.first()
                if (refresh || localHistory.isEmpty()) {
                    client.importHistoryOnly(cookie, libraryRepository)
                }
            }

            val authFeed = client.fetchHomeFeed(cookie, continuation = null).getOrNull()
            if (authFeed != null && authFeed.items.isNotEmpty()) {
                lastForYouWasAuthFeed = true
                return@runCatching diversifyByChannel(authFeed.items.distinctBy { it.id }, maxPerChannel = 3) to authFeed.nextPageToken
            }
        }

        // 2. Graph-based recommendations from real watch history (including imported YouTube app history) + subscriptions
        lastForYouWasAuthFeed = false
        val history = libraryRepository.watchHistory.first()
        val subs = libraryRepository.subscriptions.first()
        val watchedIds = history.map { it.videoId }.toSet()

        if (history.isEmpty() && subs.isEmpty()) {
            val trending = youTubeRepository.getTrending(null).getOrNull()
                ?: throw IllegalStateException("Could not load recommendations.")
            return@runCatching trending.items to trending.nextPageToken
        }

        coroutineScope {
            val recentSeeds = history.take(4)
            val relatedDeferred = recentSeeds.map { entry ->
                async {
                    youTubeRepository.getVideoDetails("https://www.youtube.com/watch?v=${entry.videoId}")
                        .getOrNull()
                        ?.relatedVideos
                        .orEmpty()
                        .filterNot { it.isShort || it.id in watchedIds }
                        .take(10)
                }
            }

            val subFeedDeferred = async {
                if (subs.isNotEmpty()) {
                    youTubeRepository.getSubscriptionsFeed(subs.take(10).map { it.channelUrl })
                        .getOrNull()
                        .orEmpty()
                        .filterNot { it.isShort || it.id in watchedIds }
                        .take(12)
                } else {
                    emptyList()
                }
            }

            val relatedAll = relatedDeferred.awaitAll().flatten()
            val subVideos = subFeedDeferred.await()

            // Interleave real related videos (~70%) and fresh subscription uploads (~30%)
            val blended = buildList {
                val rList = diversifyByChannel(relatedAll.distinctBy { it.id }, maxPerChannel = 2)
                val sList = diversifyByChannel(subVideos.distinctBy { it.id }, maxPerChannel = 2)
                var ri = 0
                var si = 0
                while (ri < rList.size || si < sList.size) {
                    repeat(2) { if (ri < rList.size) add(rList[ri++]) }
                    if (si < sList.size) add(sList[si++])
                }
            }.distinctBy { it.id }

            if (blended.isNotEmpty()) {
                val nextToken = if (history.size > 4) "hist:4" else null
                blended to nextToken
            } else {
                val trending = youTubeRepository.getTrending(null).getOrNull()
                    ?: throw IllegalStateException("Could not load recommendations.")
                trending.items to trending.nextPageToken
            }
        }
    }

    private fun loadTab(tab: HomeFeedTab, refresh: Boolean) {
        val hasCache = cache[tab]?.first?.isNotEmpty() == true
        _uiState.update {
            it.copy(
                isLoading = !refresh && !hasCache,
                isRefreshing = refresh,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            when (tab) {
                HomeFeedTab.FOR_YOU -> {
                    buildForYouFeed(refresh)
                        .onSuccess { (items, token) ->
                            cache[tab] = items to token
                            if (_uiState.value.selectedTab == tab) {
                                _uiState.update {
                                    it.copy(
                                        videos = filterVideos(items),
                                        nextPageToken = token,
                                        isLoading = false,
                                        isRefreshing = false,
                                        errorMessage = null
                                    )
                                }
                            }
                        }
                        .onFailure { err ->
                            if (_uiState.value.selectedTab == tab) {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        isRefreshing = false,
                                        errorMessage = err.localizedMessage ?: "Failed to load For You feed."
                                    )
                                }
                            }
                        }
                }

                HomeFeedTab.SUBSCRIPTIONS -> {
                    val urls = libraryRepository.subscriptions.first().map { it.channelUrl }
                    if (urls.isEmpty()) {
                        cache[tab] = emptyList<VideoItem>() to null
                        if (_uiState.value.selectedTab == tab) {
                            _uiState.update {
                                it.copy(videos = emptyList(), nextPageToken = null, isLoading = false, isRefreshing = false)
                            }
                        }
                        return@launch
                    }

                    val localSubs = youTubeRepository.getSubscriptionsFeed(urls).getOrNull().orEmpty().distinctBy { it.id }
                    cache[tab] = localSubs to null
                    if (_uiState.value.selectedTab == tab) {
                        _uiState.update {
                            it.copy(
                                videos = filterVideos(localSubs),
                                nextPageToken = null,
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = if (localSubs.isEmpty()) "Could not refresh subscriptions." else null
                            )
                        }
                    }
                }

                HomeFeedTab.TRENDING -> {
                    youTubeRepository.getTrending(null)
                        .onSuccess { paged ->
                            cache[tab] = paged.items to paged.nextPageToken
                            if (_uiState.value.selectedTab == tab) {
                                _uiState.update {
                                    it.copy(
                                        videos = filterVideos(paged.items),
                                        nextPageToken = paged.nextPageToken,
                                        isLoading = false,
                                        isRefreshing = false,
                                        errorMessage = null
                                    )
                                }
                            }
                        }
                        .onFailure { err ->
                            if (_uiState.value.selectedTab == tab) {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        isRefreshing = false,
                                        errorMessage = err.localizedMessage ?: "Failed to load Trending feed."
                                    )
                                }
                            }
                        }
                }

                else -> {
                    youTubeRepository.getCategoryFeed(tab.query.orEmpty(), null)
                        .onSuccess { paged ->
                            cache[tab] = paged.items to paged.nextPageToken
                            if (_uiState.value.selectedTab == tab) {
                                _uiState.update {
                                    it.copy(
                                        videos = filterVideos(paged.items),
                                        nextPageToken = paged.nextPageToken,
                                        isLoading = false,
                                        isRefreshing = false,
                                        errorMessage = null
                                    )
                                }
                            }
                        }
                        .onFailure { err ->
                            if (_uiState.value.selectedTab == tab) {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        isRefreshing = false,
                                        errorMessage = err.localizedMessage ?: "Failed to load ${tab.label}."
                                    )
                                }
                            }
                        }
                }
            }
        }
    }

    class Factory(
        private val youTubeRepository: YouTubeRepository,
        private val libraryRepository: LibraryRepository,
        private val settingsDataStore: SettingsDataStore,
        private val innerTubeAuthClient: InnerTubeAuthClient? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(youTubeRepository, libraryRepository, settingsDataStore, innerTubeAuthClient) as T
    }
}
