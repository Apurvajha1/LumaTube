package com.lumatube.app.ui.player

import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.scale
import com.lumatube.app.ui.motion.tactilePress
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import com.lumatube.app.ui.theme.tabular
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import android.util.TypedValue
import androidx.media3.ui.PlayerView
import com.lumatube.app.core.common.DescriptionFormatter
import com.lumatube.app.core.media.ShareTimestampHelper
import com.lumatube.app.core.media.SubtitlePreset
import coil.compose.AsyncImage
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.ui.components.CompactVideoRow
import com.lumatube.app.ui.components.ErrorState
import com.lumatube.app.util.FormatUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@OptIn(UnstableApi::class)
@Composable
fun ExpandablePlayerSheet(
    viewModel: PlayerViewModel,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onEnterPip: () -> Unit,
    onChannelClick: (String) -> Unit,
    onAddToPlaylistClick: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.playerState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isSubscribed by viewModel.isSubscribed.collectAsStateWithLifecycle()
    val isWatchLater by viewModel.isWatchLater.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()
    val dislikedIds by viewModel.dislikedVideoIds.collectAsStateWithLifecycle()
    val rydDislikeCount by viewModel.dislikeCount.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val video = state.currentVideo ?: return
    val isLiked = likedIds.contains(video.id)
    val isDisliked = dislikedIds.contains(video.id)
    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.12f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "likeScale"
    )

    var isZoomedFill by remember { mutableStateOf(false) }
    var silenceSkipEnabled by remember { mutableStateOf(false) }
    var showDescription by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSubtitlesDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showPlayerToolsSheet by remember { mutableStateOf(false) }
    var showAudioTrackDialog by remember { mutableStateOf(false) }
    var overlayControlsVisible by remember { mutableStateOf(true) }
    val captionBottomFraction by animateFloatAsState(
        targetValue = if (overlayControlsVisible) 0.18f else 0.07f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "caption_bottom_margin"
    )
    var isControlsLocked by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(false) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var upNextFilter by remember(video.id) { mutableStateOf("All") }
    var previousSpeedBefore2x by remember { mutableFloatStateOf(settings.defaultPlaybackSpeed) }

    val dragOffsetY = remember { Animatable(0f) }

    LaunchedEffect(video.id) {
        dragOffsetY.snapTo(0f)
        if (settings.defaultPlaybackSpeed != 1.0f) {
            viewModel.playerController.setPlaybackSpeed(settings.defaultPlaybackSpeed)
        }
    }

    LaunchedEffect(isLooping) {
        viewModel.playerController.exoPlayer.repeatMode =
            if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes > 0) {
            val totalMs = sleepTimerMinutes * 60_000L
            val fadeMs = 10_000L
            if (totalMs > fadeMs) {
                delay(totalMs - fadeMs)
            }
            val steps = 10
            val stepDelay = (fadeMs / steps).coerceAtLeast(250L)
            val originalVol = viewModel.playerController.exoPlayer.volume
            for (i in steps downTo 1) {
                viewModel.playerController.exoPlayer.volume = originalVol * (i.toFloat() / steps.toFloat())
                delay(stepDelay)
            }
            if (state.isPlaying) {
                viewModel.playerController.togglePlayPause()
            }
            viewModel.playerController.exoPlayer.volume = originalVol
            sleepTimerMinutes = 0
        }
    }

    fun handleDragDelta(deltaY: Float) {
        scope.launch {
            val next = (dragOffsetY.value + deltaY).coerceAtLeast(0f)
            dragOffsetY.snapTo(next)
        }
    }

    fun handleDragFinish() {
        scope.launch {
            if (dragOffsetY.value > 140f) {
                viewModel.playerController.collapsePlayer()
                dragOffsetY.snapTo(0f)
            } else {
                dragOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val offset = dragOffsetY.value.coerceAtLeast(0f)
                translationY = offset
                val progress = (offset / 1000f).coerceIn(0f, 0.35f)
                scaleX = 1f - progress * 0.2f
                scaleY = 1f - progress * 0.2f
                alpha = (1f - progress * 0.6f).coerceIn(0.65f, 1f)
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isFullscreen) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!isFullscreen && settings.ambientMode) {
                            Modifier.background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    )
                                )
                            )
                        } else Modifier.background(Color.Black)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier.aspectRatio(16f / 9f))
                        .background(Color.Black)
                ) {
                    if (state.audioOnlyMode) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = video.thumbnailUrl,
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.68f),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color.White)
                                    Text("Audio-only mode", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    keepScreenOn = true
                                    player = viewModel.playerController.exoPlayer
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                            },
                            update = { view ->
                                view.player = viewModel.playerController.exoPlayer
                                view.resizeMode = if (isZoomedFill) {
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                } else {
                                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                                val preset = runCatching { SubtitlePreset.valueOf(settings.subtitlePreset) }
                                    .getOrDefault(SubtitlePreset.CLASSIC_WHITE)
                                view.subtitleView?.apply {
                                    setStyle(preset.toCaptionStyle())
                                    setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, preset.fontSizeSp)
                                    setBottomPaddingFraction(captionBottomFraction)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (!state.isInPipMode) {
                        PlayerControlsOverlay(
                            state = state,
                            enabledSponsorCategories = settings.enabledSponsorCategories,
                            isZoomedFill = isZoomedFill,
                            isFullscreen = isFullscreen,
                            doubleTapSeekSeconds = settings.doubleTapSeekSeconds,
                            swipeBrightnessVolumeEnabled = settings.swipeBrightnessVolume,
                            longPress2xEnabled = settings.longPress2xSpeed,
                            hapticFeedbackEnabled = settings.hapticFeedback,
                            isControlsLocked = isControlsLocked,
                            onToggleControlsLocked = { isControlsLocked = !isControlsLocked },
                            onDragMinimize = { delta -> handleDragDelta(delta) },
                            onDragMinimizeEnd = { handleDragFinish() },
                            onDragMinimizeCancel = { handleDragFinish() },
                            onLongPress2xChanged = { holding ->
                                if (holding) {
                                    previousSpeedBefore2x = state.playbackSpeed
                                    viewModel.playerController.setPlaybackSpeed(2.0f)
                                } else {
                                    viewModel.playerController.setPlaybackSpeed(previousSpeedBefore2x)
                                }
                            },
                            onToggleZoomFill = { isZoomedFill = it },
                            onToggleFullscreen = onToggleFullscreen,
                            onCollapse = { viewModel.playerController.collapsePlayer() },
                            onEnterPip = onEnterPip,
                            onPlayPause = { viewModel.playerController.togglePlayPause() },
                            onSeekTo = { viewModel.playerController.seekTo(it) },
                            onSeekRelative = { viewModel.playerController.seekRelative(it) },
                            onSkipNext = { viewModel.playerController.playNextInQueue() },
                            onSkipSponsorSegment = { viewModel.playerController.skipActiveSegment() },
                            onOpenQuality = { showQualityDialog = true },
                            onOpenSpeed = { showSpeedDialog = true },
                            onOpenSubtitles = { showSubtitlesDialog = true },
                            onToggleAudioOnly = { viewModel.toggleAudioOnly() },
                            onOpenPlayerTools = { showPlayerToolsSheet = true },
                            onControlsVisibilityChanged = { overlayControlsVisible = it }
                        )
                    }

                    state.lastSeekOriginMs?.let { originMs ->
                        if (!state.isInPipMode) {
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.playerController.undoLastSeek()
                                },
                                shape = CircleShape,
                                color = Color(0xE60B0B11),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66FF2E63)),
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Undo,
                                        contentDescription = "Undo seek",
                                        tint = Color(0xFFFF2E63),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Undo seek • ${FormatUtils.formatDuration(originMs / 1000L)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isFullscreen && !state.isInPipMode) {
                if (state.errorMessage != null) {
                    ErrorState(
                        message = state.errorMessage.orEmpty(),
                        onRetry = { viewModel.playerController.retryCurrentVideo() }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 28.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "info") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures(
                                            onVerticalDrag = { change, dragAmount ->
                                                if (dragAmount > 0f || dragOffsetY.value > 0f) {
                                                    change.consume()
                                                    handleDragDelta(dragAmount)
                                                }
                                            },
                                            onDragEnd = { handleDragFinish() },
                                            onDragCancel = { handleDragFinish() }
                                        )
                                    }
                                    .animateContentSize()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .padding(bottom = 10.dp)
                                        .width(42.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.clickable { showDescription = !showDescription }
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = buildString {
                                            val views = FormatUtils.formatViews(video.viewCount)
                                            if (views.isNotBlank()) append(views)
                                            val prettyDate = FormatUtils.formatUploadDate(video.uploadDateText)
                                            if (prettyDate.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
                                                append(prettyDate)
                                            }
                                            state.videoDetails?.likeCount?.takeIf { it > 0 }?.let { likes ->
                                                if (isNotEmpty()) append(" • ")
                                                append("${FormatUtils.formatCount(likes)} likes")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (state.sponsorSegments.isNotEmpty()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Shield,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = "${state.sponsorSegments.size} SB",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }

                                if (settings.statsForNerds) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                    ) {
                                        Text(
                                            text = "ID: ${video.id} • Quality: ${state.selectedQualityLabel} • Speed: ${state.playbackSpeed}× • Buffer: ${state.bufferedPositionMs / 1000L}s • SB: ${state.sponsorSegments.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                if (video.channelUrl.isNotBlank()) {
                                                    viewModel.playerController.collapsePlayer()
                                                    onChannelClick(video.channelUrl)
                                                }
                                            },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = video.channelAvatarUrl,
                                            contentDescription = video.channelName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = video.channelName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            state.videoDetails?.subscriberCount?.takeIf { it > 0 }?.let { subs ->
                                                Text(
                                                    text = "${FormatUtils.formatCount(subs)} subscribers",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.width(12.dp))

                                    val subBg by animateColorAsState(
                                        targetValue = if (isSubscribed) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary,
                                        animationSpec = androidx.compose.animation.core.tween(240),
                                        label = "sub_bg"
                                    )
                                    val subFg by animateColorAsState(
                                        targetValue = if (isSubscribed) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary,
                                        animationSpec = androidx.compose.animation.core.tween(240),
                                        label = "sub_fg"
                                    )
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.toggleSubscribe()
                                        },
                                        shape = CircleShape,
                                        color = subBg,
                                        modifier = Modifier.animateContentSize(
                                            animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)
                                        )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                        ) {
                                            if (isSubscribed) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = subFg,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = if (isSubscribed) "Subscribed" else "Subscribe",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = subFg,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(14.dp))

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item(key = "like") {
                                        val baseLikes = state.videoDetails?.likeCount ?: 0L
                                        val shownLikes = if (isLiked && baseLikes > 0L) baseLikes + 1L else baseLikes
                                        val likeLabel = if (shownLikes > 0L) FormatUtils.formatCount(shownLikes) else "Like"
                                        PlayerActionPill(
                                            icon = if (isLiked) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                                            label = likeLabel,
                                            active = isLiked,
                                            modifier = Modifier.scale(likeScale),
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.toggleLike(video)
                                            }
                                        )
                                    }
                                    item(key = "dislike") {
                                        var cachedDislikes by remember(video.id) { mutableStateOf(0L) }
                                        val incomingDislikes = rydDislikeCount ?: 0L
                                        if (incomingDislikes > 0L && incomingDislikes != cachedDislikes) {
                                            cachedDislikes = incomingDislikes
                                        }
                                        val shownDislikes = if (isDisliked && cachedDislikes > 0L) cachedDislikes + 1L else cachedDislikes
                                        val dislikeLabel = if (shownDislikes > 0L) FormatUtils.formatCount(shownDislikes) else "Dislike"
                                        PlayerActionPill(
                                            icon = if (isDisliked) Icons.Rounded.ThumbDown else Icons.Rounded.ThumbDownOffAlt,
                                            label = dislikeLabel,
                                            active = isDisliked,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.toggleDislike(video)
                                            }
                                        )
                                    }
                                    item(key = "details") {
                                        PlayerActionPill(
                                            icon = Icons.Rounded.Description,
                                            label = "Details",
                                            onClick = { showDescription = true }
                                        )
                                    }
                                    item(key = "later") {
                                        PlayerActionPill(
                                            icon = if (isWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            label = if (isWatchLater) "Saved" else "Later",
                                            onClick = viewModel::toggleWatchLater
                                        )
                                    }
                                    item(key = "playlist") {
                                        PlayerActionPill(
                                            icon = Icons.Rounded.PlaylistAdd,
                                            label = "Playlist",
                                            onClick = { onAddToPlaylistClick(video) }
                                        )
                                    }
                                    item(key = "share") {
                                        PlayerActionPill(
                                            icon = Icons.Rounded.Share,
                                            label = "Share",
                                            onClick = {
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, ShareTimestampHelper.buildShareUrl(video.id, state.positionMs, state.positionMs > 5000L))
                                                }
                                                context.startActivity(Intent.createChooser(share, "Share video"))
                                            }
                                        )
                                    }
                                    item(key = "controls") {
                                        PlayerActionPill(
                                            icon = Icons.Rounded.Tune,
                                            label = "Controls",
                                            active = state.audioOnlyMode || isLooping || sleepTimerMinutes > 0 || silenceSkipEnabled || state.abRepeatStartMs != null,
                                            onClick = { showPlayerToolsSheet = true }
                                        )
                                    }
                                }


                            }
                        }

                        if (settings.focusModeEnabled) {
                            item(key = "focus_banner") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Focus Mode active",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Up Next recommendations are hidden for distraction-free watching.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        FilledTonalButton(onClick = viewModel::toggleFocusMode) {
                                            Text("Show")
                                        }
                                    }
                                }
                            }
                        } else {
                            item(key = "upnext_header") {
                                val upcomingCount = state.queue.count { it.id != video.id }
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Up Next" + if (upcomingCount > 0) " • $upcomingCount" else "",
                                                style = MaterialTheme.typography.titleMedium.tabular(),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = if (settings.autoPlayNext) "Autoplay on" else "Autoplay off",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                onClick = { showQueueSheet = true },
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    text = "Queue",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                            Switch(
                                                checked = settings.autoPlayNext,
                                                onCheckedChange = viewModel::setAutoPlayNext
                                            )
                                        }
                                    }
                                    val filterOptions = listOf("All", "From channel", "Related")
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(filterOptions, key = { "upnext_f_$it" }) { opt ->
                                            val selected = upNextFilter == opt
                                            Surface(
                                                onClick = { upNextFilter = opt },
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    text = opt,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                            }

                            val filteredUpNext = state.queue
                                .filter { it.id != video.id }
                                .distinctBy { it.id }
                                .filter { item ->
                                    when (upNextFilter) {
                                        "From channel" -> item.channelName.equals(video.channelName, ignoreCase = true)
                                        "Related" -> !item.channelName.equals(video.channelName, ignoreCase = true)
                                        else -> true
                                    }
                                }
                            items(
                                items = filteredUpNext,
                                key = { "upnext_${it.id}" }
                            ) { nextVideo ->
                                CompactVideoRow(
                                    video = nextVideo,
                                    onClick = {
                                        viewModel.playerController.playVideo(nextVideo, expand = true, initialQueue = state.queue)
                                    },
                                    trailingAction = {
                                        IconButton(
                                            onClick = { viewModel.playerController.removeFromQueue(nextVideo.id) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Remove from queue",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQualityDialog) {
        val options = remember(state.videoDetails) {
            val details = state.videoDetails
            val list = mutableListOf("Auto")
            details?.adaptiveVideoStreams?.forEach { list.add(it.label) }
            details?.progressiveStreams?.forEach { list.add(it.label) }
            list.distinct()
        }
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text("Video Quality") },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(options) { label ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val targetStream = if (label == "Auto") {
                                        state.videoDetails?.adaptiveVideoStreams?.firstOrNull()
                                            ?: state.videoDetails?.progressiveStreams?.firstOrNull()
                                    } else {
                                        state.videoDetails?.adaptiveVideoStreams?.firstOrNull { it.label == label }
                                            ?: state.videoDetails?.progressiveStreams?.firstOrNull { it.label == label }
                                    }
                                    if (targetStream != null) {
                                        viewModel.playerController.selectQuality(targetStream)
                                    }
                                    showQualityDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(
                                selected = state.selectedQualityLabel == label,
                                onClick = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) { Text("Close") }
            }
        )
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.playerController.setPlaybackSpeed(spd)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(
                                selected = state.playbackSpeed == spd,
                                onClick = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("${spd}×")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            }
        )
    }

    if (showSubtitlesDialog) {
        val subs = state.videoDetails?.subtitles.orEmpty()
        AlertDialog(
            onDismissRequest = { showSubtitlesDialog = false },
            title = { Text("Captions") },
            text = {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.playerController.selectSubtitle(null)
                                showSubtitlesDialog = false
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        RadioButton(selected = state.selectedSubtitle == null, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Off")
                    }
                    subs.forEach { sub ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.playerController.selectSubtitle(sub)
                                    showSubtitlesDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(selected = state.selectedSubtitle?.languageCode == sub.languageCode, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(sub.displayName)
                        }
                    }
                    if (subs.isEmpty()) {
                        Text(
                            "No captions available for this video.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSubtitlesDialog = false }) { Text("Close") }
            }
        )
    }

    if (showSleepDialog) {
        val options = listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes")
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                Column {
                    options.forEach { (mins, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sleepTimerMinutes = mins
                                    showSleepDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(selected = sleepTimerMinutes == mins, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDescription) {
        val rawDesc = state.videoDetails?.description?.ifBlank { "No description available." }
            ?: "Loading description..."
        val cleanDesc = remember(rawDesc) { DescriptionFormatter.clean(rawDesc).ifBlank { rawDesc } }
        val timestamps = remember(cleanDesc) { DescriptionFormatter.extractTimestamps(cleanDesc) }
        val links = remember(cleanDesc) { DescriptionFormatter.extractLinks(cleanDesc).map { DescriptionFormatter.formatLink(it) } }
        val paragraphs = remember(cleanDesc) { DescriptionFormatter.splitParagraphs(cleanDesc) }
        ModalBottomSheet(
            onDismissRequest = { showDescription = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(500.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Description",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append(video.channelName)
                            val views = FormatUtils.formatViews(video.viewCount)
                            if (views.isNotBlank()) append(" • $views")
                            val date = FormatUtils.formatUploadDate(video.uploadDateText)
                            if (date.isNotBlank()) append(" • $date")
                            state.videoDetails?.likeCount?.takeIf { it > 0 }?.let {
                                append(" • ${FormatUtils.formatCount(it)} likes")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (timestamps.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Timestamps",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(timestamps, key = { "ts_${it.second}" }) { (label, ms) ->
                                Surface(
                                    onClick = { viewModel.playerController.seekTo(ms) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.tabular(),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                val mentions = remember(rawDesc) {
                    Regex("(?<=^|\\s)@[A-Za-z0-9._-]{3,30}")
                        .findAll(rawDesc)
                        .map { it.value.trim() }
                        .distinct()
                        .take(12)
                        .toList()
                }
                if (mentions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Mentioned channels",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(mentions, key = { "mn_$it" }) { handle ->
                                Surface(
                                    onClick = {
                                        showDescription = false
                                        viewModel.playerController.collapsePlayer()
                                        onChannelClick("https://www.youtube.com/$handle")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                                ) {
                                    Text(
                                        text = handle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (links.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Links",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        links.forEach { linkItem ->
                            Surface(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(linkItem.url)))
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = linkItem.domain,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = linkItem.displayPath,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    paragraphs.forEach { para ->
                        Text(
                            text = para,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (showQueueSheet) {
        val queueItems = state.queue.distinctBy { it.id }
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Up Next Queue (${queueItems.size})",
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (queueItems.size > 1) {
                        TextButton(onClick = { viewModel.playerController.clearQueue() }) {
                            Text("Clear")
                        }
                    }
                }
                LazyColumn(modifier = Modifier.height(360.dp)) {
                    items(queueItems, key = { "q_${it.id}" }) { qItem ->
                        val isCurrent = qItem.id == video.id
                        CompactVideoRow(
                            video = qItem,
                            onClick = {
                                viewModel.playerController.playVideo(qItem, expand = true, initialQueue = state.queue)
                                showQueueSheet = false
                            },
                            trailingAction = {
                                if (!isCurrent) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { viewModel.playerController.moveQueueItem(qItem.id, moveUp = true) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { viewModel.playerController.moveQueueItem(qItem.id, moveUp = false) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { viewModel.playerController.removeFromQueue(qItem.id) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
    if (showPlayerToolsSheet) {
        val currentAudioLabel = state.selectedAudioTrack?.displayName
            ?: state.videoDetails?.audioStreams?.firstOrNull()?.displayName
            ?: "Original"
        val abLabel = when {
            state.abRepeatStartMs != null && state.abRepeatEndMs != null -> "Clear A-B"
            state.abRepeatStartMs != null -> "Set point B"
            else -> "Set point A"
        }
        val abSubtitle = when {
            state.abRepeatStartMs != null && state.abRepeatEndMs != null ->
                "${FormatUtils.formatDuration((state.abRepeatStartMs ?: 0L) / 1000L)} - ${FormatUtils.formatDuration((state.abRepeatEndMs ?: 0L) / 1000L)}"
            state.abRepeatStartMs != null ->
                "Start: ${FormatUtils.formatDuration((state.abRepeatStartMs ?: 0L) / 1000L)}"
            else -> "Loop a section of the video"
        }
        ModalBottomSheet(
            onDismissRequest = { showPlayerToolsSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = Color(0xFF101015)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Player controls",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
                Spacer(Modifier.height(4.dp))
                PlayerToolActionRow(
                    icon = Icons.Rounded.Translate,
                    title = "Audio track",
                    subtitle = currentAudioLabel,
                    onClick = {
                        showPlayerToolsSheet = false
                        showAudioTrackDialog = true
                    }
                )
                PlayerToolToggleRow(
                    icon = Icons.Rounded.Headphones,
                    title = "Audio-only mode",
                    subtitle = "Stream audio only to save data",
                    checked = state.audioOnlyMode,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleAudioOnly()
                    }
                )
                PlayerToolToggleRow(
                    icon = if (isLooping) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    title = "Loop video",
                    subtitle = if (isLooping) "Repeating current video" else "Off",
                    checked = isLooping,
                    onCheckedChange = { isLooping = it }
                )
                PlayerToolActionRow(
                    icon = Icons.Rounded.Bedtime,
                    title = "Sleep timer",
                    subtitle = if (sleepTimerMinutes > 0) "$sleepTimerMinutes minutes remaining" else "Off",
                    onClick = {
                        showPlayerToolsSheet = false
                        showSleepDialog = true
                    }
                )
                PlayerToolToggleRow(
                    icon = if (settings.focusModeEnabled) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    title = "Focus mode",
                    subtitle = "Hide recommendations and distractions",
                    checked = settings.focusModeEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleFocusMode()
                    }
                )
                PlayerToolToggleRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Skip silence",
                    subtitle = "Automatically jump past quiet pauses",
                    checked = silenceSkipEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        silenceSkipEnabled = it
                        viewModel.playerController.setSilenceSkippingEnabled(it)
                    }
                )
                PlayerToolActionRow(
                    icon = Icons.Rounded.Repeat,
                    title = "A-B repeat • $abLabel",
                    subtitle = abSubtitle,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        when {
                            state.abRepeatStartMs != null && state.abRepeatEndMs != null ->
                                viewModel.playerController.clearAbRepeat()
                            state.abRepeatStartMs != null ->
                                viewModel.playerController.setAbPointB()
                            else ->
                                viewModel.playerController.setAbPointA()
                        }
                    }
                )
                if (!state.isPlaying) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.playerController.stepFrame(false)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FastRewind, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("-1 frame")
                        }
                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.playerController.stepFrame(true)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+1 frame")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                PlayerToolActionRow(
                    icon = Icons.Rounded.QueueMusic,
                    title = "Up next queue",
                    subtitle = "${state.queue.size} video${if (state.queue.size == 1) "" else "s"}",
                    onClick = {
                        showPlayerToolsSheet = false
                        showQueueSheet = true
                    }
                )
                PlayerToolActionRow(
                    icon = Icons.Rounded.Headphones,
                    title = "Pocket lecture mode",
                    subtitle = "Audio-only + skip silence + lock touches",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (!state.audioOnlyMode) viewModel.toggleAudioOnly()
                        silenceSkipEnabled = true
                        viewModel.playerController.setSilenceSkippingEnabled(true)
                        isControlsLocked = true
                        showPlayerToolsSheet = false
                    }
                )
                PlayerToolActionRow(
                    icon = Icons.Rounded.OpenInBrowser,
                    title = "Open in external player",
                    subtitle = "Send stream to VLC, Next Player or mpvEx",
                    onClick = {
                        showPlayerToolsSheet = false
                        val streamUrl = state.videoDetails?.progressiveStreams?.firstOrNull()?.url
                            ?: state.videoDetails?.adaptiveVideoStreams?.firstOrNull()?.url
                            ?: video.videoUrl
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(streamUrl), "video/*")
                            putExtra("title", video.title)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, "Open video with"))
                        }
                    }
                )
                PlayerToolActionRow(
                    icon = Icons.Rounded.OpenInBrowser,
                    title = "Open in browser",
                    subtitle = "Launch video externally on YouTube",
                    onClick = {
                        showPlayerToolsSheet = false
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(video.videoUrl)))
                        }
                    }
                )
            }
        }
    }

    if (showAudioTrackDialog) {
        val tracks = state.videoDetails?.audioStreams.orEmpty()
        val selectedTrack = state.selectedAudioTrack ?: tracks.firstOrNull()
        ModalBottomSheet(
            onDismissRequest = { showAudioTrackDialog = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = Color(0xFF101015)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Audio track",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
                if (tracks.isEmpty()) {
                    Text(
                        text = "No alternate audio tracks available for this video.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
                    )
                } else {
                    tracks.forEach { track ->
                        val isSelected = (selectedTrack?.trackId?.isNotBlank() == true && selectedTrack.trackId == track.trackId) || selectedTrack?.url == track.url
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.playerController.selectAudioTrack(track)
                                showAudioTrackDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else Color.Transparent,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val meta = buildString {
                                        append(track.trackTypeLabel.ifBlank { if (track.isOriginal) "Original audio" else "Alternate audio" })
                                        if (track.languageCode.isNotBlank()) append(" • ${track.languageCode}")
                                        if (track.averageBitrate > 0) append(" • ${track.averageBitrate} kbps")
                                    }
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerToolActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PlayerToolToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun PlayerActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val pillInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = pillInteraction,
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        modifier = modifier.tactilePress(pillInteraction, pressedScale = 0.96f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
