package com.lumatube.app.ui.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumatube.app.data.local.PlaylistEntity
import com.lumatube.app.data.local.PlaylistItemEntity
import com.lumatube.app.data.local.SubscriptionEntity
import com.lumatube.app.data.local.WatchHistoryEntity
import com.lumatube.app.data.local.WatchLaterEntity
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.data.repository.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryTab(val label: String) {
    SUBSCRIPTIONS("Subscriptions"),
    HISTORY("History"),
    WATCH_LATER("Watch Later"),
    PLAYLISTS("Playlists")
}

@Immutable
data class LibraryUiState(
    val subscriptions: List<SubscriptionEntity> = emptyList(),
    val history: List<WatchHistoryEntity> = emptyList(),
    val watchLater: List<WatchLaterEntity> = emptyList(),
    val playlists: List<PlaylistEntity> = emptyList(),
    val playlistItemsMap: Map<Long, List<PlaylistItemEntity>> = emptyMap()
)

class LibraryViewModel(
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    val uiState: StateFlow<LibraryUiState> = combine(
        libraryRepository.subscriptions,
        libraryRepository.watchHistory,
        libraryRepository.watchLater,
        libraryRepository.playlists,
        libraryRepository.allPlaylistItems
    ) { subs, history, watchLater, playlists, allItems ->
        LibraryUiState(
            subscriptions = subs,
            history = history,
            watchLater = watchLater,
            playlists = playlists,
            playlistItemsMap = allItems.groupBy { it.playlistId }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = LibraryUiState()
    )

    fun unsubscribe(entity: SubscriptionEntity) {
        viewModelScope.launch {
            libraryRepository.toggleSubscription(
                channelId = entity.channelId,
                channelName = entity.channelName,
                channelUrl = entity.channelUrl,
                avatarUrl = entity.avatarUrl,
                currentlySubscribed = true
            )
        }
    }

    fun removeFromHistory(videoId: String) {
        viewModelScope.launch { libraryRepository.removeFromHistory(videoId) }
    }

    fun clearHistory() {
        viewModelScope.launch { libraryRepository.clearHistory() }
    }

    fun removeFromWatchLater(video: VideoItem) {
        viewModelScope.launch { libraryRepository.toggleWatchLater(video, currentlySaved = true) }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { libraryRepository.createPlaylist(name) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { libraryRepository.deletePlaylist(playlistId) }
    }

    fun removeFromPlaylist(playlistId: Long, videoId: String) {
        viewModelScope.launch { libraryRepository.removeFromPlaylist(playlistId, videoId) }
    }

    class Factory(
        private val libraryRepository: LibraryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LibraryViewModel(libraryRepository) as T
    }
}
