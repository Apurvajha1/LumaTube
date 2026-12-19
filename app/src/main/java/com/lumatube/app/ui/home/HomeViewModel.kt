package com.lumatube.app.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumatube.app.data.local.SettingsDataStore
import com.lumatube.app.data.model.SearchFilter
import com.lumatube.app.data.model.StartupTab
import com.lumatube.app.data.model.ThemeMode
import com.lumatube.app.data.model.VideoItem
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
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val cache = mutableMapOf<HomeFeedTab, Pair<List<VideoItem>, String?>>()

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
            val result = if (tab == HomeFeedTab.TRENDING || tab == HomeFeedTab.FOR_YOU) {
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

    private suspend fun buildForYouFeed(): Result<Pair<List<VideoItem>, String?>> = runCatching {
        val history = libraryRepository.watchHistory.first().take(6)
        val searches = libraryRepository.searchHistory.first().take(3)
        val subs = libraryRepository.subscriptions.first().take(3)

        val watchedIds = history.map { it.videoId }.toSet()
        val seedQueries = buildList {
            history.map { it.channelName }.filter { it.isNotBlank() }.distinct().take(2).forEach { add(it) }
            searches.map { it.query }.filter { it.isNotBlank() }.forEach { add(it) }
            subs.map { it.channelName }.filter { it.isNotBlank() }.forEach { add(it) }
        }.distinct().take(4)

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
            finalItems to trending?.nextPageToken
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
        private val settingsDataStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(youTubeRepository, libraryRepository, settingsDataStore) as T
    }
}
