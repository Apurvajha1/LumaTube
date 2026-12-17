package com.lumatube.app.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.data.remote.YouTubeRepository
import com.lumatube.app.data.repository.LibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HomeFeedTab(val label: String) {
    TRENDING("Trending"),
    SUBSCRIPTIONS("Subscriptions")
}

@Immutable
data class HomeUiState(
    val selectedTab: HomeFeedTab = HomeFeedTab.TRENDING,
    val videos: List<VideoItem> = emptyList(),
    val subscriptionCount: Int = 0,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val nextPageToken: String? = null,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val youTubeRepository: YouTubeRepository,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var cachedTrending: List<VideoItem> = emptyList()
    private var cachedTrendingNext: String? = null
    private var cachedSubs: List<VideoItem> = emptyList()

    init {
        viewModelScope.launch {
            libraryRepository.subscriptions.collect { subs ->
                _uiState.update { it.copy(subscriptionCount = subs.size) }
            }
        }
        loadTrending(refresh = false)
    }

    fun selectTab(tab: HomeFeedTab) {
        if (_uiState.value.selectedTab == tab) return
        _uiState.update { it.copy(selectedTab = tab, errorMessage = null) }
        when (tab) {
            HomeFeedTab.TRENDING -> {
                if (cachedTrending.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            videos = cachedTrending,
                            nextPageToken = cachedTrendingNext,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                } else {
                    loadTrending(refresh = false)
                }
            }
            HomeFeedTab.SUBSCRIPTIONS -> {
                if (cachedSubs.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            videos = cachedSubs,
                            nextPageToken = null,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                } else {
                    loadSubscriptions(refresh = false)
                }
            }
        }
    }

    fun refresh() {
        when (_uiState.value.selectedTab) {
            HomeFeedTab.TRENDING -> loadTrending(refresh = true)
            HomeFeedTab.SUBSCRIPTIONS -> loadSubscriptions(refresh = true)
        }
    }

    fun retry() {
        when (_uiState.value.selectedTab) {
            HomeFeedTab.TRENDING -> loadTrending(refresh = false)
            HomeFeedTab.SUBSCRIPTIONS -> loadSubscriptions(refresh = false)
        }
    }

    fun loadMore() {
        val current = _uiState.value
        if (current.selectedTab != HomeFeedTab.TRENDING || current.isLoadingMore || current.nextPageToken == null) return
        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            youTubeRepository.getTrending(current.nextPageToken)
                .onSuccess { paged ->
                    val merged = (cachedTrending + paged.items).distinctBy { it.id }
                    cachedTrending = merged
                    cachedTrendingNext = paged.nextPageToken
                    _uiState.update {
                        it.copy(
                            videos = merged,
                            nextPageToken = paged.nextPageToken,
                            isLoadingMore = false
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingMore = false) }
                }
        }
    }

    private fun loadTrending(refresh: Boolean) {
        _uiState.update {
            it.copy(
                isLoading = !refresh && cachedTrending.isEmpty(),
                isRefreshing = refresh,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            youTubeRepository.getTrending(pageToken = null)
                .onSuccess { paged ->
                    cachedTrending = paged.items
                    cachedTrendingNext = paged.nextPageToken
                    if (_uiState.value.selectedTab == HomeFeedTab.TRENDING) {
                        _uiState.update {
                            it.copy(
                                videos = paged.items,
                                nextPageToken = paged.nextPageToken,
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = null
                            )
                        }
                    }
                }
                .onFailure { err ->
                    if (_uiState.value.selectedTab == HomeFeedTab.TRENDING) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = err.localizedMessage ?: "Failed to load trending feed."
                            )
                        }
                    }
                }
        }
    }

    private fun loadSubscriptions(refresh: Boolean) {
        _uiState.update {
            it.copy(
                isLoading = !refresh && cachedSubs.isEmpty(),
                isRefreshing = refresh,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            val urls = libraryRepository.subscriptions.first().map { it.channelUrl }
            if (urls.isEmpty()) {
                cachedSubs = emptyList()
                if (_uiState.value.selectedTab == HomeFeedTab.SUBSCRIPTIONS) {
                    _uiState.update {
                        it.copy(
                            videos = emptyList(),
                            nextPageToken = null,
                            isLoading = false,
                            isRefreshing = false
                        )
                    }
                }
                return@launch
            }
            youTubeRepository.getSubscriptionsFeed(urls)
                .onSuccess { items ->
                    cachedSubs = items
                    if (_uiState.value.selectedTab == HomeFeedTab.SUBSCRIPTIONS) {
                        _uiState.update {
                            it.copy(
                                videos = items,
                                nextPageToken = null,
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = null
                            )
                        }
                    }
                }
                .onFailure { err ->
                    if (_uiState.value.selectedTab == HomeFeedTab.SUBSCRIPTIONS) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = err.localizedMessage ?: "Failed to refresh subscriptions."
                            )
                        }
                    }
                }
        }
    }

    class Factory(
        private val youTubeRepository: YouTubeRepository,
        private val libraryRepository: LibraryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(youTubeRepository, libraryRepository) as T
    }
}
