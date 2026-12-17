package com.lumatube.app.ui.search

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumatube.app.data.model.ChannelSearchItem
import com.lumatube.app.data.model.PlaylistSearchItem
import com.lumatube.app.data.model.SearchFilter
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.data.remote.YouTubeRepository
import com.lumatube.app.data.repository.LibraryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class SearchUiState(
    val query: String = "",
    val activeFilter: SearchFilter = SearchFilter.VIDEOS,
    val suggestions: List<String> = emptyList(),
    val history: List<String> = emptyList(),
    val hasSearched: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val videos: List<VideoItem> = emptyList(),
    val channels: List<ChannelSearchItem> = emptyList(),
    val playlists: List<PlaylistSearchItem> = emptyList(),
    val nextPageToken: String? = null
)

class SearchViewModel(
    private val youTubeRepository: YouTubeRepository,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var suggestionJob: Job? = null
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            libraryRepository.searchHistory.collect { items ->
                _uiState.update { it.copy(history = items.map { h -> h.query }) }
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        suggestionJob?.cancel()
        if (newQuery.isBlank()) {
            _uiState.update { it.copy(suggestions = emptyList(), hasSearched = false, errorMessage = null) }
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(280L)
            val list = youTubeRepository.getSearchSuggestions(newQuery.trim())
            _uiState.update { it.copy(suggestions = list.take(8)) }
        }
    }

    fun selectFilter(filter: SearchFilter) {
        if (_uiState.value.activeFilter == filter) return
        _uiState.update { it.copy(activeFilter = filter) }
        if (_uiState.value.hasSearched && _uiState.value.query.isNotBlank()) {
            submitSearch(_uiState.value.query)
        }
    }

    fun submitSearch(queryOverride: String? = null) {
        val q = (queryOverride ?: _uiState.value.query).trim()
        if (q.isEmpty()) return
        suggestionJob?.cancel()
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                query = q,
                suggestions = emptyList(),
                hasSearched = true,
                isLoading = true,
                errorMessage = null,
                videos = emptyList(),
                channels = emptyList(),
                playlists = emptyList(),
                nextPageToken = null
            )
        }
        searchJob = viewModelScope.launch {
            libraryRepository.addSearchQuery(q)
            youTubeRepository.search(q, _uiState.value.activeFilter, null)
                .onSuccess { results ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            videos = results.videos,
                            channels = results.channels,
                            playlists = results.playlists,
                            nextPageToken = results.nextPageToken
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Search failed. Please try again."
                        )
                    }
                }
        }
    }

    fun loadMore() {
        val st = _uiState.value
        if (st.isLoadingMore || st.nextPageToken == null || st.query.isBlank()) return
        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            youTubeRepository.search(st.query, st.activeFilter, st.nextPageToken)
                .onSuccess { results ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            videos = (it.videos + results.videos).distinctBy { v -> v.id },
                            channels = (it.channels + results.channels).distinctBy { c -> c.url },
                            playlists = (it.playlists + results.playlists).distinctBy { p -> p.url },
                            nextPageToken = results.nextPageToken
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingMore = false) }
                }
        }
    }

    fun deleteHistoryItem(query: String) {
        viewModelScope.launch { libraryRepository.deleteSearchQuery(query) }
    }

    fun clearHistory() {
        viewModelScope.launch { libraryRepository.clearSearchHistory() }
    }

    class Factory(
        private val youTubeRepository: YouTubeRepository,
        private val libraryRepository: LibraryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SearchViewModel(youTubeRepository, libraryRepository) as T
    }
}
