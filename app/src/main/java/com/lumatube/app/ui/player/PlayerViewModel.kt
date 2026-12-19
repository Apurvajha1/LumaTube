package com.lumatube.app.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lumatube.app.data.local.AccountStore
import com.lumatube.app.data.local.PlaylistEntity
import com.lumatube.app.data.local.SettingsDataStore
import com.lumatube.app.data.model.AppSettings
import com.lumatube.app.data.model.SubtitleOption
import com.lumatube.app.data.model.VideoDetails
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.data.model.VideoQualityStream
import com.lumatube.app.data.remote.ReturnYouTubeDislikeApi
import com.lumatube.app.data.remote.YouTubeAccountFeedApi
import com.lumatube.app.data.remote.YouTubeAuthExpiredException
import com.lumatube.app.data.repository.LibraryRepository
import com.lumatube.app.player.ActivePlayerState
import com.lumatube.app.player.PlayerController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PlayerViewModel(
    val playerController: PlayerController,
    private val libraryRepository: LibraryRepository,
    private val settingsDataStore: SettingsDataStore,
    private val accountFeedApi: YouTubeAccountFeedApi,
    private val accountStore: AccountStore,
    private val returnYouTubeDislikeApi: ReturnYouTubeDislikeApi? = null
) : ViewModel() {

    val playerState: StateFlow<ActivePlayerState> = playerController.state

    val settings: StateFlow<AppSettings> = settingsDataStore.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppSettings()
    )

    val playlists: StateFlow<List<PlaylistEntity>> = libraryRepository.playlists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    private val _likedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val likedVideoIds: StateFlow<Set<String>> = _likedVideoIds.asStateFlow()

    private val _dislikedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val dislikedVideoIds: StateFlow<Set<String>> = _dislikedVideoIds.asStateFlow()

    val isSubscribed: StateFlow<Boolean> = playerState
        .map { it.currentVideo?.channelUrl.orEmpty() }
        .flatMapLatest { channelUrl ->
            if (channelUrl.isBlank()) flowOf(false)
            else libraryRepository.observeIsSubscribed(channelUrl.substringAfterLast("/"), channelUrl)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val dislikeCount: StateFlow<Long?> = playerState
        .map { it.currentVideo?.id.orEmpty() }
        .flatMapLatest { videoId ->
            if (videoId.isBlank()) {
                flowOf<Long?>(null)
            } else {
                kotlinx.coroutines.flow.flow<Long?> {
                    emit(null)
                    if (accountStore.cachedCookie.isNotBlank()) {
                        viewModelScope.launch { accountFeedApi.reportPlaybackStart(videoId) }
                    }
                    emit(returnYouTubeDislikeApi?.getDislikeCount(videoId))
                    if (accountStore.cachedCookie.isNotBlank()) {
                        var lastReportedSec = -1L
                        while (true) {
                            kotlinx.coroutines.delay(30_000L)
                            val st = playerState.value
                            if (st.currentVideo?.id != videoId) break
                            val posSec = st.positionMs / 1000L
                            if (st.isPlaying && posSec > 5L && posSec != lastReportedSec) {
                                lastReportedSec = posSec
                                accountFeedApi.reportWatchtime(videoId, posSec)
                            }
                        }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val isWatchLater: StateFlow<Boolean> = playerState
        .map { it.currentVideo?.id.orEmpty() }
        .flatMapLatest { videoId ->
            if (videoId.isBlank()) flowOf(false)
            else libraryRepository.observeIsWatchLater(videoId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    fun toggleLike(video: VideoItem) {
        val currentlyLiked = _likedVideoIds.value.contains(video.id)
        if (currentlyLiked) {
            _likedVideoIds.update { it - video.id }
        } else {
            _likedVideoIds.update { it + video.id }
            _dislikedVideoIds.update { it - video.id }
        }
        if (accountStore.cachedCookie.isNotBlank()) {
            viewModelScope.launch {
                val res = if (currentlyLiked) {
                    accountFeedApi.removeLike(video.id)
                } else {
                    accountFeedApi.likeVideo(video.id)
                }
                res.onFailure { err ->
                    if (err is YouTubeAuthExpiredException) {
                        accountStore.updateSyncResult(err.message ?: "Session expired.", authExpired = true)
                    }
                }
            }
        }
    }

    fun toggleDislike(video: VideoItem) {
        val currentlyDisliked = _dislikedVideoIds.value.contains(video.id)
        if (currentlyDisliked) {
            _dislikedVideoIds.update { it - video.id }
        } else {
            _dislikedVideoIds.update { it + video.id }
            _likedVideoIds.update { it - video.id }
        }
        if (accountStore.cachedCookie.isNotBlank()) {
            viewModelScope.launch {
                val res = if (currentlyDisliked) {
                    accountFeedApi.removeLike(video.id)
                } else {
                    accountFeedApi.dislikeVideo(video.id)
                }
                res.onFailure { err ->
                    if (err is YouTubeAuthExpiredException) {
                        accountStore.updateSyncResult(err.message ?: "Session expired.", authExpired = true)
                    }
                }
            }
        }
    }

    fun toggleSubscribe() {
        val video = playerState.value.currentVideo ?: return
        val avatar = video.channelAvatarUrl.orEmpty()
        val channelId = video.channelUrl.substringAfterLast("/").ifBlank { video.channelName }
        val wasSubscribed = isSubscribed.value
        viewModelScope.launch {
            libraryRepository.toggleSubscription(
                channelId = channelId,
                channelName = video.channelName,
                channelUrl = video.channelUrl,
                avatarUrl = avatar,
                currentlySubscribed = wasSubscribed
            )
            if (accountStore.cachedCookie.isNotBlank() && channelId.startsWith("UC")) {
                if (wasSubscribed) {
                    accountFeedApi.unsubscribeChannel(channelId)
                } else {
                    accountFeedApi.subscribeChannel(channelId)
                }
            }
        }
    }

    fun toggleWatchLater() {
        val video = playerState.value.currentVideo ?: return
        viewModelScope.launch {
            libraryRepository.toggleWatchLater(video, isWatchLater.value)
        }
    }

    fun addVideoToPlaylist(playlistId: Long, video: VideoItem) {
        viewModelScope.launch {
            libraryRepository.addToPlaylist(playlistId, video)
        }
    }

    fun createPlaylistAndAdd(name: String, video: VideoItem) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = libraryRepository.createPlaylist(name)
            libraryRepository.addToPlaylist(id, video)
        }
    }

    fun getQualityOptions(details: VideoDetails): List<VideoQualityStream> =
        playerController.getAllQualityStreams(details)

    fun selectQuality(stream: VideoQualityStream) = playerController.selectQuality(stream)
    fun selectSubtitle(subtitle: SubtitleOption?) = playerController.selectSubtitle(subtitle)
    fun setSpeed(speed: Float) = playerController.setPlaybackSpeed(speed)
    fun toggleAudioOnly() = playerController.toggleAudioOnlyMode()
    fun toggleFocusMode() {
        viewModelScope.launch {
            settingsDataStore.setFocusModeEnabled(!settings.value.focusModeEnabled)
        }
    }

    class Factory(
        private val playerController: PlayerController,
        private val libraryRepository: LibraryRepository,
        private val settingsDataStore: SettingsDataStore,
        private val accountFeedApi: YouTubeAccountFeedApi,
        private val accountStore: AccountStore,
        private val returnYouTubeDislikeApi: ReturnYouTubeDislikeApi? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PlayerViewModel(playerController, libraryRepository, settingsDataStore, accountFeedApi, accountStore, returnYouTubeDislikeApi) as T
    }
}
