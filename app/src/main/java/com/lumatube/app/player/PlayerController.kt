package com.lumatube.app.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import android.os.SystemClock
import androidx.media3.common.PlaybackParameters
import androidx.media3.datasource.HttpDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.lumatube.app.core.media.EqualizerManager
import com.lumatube.app.core.media.NetworkLoadControlFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import com.lumatube.app.data.local.SettingsDataStore
import com.lumatube.app.data.model.AppSettings
import com.lumatube.app.data.model.AudioStreamOption
import com.lumatube.app.data.model.SponsorSegment
import com.lumatube.app.data.model.SubtitleOption
import com.lumatube.app.data.model.VideoDetails
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.data.model.VideoQualityStream
import com.lumatube.app.data.remote.OkHttpDownloader
import com.lumatube.app.data.remote.SponsorBlockApi
import com.lumatube.app.data.remote.YouTubeRepository
import com.lumatube.app.data.repository.LibraryRepository
import com.lumatube.app.util.NetworkUtils
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

@Immutable
data class ActivePlayerState(
    val currentVideo: VideoItem? = null,
    val videoDetails: VideoDetails? = null,
    val isExpanded: Boolean = false,
    val isLoadingStream: Boolean = false,
    val errorMessage: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val audioOnlyMode: Boolean = false,
    val selectedQualityLabel: String = "Auto",
    val selectedSubtitle: SubtitleOption? = null,
    val selectedAudioTrack: AudioStreamOption? = null,
    val queue: List<VideoItem> = emptyList(),
    val sponsorSegments: List<SponsorSegment> = emptyList(),
    val activeSponsorSegment: SponsorSegment? = null,
    val lastSkippedMessage: String? = null,
    val isInPipMode: Boolean = false,
    val lastSeekOriginMs: Long? = null,
    val abRepeatStartMs: Long? = null,
    val abRepeatEndMs: Long? = null
)

@OptIn(UnstableApi::class)
class PlayerController(
    private val context: Context,
    okHttpClient: OkHttpClient,
    private val youTubeRepository: YouTubeRepository,
    private val sponsorBlockApi: SponsorBlockApi,
    private val libraryRepository: LibraryRepository,
    private val settingsDataStore: SettingsDataStore,
    private val onVideoPlayed: (String) -> Unit = {}
) {
    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        _state.update {
            it.copy(
                isLoadingStream = false,
                isBuffering = false,
                errorMessage = throwable.localizedMessage ?: "Playback error. Tap Retry."
            )
        }
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    private val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
        .setUserAgent(OkHttpDownloader.DEFAULT_USER_AGENT)
        .setDefaultRequestProperties(
            mapOf(
                "Accept" to "*/*",
                "Origin" to "https://www.youtube.com",
                "Referer" to "https://www.youtube.com/"
            )
        )

    private var currentSettings: AppSettings = AppSettings()
    private val skippedSegmentIds = mutableSetOf<String>()
    private var loadJob: Job? = null
    private var tickerJob: Job? = null
    private var undoSeekJob: Job? = null
    private var lastSavedPositionMs: Long = -1L
    private var fallbackAttempt: Int = 0
    private var recoveryJob: Job? = null
    private var recoveryRetryCount: Int = 0
    private var stablePlaybackStartMs: Long = 0L

    @Volatile
    var allowBackgroundPlayback: Boolean = true
        private set

    private val equalizerManager = EqualizerManager()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setLoadControl(NetworkLoadControlFactory.create(context))
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()

    private val _state = MutableStateFlow(ActivePlayerState())
    val state: StateFlow<ActivePlayerState> = _state.asStateFlow()

    init {
        scope.launch {
            settingsDataStore.settings.collect { settings ->
                currentSettings = settings
                allowBackgroundPlayback = settings.backgroundPlayback
                equalizerManager.attachToAudioSession(exoPlayer.audioSessionId)
                equalizerManager.setLoudnessBoostEnabled(settings.loudnessBoostEnabled)
                val spd = _state.value.playbackSpeed
                val targetPitch = if (settings.pitchCorrection) 1f else spd
                if (exoPlayer.playbackParameters.pitch != targetPitch || exoPlayer.playbackParameters.speed != spd) {
                    exoPlayer.playbackParameters = PlaybackParameters(spd, targetPitch)
                }
            }
        }

        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val duration = exoPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: _state.value.durationMs
                if (playbackState == Player.STATE_READY) {
                    if (stablePlaybackStartMs == 0L) stablePlaybackStartMs = SystemClock.elapsedRealtime()
                    _state.update { it.copy(errorMessage = null, isBuffering = false, durationMs = duration) }
                } else {
                    _state.update { it.copy(isBuffering = buffering, durationMs = duration) }
                }
                if (playbackState == Player.STATE_ENDED && currentSettings.autoPlayNext) {
                    playNextInQueue()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val activeVideo = _state.value.currentVideo
                val httpStatus = (error.cause as? HttpDataSource.InvalidResponseCodeException)?.responseCode
                val isRecoverableHttp = httpStatus == 403 || httpStatus == 410 ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
                val isTransientNetwork =
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED

                if (activeVideo != null &&
                    (isRecoverableHttp || isTransientNetwork) &&
                    recoveryRetryCount < 3 &&
                    NetworkUtils.isNetworkValidated(context)
                ) {
                    val savedPos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val savedPlayWhenReady = exoPlayer.playWhenReady
                    val savedAudioTrack = _state.value.selectedAudioTrack
                    val savedSubtitle = _state.value.selectedSubtitle
                    val attempt = ++recoveryRetryCount
                    val backoffMs = 1000L shl (attempt - 1) // 1s -> 2s -> 4s
                    recoveryJob?.cancel()
                    recoveryJob = scope.launch {
                        _state.update { it.copy(isBuffering = true, errorMessage = null) }
                        delay(backoffMs)
                        if (_state.value.currentVideo?.id != activeVideo.id) return@launch
                        val refreshed = withContext(Dispatchers.IO) {
                            youTubeRepository.getVideoDetails(activeVideo.videoUrl)
                        }
                        refreshed.onSuccess { freshDetails ->
                            if (_state.value.currentVideo?.id != activeVideo.id) return@onSuccess
                            val preferredHeight = if (NetworkUtils.isOnWifi(context)) {
                                currentSettings.wifiQuality.heightPx
                            } else {
                                currentSettings.mobileQuality.heightPx
                            }
                            val chosenVideo = pickBestVideoStream(freshDetails, preferredHeight)
                            val matchedAudio = savedAudioTrack?.let { prev ->
                                freshDetails.audioStreams.firstOrNull {
                                    (prev.trackId.isNotBlank() && it.trackId == prev.trackId) ||
                                        it.languageCode == prev.languageCode
                                }
                            }
                            val matchedSub = savedSubtitle?.let { prev ->
                                freshDetails.subtitles.firstOrNull { it.languageCode == prev.languageCode }
                            }
                            _state.update {
                                it.copy(
                                    videoDetails = freshDetails,
                                    selectedAudioTrack = matchedAudio ?: freshDetails.audioStreams.firstOrNull(),
                                    selectedSubtitle = matchedSub,
                                    errorMessage = null
                                )
                            }
                            exoPlayer.playWhenReady = savedPlayWhenReady
                            prepareSource(
                                details = freshDetails,
                                quality = chosenVideo,
                                subtitle = matchedSub,
                                audioOnly = _state.value.audioOnlyMode,
                                startPositionMs = savedPos,
                                explicitAudioTrack = matchedAudio
                            )
                        }.onFailure {
                            if (attempt >= 3) {
                                _state.update {
                                    it.copy(
                                        isBuffering = false,
                                        isPlaying = false,
                                        errorMessage = "${error.errorCodeName}: Stream expired or unreachable. Tap Retry."
                                    )
                                }
                            }
                        }
                    }
                    return
                }

                val details = _state.value.videoDetails
                if (details != null && fallbackAttempt < 2) {
                    fallbackAttempt++
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    if (fallbackAttempt == 1 && details.progressiveStreams.isNotEmpty()) {
                        val prog = details.progressiveStreams.first()
                        _state.update { it.copy(selectedQualityLabel = "${prog.label} (compat)") }
                        prepareSource(details, prog, null, false, pos)
                        return
                    }
                    if (!details.hlsUrl.isNullOrBlank()) {
                        _state.update { it.copy(selectedQualityLabel = "HLS Auto") }
                        prepareSource(details.copy(progressiveStreams = emptyList(), adaptiveVideoStreams = emptyList()), null, null, false, pos)
                        return
                    }
                }

                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "${error.errorCodeName}: ${error.localizedMessage ?: "Stream blocked or unavailable. Tap Retry."}"
                    )
                }
            }
        })

        startTicker()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val current = _state.value
                if (current.currentVideo != null && exoPlayer.mediaItemCount > 0) {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: current.durationMs
                    val buf = exoPlayer.bufferedPosition.coerceAtLeast(0L)

                    var activeSegment: SponsorSegment? = null
                    var skippedMsg = current.lastSkippedMessage

                    val abStart = current.abRepeatStartMs
                    val abEnd = current.abRepeatEndMs
                    if (exoPlayer.isPlaying && stablePlaybackStartMs > 0L &&
                        SystemClock.elapsedRealtime() - stablePlaybackStartMs >= 15_000L
                    ) {
                        recoveryRetryCount = 0
                        fallbackAttempt = 0
                    }

                    if (abStart != null && abEnd != null && abEnd > abStart + 500L && pos >= abEnd && exoPlayer.isPlaying) {
                        exoPlayer.seekTo(abStart)
                    }

                    if (currentSettings.sponsorBlockEnabled && current.sponsorSegments.isNotEmpty() && !current.isLoadingStream) {
                        val hit = current.sponsorSegments.firstOrNull { seg ->
                            seg.actionType == "skip" &&
                                pos >= seg.startMs &&
                                pos < seg.endMs - 400L &&
                                currentSettings.enabledSponsorCategories.contains(seg.category)
                        }
                        if (hit != null) {
                            if (currentSettings.sponsorBlockAutoSkip && skippedSegmentIds.add(hit.uuid)) {
                                exoPlayer.seekTo(hit.endMs)
                                skippedMsg = "Skipped ${hit.category.replace('_', ' ')}"
                                scope.launch {
                                    delay(2200)
                                    _state.update { st ->
                                        if (st.lastSkippedMessage == skippedMsg) st.copy(lastSkippedMessage = null) else st
                                    }
                                }
                            } else if (!currentSettings.sponsorBlockAutoSkip) {
                                activeSegment = hit
                            }
                        }
                    }

                    _state.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            bufferedPositionMs = buf,
                            activeSponsorSegment = activeSegment,
                            lastSkippedMessage = skippedMsg
                        )
                    }

                    if (kotlin.math.abs(pos - lastSavedPositionMs) >= 5000L && exoPlayer.isPlaying) {
                        lastSavedPositionMs = pos
                        val videoId = current.currentVideo.id
                        scope.launch {
                            libraryRepository.updateWatchPosition(videoId, pos)
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    fun playVideo(video: VideoItem, expand: Boolean = true, initialQueue: List<VideoItem>? = null) {
        loadJob?.cancel()
        recoveryJob?.cancel()
        undoSeekJob?.cancel()
        skippedSegmentIds.clear()
        lastSavedPositionMs = -1L
        fallbackAttempt = 0
        recoveryRetryCount = 0
        stablePlaybackStartMs = 0L

        _state.update {
            it.copy(
                currentVideo = video,
                videoDetails = null,
                isExpanded = expand,
                isLoadingStream = true,
                errorMessage = null,
                lastSeekOriginMs = null,
                abRepeatStartMs = null,
                abRepeatEndMs = null,
                positionMs = 0L,
                durationMs = video.durationSeconds * 1000L,
                bufferedPositionMs = 0L,
                sponsorSegments = emptyList(),
                activeSponsorSegment = null,
                lastSkippedMessage = null,
                queue = initialQueue ?: it.queue
            )
        }

        ensureServiceStarted()

        loadJob = scope.launch {
            val resumeMs = libraryRepository.getResumePositionMs(video.id)
            libraryRepository.recordWatchHistory(video, resumeMs)
            if (video.id.isNotBlank()) onVideoPlayed(video.id)

            if (currentSettings.sponsorBlockEnabled) {
                launch {
                    val segments = sponsorBlockApi.getSegments(
                        videoId = video.id,
                        categories = currentSettings.enabledSponsorCategories
                    )
                    _state.update { st ->
                        if (st.currentVideo?.id == video.id) st.copy(sponsorSegments = segments) else st
                    }
                }
            }

            val result = youTubeRepository.getVideoDetails(video.videoUrl)
            result.onSuccess { details ->
                val updatedQueue = if (_state.value.queue.isEmpty()) {
                    details.relatedVideos
                } else {
                    _state.value.queue
                }
                val preferredHeight = if (NetworkUtils.isOnWifi(context)) {
                    currentSettings.wifiQuality.heightPx
                } else {
                    currentSettings.mobileQuality.heightPx
                }
                val chosenVideo = pickBestVideoStream(details, preferredHeight)
                val safeResume = if (!details.isLive && resumeMs > 4000L && resumeMs < (details.video.durationSeconds * 1000L - 5000L)) {
                    resumeMs
                } else {
                    0L
                }

                _state.update {
                    it.copy(
                        currentVideo = details.video,
                        videoDetails = details,
                        isLoadingStream = false,
                        durationMs = details.video.durationSeconds * 1000L,
                        queue = updatedQueue,
                        selectedQualityLabel = if (_state.value.audioOnlyMode) "Audio Only" else chosenVideo?.label ?: "Auto",
                        selectedAudioTrack = details.audioStreams.firstOrNull(),
                        selectedSubtitle = null
                    )
                }

                prepareSource(
                    details = details,
                    quality = chosenVideo,
                    subtitle = null,
                    audioOnly = _state.value.audioOnlyMode,
                    startPositionMs = safeResume
                )
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isLoadingStream = false,
                        errorMessage = err.localizedMessage ?: "Could not extract video streams. Tap Retry to reload."
                    )
                }
            }
        }
    }

    fun retryCurrentVideo() {
        val current = _state.value.currentVideo ?: return
        playVideo(current, expand = _state.value.isExpanded, initialQueue = _state.value.queue)
    }

    fun expandPlayer() {
        if (_state.value.currentVideo != null) {
            _state.update { it.copy(isExpanded = true) }
        }
    }

    fun collapsePlayer() {
        _state.update { it.copy(isExpanded = false) }
    }

    fun dismissPlayer() {
        loadJob?.cancel()
        val video = _state.value.currentVideo
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        if (video != null && pos > 0L) {
            scope.launch { libraryRepository.updateWatchPosition(video.id, pos) }
        }
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _state.value = ActivePlayerState()
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.seekTo(0L)
            }
            exoPlayer.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val origin = exoPlayer.currentPosition.coerceAtLeast(0L)
        val target = positionMs.coerceAtLeast(0L)
        exoPlayer.seekTo(target)
        val shouldOfferUndo = kotlin.math.abs(target - origin) >= 4000L
        if (shouldOfferUndo) {
            undoSeekJob?.cancel()
            _state.update { it.copy(positionMs = target, lastSeekOriginMs = origin) }
            undoSeekJob = scope.launch {
                delay(3200L)
                _state.update { it.copy(lastSeekOriginMs = null) }
            }
        } else {
            _state.update { it.copy(positionMs = target) }
        }
    }

    fun undoLastSeek() {
        val origin = _state.value.lastSeekOriginMs ?: return
        undoSeekJob?.cancel()
        exoPlayer.seekTo(origin)
        _state.update { it.copy(positionMs = origin, lastSeekOriginMs = null) }
    }

    fun setAbPointA() {
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        _state.update { it.copy(abRepeatStartMs = pos, abRepeatEndMs = null) }
    }

    fun setAbPointB() {
        val start = _state.value.abRepeatStartMs ?: return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        if (pos > start + 500L) {
            _state.update { it.copy(abRepeatEndMs = pos) }
        }
    }

    fun clearAbRepeat() {
        _state.update { it.copy(abRepeatStartMs = null, abRepeatEndMs = null) }
    }

    fun seekRelative(deltaMs: Long) {
        val max = exoPlayer.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: Long.MAX_VALUE
        seekTo((exoPlayer.currentPosition + deltaMs).coerceIn(0L, max))
    }

    fun skipActiveSegment() {
        val seg = _state.value.activeSponsorSegment ?: return
        skippedSegmentIds.add(seg.uuid)
        seekTo(seg.endMs)
        _state.update {
            it.copy(
                activeSponsorSegment = null,
                lastSkippedMessage = "Skipped ${seg.category.replace('_', ' ')}"
            )
        }
        scope.launch {
            delay(2000)
            _state.update { it.copy(lastSkippedMessage = null) }
        }
    }

    fun setSilenceSkippingEnabled(enabled: Boolean) {
        exoPlayer.skipSilenceEnabled = enabled
    }

    fun stepFrame(forward: Boolean) {
        val deltaMs = if (forward) 33L else -33L
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val pitch = if (currentSettings.pitchCorrection) 1f else speed
        exoPlayer.playbackParameters = PlaybackParameters(speed, pitch)
        _state.update { it.copy(playbackSpeed = speed) }
    }

    fun selectQuality(stream: VideoQualityStream) {
        val details = _state.value.videoDetails ?: return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        fallbackAttempt = 0
        _state.update {
            it.copy(
                audioOnlyMode = false,
                errorMessage = null,
                selectedQualityLabel = stream.label
            )
        }
        prepareSource(details, stream, _state.value.selectedSubtitle, false, pos)
    }


    fun selectAudioTrack(track: AudioStreamOption) {
        val details = _state.value.videoDetails ?: return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val currentQuality = getAllQualityStreams(details).firstOrNull { it.label == _state.value.selectedQualityLabel }
            ?: pickBestVideoStream(details, currentSettings.wifiQuality.heightPx)
        // Always switch to an adaptive video-only stream when a specific audio track is selected,
        // because progressive muxed streams bake in YouTube's default/dubbed audio and ignore MergingMediaSource.
        val resolvedQuality = if (!_state.value.audioOnlyMode && currentQuality != null && !currentQuality.isVideoOnly && details.adaptiveVideoStreams.isNotEmpty()) {
            details.adaptiveVideoStreams.minByOrNull { kotlin.math.abs(it.height - currentQuality.height) } ?: currentQuality
        } else {
            currentQuality
        }
        val subtitle = _state.value.selectedSubtitle
        _state.update {
            it.copy(
                selectedAudioTrack = track,
                selectedQualityLabel = if (it.audioOnlyMode) "Audio Only" else resolvedQuality?.label ?: it.selectedQualityLabel
            )
        }
        prepareSource(details, resolvedQuality, subtitle, _state.value.audioOnlyMode, pos, explicitAudioTrack = track)
    }

    fun toggleAudioOnlyMode() {
        val details = _state.value.videoDetails ?: return
        val next = !_state.value.audioOnlyMode
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        fallbackAttempt = 0
        val quality = if (next) null else pickBestVideoStream(details, currentSettings.wifiQuality.heightPx)
        _state.update {
            it.copy(
                audioOnlyMode = next,
                errorMessage = null,
                selectedQualityLabel = if (next) "Audio Only" else quality?.label ?: "Auto"
            )
        }
        prepareSource(details, quality, _state.value.selectedSubtitle, next, pos)
    }

    fun selectSubtitle(subtitle: SubtitleOption?) {
        val details = _state.value.videoDetails ?: return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val currentQuality = getAllQualityStreams(details).firstOrNull { it.label == _state.value.selectedQualityLabel }
            ?: pickBestVideoStream(details, currentSettings.wifiQuality.heightPx)
        _state.update { it.copy(selectedSubtitle = subtitle) }
        prepareSource(details, currentQuality, subtitle, _state.value.audioOnlyMode, pos)
    }

    fun playNextInQueue() {
        val queue = _state.value.queue
        val currentId = _state.value.currentVideo?.id
        val currentIdx = queue.indexOfFirst { it.id == currentId }
        val nextVideo = if (currentIdx in 0 until queue.lastIndex) {
            queue[currentIdx + 1]
        } else {
            queue.firstOrNull { it.id != currentId }
        }
        if (nextVideo != null) {
            playVideo(nextVideo, expand = _state.value.isExpanded, initialQueue = queue)
        }
    }

    fun addToQueue(video: VideoItem) {
        _state.update { st ->
            if (st.queue.any { it.id == video.id }) st else st.copy(queue = st.queue + video)
        }
    }

    fun removeFromQueue(videoId: String) {
        _state.update { st ->
            if (st.currentVideo?.id == videoId) st
            else st.copy(queue = st.queue.filterNot { it.id == videoId })
        }
    }

    fun moveQueueItem(videoId: String, moveUp: Boolean) {
        _state.update { st ->
            val list = st.queue.toMutableList()
            val idx = list.indexOfFirst { it.id == videoId }
            if (idx == -1) return@update st
            val target = if (moveUp) idx - 1 else idx + 1
            if (target !in list.indices) return@update st
            val item = list.removeAt(idx)
            list.add(target, item)
            st.copy(queue = list)
        }
    }

    fun clearQueue() {
        _state.update { st ->
            val current = st.currentVideo
            st.copy(queue = if (current != null) listOf(current) else emptyList())
        }
    }

    fun setPipMode(inPip: Boolean) {
        _state.update { it.copy(isInPipMode = inPip) }
    }

    fun getAllQualityStreams(details: VideoDetails): List<VideoQualityStream> {
        val combined = mutableListOf<VideoQualityStream>()
        combined.addAll(details.progressiveStreams)
        if (details.audioStreams.isNotEmpty()) {
            details.adaptiveVideoStreams.forEach { adap ->
                if (combined.none { it.height == adap.height && it.fps == adap.fps }) {
                    combined.add(adap)
                }
            }
        }
        return combined.sortedByDescending { it.height }
    }

    private fun pickBestVideoStream(details: VideoDetails, preferredHeight: Int): VideoQualityStream? {
        val options = getAllQualityStreams(details)
        if (options.isEmpty()) return null
        val forceAdaptive = details.audioStreams.size > 1 && details.adaptiveVideoStreams.isNotEmpty()
        val pool = if (forceAdaptive) details.adaptiveVideoStreams else options
        if (preferredHeight <= 0) return pool.firstOrNull { it.height <= 720 } ?: pool.first()
        if (forceAdaptive) {
            return pool.firstOrNull { it.height == preferredHeight }
                ?: pool.filter { it.height <= preferredHeight }.maxByOrNull { it.height }
                ?: pool.minByOrNull { it.height }
        }
        return pool.firstOrNull { it.height == preferredHeight && !it.isVideoOnly }
            ?: pool.firstOrNull { it.height == preferredHeight }
            ?: pool.filter { it.height <= preferredHeight }.maxByOrNull { it.height }
            ?: pool.minByOrNull { it.height }
    }

    private fun prepareSource(
        details: VideoDetails,
        quality: VideoQualityStream?,
        subtitle: SubtitleOption?,
        audioOnly: Boolean,
        startPositionMs: Long,
        explicitAudioTrack: AudioStreamOption? = null
    ) {
        val activeAudio = explicitAudioTrack ?: _state.value.selectedAudioTrack ?: details.audioStreams.firstOrNull()
        // If multi-language audio tracks exist and a muxed progressive stream was passed,
        // upgrade it to the closest adaptive video-only stream so MergingMediaSource uses activeAudio.
        val effectiveQuality = if (!audioOnly && quality != null && !quality.isVideoOnly &&
            details.audioStreams.size > 1 && details.adaptiveVideoStreams.isNotEmpty()
        ) {
            details.adaptiveVideoStreams.minByOrNull { kotlin.math.abs(it.height - quality.height) } ?: quality
        } else {
            quality
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(details.video.title)
            .setArtist(details.video.channelName)
            .setArtworkUri(details.video.thumbnailUrl.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() })
            .build()

        val baseMediaSource: MediaSource = when {
            audioOnly && activeAudio != null -> {
                val item = MediaItem.Builder().setUri(activeAudio.url).setMediaMetadata(metadata).build()
                ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }
            details.isLive && !details.hlsUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder().setUri(details.hlsUrl).setMediaMetadata(metadata).build()
                HlsMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }
            effectiveQuality != null && effectiveQuality.isVideoOnly && activeAudio != null -> {
                val videoItem = MediaItem.Builder().setUri(effectiveQuality.url).setMediaMetadata(metadata).build()
                val audioItem = MediaItem.Builder().setUri(activeAudio.url).build()
                val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(videoItem)
                val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(audioItem)
                MergingMediaSource(videoSource, audioSource)
            }
            effectiveQuality != null -> {
                val item = MediaItem.Builder().setUri(effectiveQuality.url).setMediaMetadata(metadata).build()
                ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }
            !details.hlsUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder().setUri(details.hlsUrl).setMediaMetadata(metadata).build()
                HlsMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }
            activeAudio != null -> {
                val item = MediaItem.Builder().setUri(activeAudio.url).setMediaMetadata(metadata).build()
                ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }
            else -> {
                _state.update { it.copy(errorMessage = "No playable streams found for this video.") }
                return
            }
        }

        val finalSource = if (subtitle != null) {
            val subMime = when {
                subtitle.mimeType.contains("ttml", ignoreCase = true) -> "application/ttml+xml"
                subtitle.mimeType.contains("srt", ignoreCase = true) -> "application/x-subrip"
                else -> "text/vtt"
            }
            val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitle.url))
                .setMimeType(subMime)
                .setLanguage(subtitle.languageCode)
                .setLabel(subtitle.displayName)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            val subSource = SingleSampleMediaSource.Factory(dataSourceFactory)
                .createMediaSource(subConfig, C.TIME_UNSET)
            MergingMediaSource(baseMediaSource, subSource)
        } else {
            baseMediaSource
        }

        exoPlayer.setMediaSource(finalSource, startPositionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    private fun ensureServiceStarted() {
        val intent = Intent(context, PlaybackService::class.java)
        runCatching {
            context.startService(intent)
        }
    }

    fun release() {
        tickerJob?.cancel()
        loadJob?.cancel()
        exoPlayer.release()
    }
}
