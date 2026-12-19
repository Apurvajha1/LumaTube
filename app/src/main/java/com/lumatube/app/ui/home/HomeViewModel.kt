package com.lumatube.app.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumatube.app.data.local.AccountStore
import com.lumatube.app.data.local.SettingsDataStore
import com.lumatube.app.data.model.SearchFilter
import com.lumatube.app.data.model.StartupTab
import com.lumatube.app.data.model.ThemeMode
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.data.remote.YouTubeAccountFeedApi
import com.lumatube.app.data.remote.YouTubeAuthExpiredException
import com.lumatube.app.data.remote.YouTubeRepository
import com.lumatube.app.data.repository.LibraryRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val isSignedIn: Boolean = false,
    val isUsingAccountFeed: Boolean = false,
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
    private val accountStore: AccountStore,
    private val accountFeedApi: YouTubeAccountFeedApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val cache = mutableMapOf<HomeFeedTab, Pair<List<VideoItem>, String?>>()
    private var lastSignedInState: Boolean? = null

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
            loadTab(initialTab, refresh = false)

            accountStore.session.collect { session ->
                val changed = lastSignedInState != null && lastSignedInState != session.isSignedIn
                lastSignedInState = session.isSignedIn
                _uiState.update { it.copy(isSignedIn = session.isSignedIn) }
                if (changed) {
                    cache.remove(HomeFeedTab.FOR_YOU)
                    cache.remove(HomeFeedTab.SUBSCRIPTIONS)
                    val cur = _uiState.value.selectedTab
                    if (cur == HomeFeedTab.FOR_YOU || cur == HomeFeedTab.SUBSCRIPTIONS) {
                        loadTab(cur, refresh = true)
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
        if (tab == HomeFeedTab.SUBSCRIPTIONS || current.isLoadingMore || current.nextPageToken == null) return
        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            val result = if (tab == HomeFeedTab.FOR_YOU && current.isUsingAccountFeed) {
                accountFeedApi.fetchPersonalizedHomeFeedPaged(current.nextPageToken)
                    .map { paged -> com.lumatube.app.data.model.PagedVideos(paged.items, paged.continuation) }
            } else if (tab == HomeFeedTab.TRENDING || tab == HomeFeedTab.FOR_YOU) {
                youTubeRepository.getTrending(current.nextPageToken)
            } else {
                youTubeRepository.getCategoryFeed(tab.query.orEmpty(), current.nextPageToken)
            }
            result.onSuccess { paged ->
                val existing = cache[tab]?.first.orEmpty()
                val merged = (existing + paged.items).distinctBy { it.id }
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

    private suspend fun buildForYouFeed(): Result<Triple<List<VideoItem>, String?, Boolean>> = runCatching {
        val signedIn = accountStore.cachedCookie.isNotBlank()
        if (signedIn) {
            val pagedRes = accountFeedApi.fetchPersonalizedHomeFeedPaged(continuation = null)
            pagedRes.onSuccess { paged ->
                if (paged.items.isNotEmpty()) {
                    return@runCatching Triple(paged.items.distinctBy { it.id }, paged.continuation, true)
                }
            }.onFailure { err ->
                if (err is YouTubeAuthExpiredException) {
                    accountStore.updateSyncResult(err.message ?: "Session expired.", authExpired = true)
                    throw err
                }
            }
            throw IllegalStateException("Could not load your YouTube For You feed. Pull to refresh or sign in again.")
        }

        val history = libraryRepository.watchHistory.first().take(5)
        val searches = libraryRepository.searchHistory.first().take(2)
        val subs = libraryRepository.subscriptions.first().take(2)

        val watchedIds = history.map { it.videoId }.toSet()
        val seedQueries = buildList {
            history.map { it.channelName }.filter { it.isNotBlank() }.distinct().take(2).forEach { add(it) }
            searches.map { it.query }.filter { it.isNotBlank() }.forEach { add(it) }
            subs.map { it.channelName }.filter { it.isNotBlank() }.forEach { add(it) }
        }.distinct().take(3)

        coroutineScope {
            val trendingDeferred = async { youTubeRepository.getTrending(null).getOrNull() }
            val personalizedDeferred = seedQueries.map { q ->
                async {
                    youTubeRepository.search(q, SearchFilter.VIDEOS, null)
                        .getOrNull()
                        ?.videos
                        .orEmpty()
                        .take(8)
                }
            }

            val trending = trendingDeferred.await()
            val personalized = personalizedDeferred.awaitAll().flatten()
                .filterNot { watchedIds.contains(it.id) }

            val blended = buildList {
                val pList = personalized.distinctBy { it.id }
                val tList = trending?.items.orEmpty()
                val maxLen = maxOf(pList.size, tList.size)
                for (i in 0 until maxLen) {
                    if (i < pList.size) add(pList[i])
                    if (i < tList.size) add(tList[i])
                }
            }.distinctBy { it.id }

            val finalItems = if (blended.isNotEmpty()) blended else trending?.items.orEmpty()
            if (finalItems.isEmpty()) throw IllegalStateException("Could not load recommendations.")
            Triple(finalItems, trending?.nextPageToken, false)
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
                    buildForYouFeed()
                        .onSuccess { (items, token, fromAccount) ->
                            cache[tab] = items to token
                            if (_uiState.value.selectedTab == tab) {
                                _uiState.update {
                                    it.copy(
                                        videos = filterVideos(items),
                                        nextPageToken = token,
                                        isUsingAccountFeed = fromAccount,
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
                    val signedIn = accountStore.cachedCookie.isNotBlank()
                    val remoteSubs = if (signedIn) {
                        accountFeedApi.fetchSubscriptionsFeed().getOrNull().orEmpty()
                    } else emptyList()

                    if (urls.isEmpty() && remoteSubs.isEmpty()) {
                        cache[tab] = emptyList<VideoItem>() to null
                        if (_uiState.value.selectedTab == tab) {
                            _uiState.update {
                                it.copy(videos = emptyList(), nextPageToken = null, isLoading = false, isRefreshing = false)
                            }
                        }
                        return@launch
                    }

                    val localSubs = if (urls.isNotEmpty()) {
                        youTubeRepository.getSubscriptionsFeed(urls).getOrNull().orEmpty()
                    } else emptyList()
                    val merged = (remoteSubs + localSubs).distinctBy { it.id }

                    cache[tab] = merged to null
                    if (_uiState.value.selectedTab == tab) {
                        _uiState.update {
                            it.copy(
                                videos = filterVideos(merged),
                                nextPageToken = null,
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = if (merged.isEmpty()) "Could not refresh subscriptions." else null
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
        private val accountStore: AccountStore,
        private val accountFeedApi: YouTubeAccountFeedApi
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(youTubeRepository, libraryRepository, settingsDataStore, accountStore, accountFeedApi) as T
    }
}
