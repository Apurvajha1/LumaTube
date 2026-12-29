package com.lumatube.app.ui.channel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumatube.app.data.model.ChannelDetails
import com.lumatube.app.data.remote.YouTubeRepository
import com.lumatube.app.data.repository.LibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ChannelUiState(
    val channel: ChannelDetails? = null,
    val isSubscribed: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
)

class ChannelViewModel(
    private val channelUrl: String,
    private val youTubeRepository: YouTubeRepository,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChannelUiState())
    val uiState: StateFlow<ChannelUiState> = _uiState.asStateFlow()

    init {
        loadChannel()
    }

    fun loadChannel() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            youTubeRepository.getChannelDetails(channelUrl, null)
                .onSuccess { details ->
                    _uiState.update {
                        it.copy(channel = details, isLoading = false, errorMessage = null)
                    }
                    launch {
                        libraryRepository.observeIsSubscribed(details.id, details.url).collect { sub ->
                            _uiState.update { it.copy(isSubscribed = sub) }
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Failed to load channel."
                        )
                    }
                }
        }
    }

    fun loadMore() {
        val current = _uiState.value.channel ?: return
        val token = current.nextPageToken ?: return
        if (_uiState.value.isLoadingMore) return
        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            youTubeRepository.getChannelDetails(channelUrl, token)
                .onSuccess { more ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            channel = current.copy(
                                videos = (current.videos + more.videos).distinctBy { v -> v.id },
                                nextPageToken = more.nextPageToken
                            )
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingMore = false) }
                }
        }
    }

    fun toggleSubscribe() {
        val details = _uiState.value.channel ?: return
        viewModelScope.launch {
            libraryRepository.toggleSubscription(
                channelId = details.id,
                channelName = details.name,
                channelUrl = details.url,
                avatarUrl = details.avatarUrl,
                currentlySubscribed = _uiState.value.isSubscribed
            )
        }
    }

    class Factory(
        private val channelUrl: String,
        private val youTubeRepository: YouTubeRepository,
        private val libraryRepository: LibraryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ChannelViewModel(channelUrl, youTubeRepository, libraryRepository) as T
    }
}
