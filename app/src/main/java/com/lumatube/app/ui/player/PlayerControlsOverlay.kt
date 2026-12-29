package com.lumatube.app.ui.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import com.lumatube.app.ui.motion.tactilePress
import com.lumatube.app.ui.motion.LumaMotion
import com.lumatube.app.ui.motion.LumaHaptics
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.lumatube.app.ui.theme.tabular
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumatube.app.player.ActivePlayerState
import com.lumatube.app.util.FormatUtils
import kotlinx.coroutines.delay

@Composable
fun PlayerControlsOverlay(
    state: ActivePlayerState,
    enabledSponsorCategories: Set<String>,
    isZoomedFill: Boolean,
    isFullscreen: Boolean,
    doubleTapSeekSeconds: Int = 10,
    swipeBrightnessVolumeEnabled: Boolean = true,
    longPress2xEnabled: Boolean = true,
    hapticFeedbackEnabled: Boolean = true,
    isControlsLocked: Boolean = false,
    onToggleControlsLocked: () -> Unit = {},
    onDragMinimize: (Float) -> Unit = {},
    onDragMinimizeEnd: () -> Unit = {},
    onDragMinimizeCancel: () -> Unit = {},
    onLongPress2xChanged: (Boolean) -> Unit = {},
    onToggleZoomFill: (Boolean) -> Unit,
    onToggleFullscreen: () -> Unit,
    onCollapse: () -> Unit,
    onEnterPip: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipSponsorSegment: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onToggleAudioOnly: () -> Unit,
    onOpenPlayerTools: () -> Unit = {},
    onControlsVisibilityChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val haptics = LocalHapticFeedback.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var controlsVisible by remember { mutableStateOf(true) }
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var gestureHudValue by remember { mutableFloatStateOf(0f) }
    var gestureIsBrightness by remember { mutableStateOf(true) }
    var isHolding2x by remember { mutableStateOf(false) }
    val latestIsPlaying by rememberUpdatedState(state.isPlaying)
    val latestOnLongPress2x by rememberUpdatedState(onLongPress2xChanged)

    LaunchedEffect(controlsVisible, isControlsLocked) {
        onControlsVisibilityChanged(controlsVisible && !isControlsLocked)
    }

    var showBuffering by remember { mutableStateOf(false) }
    LaunchedEffect(state.isBuffering, state.isLoadingStream) {
        if (state.isLoadingStream) {
            showBuffering = true
        } else if (state.isBuffering) {
            delay(300L)
            showBuffering = true
        } else {
            showBuffering = false
        }
    }

    LaunchedEffect(controlsVisible, state.isPlaying, isControlsLocked) {
        if (controlsVisible && state.isPlaying && !isControlsLocked) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(750L)
            seekFeedback = null
        }
    }

    LaunchedEffect(gestureHudLabel) {
        if (gestureHudLabel != null) {
            delay(900L)
            gestureHudLabel = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isControlsLocked, doubleTapSeekSeconds, longPress2xEnabled, hapticFeedbackEnabled) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = { offset ->
                        if (isControlsLocked) return@detectTapGestures
                        if (hapticFeedbackEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val deltaMs = doubleTapSeekSeconds * 1000L
                        if (offset.x < size.width / 2f) {
                            onSeekRelative(-deltaMs)
                            seekFeedback = "-${doubleTapSeekSeconds}s"
                        } else {
                            onSeekRelative(deltaMs)
                            seekFeedback = "+${doubleTapSeekSeconds}s"
                        }
                    },
                    onLongPress = {
                        if (!isControlsLocked && longPress2xEnabled && latestIsPlaying) {
                            if (hapticFeedbackEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            controlsVisible = false
                            isHolding2x = true
                            latestOnLongPress2x(true)
                        }
                    },
                    onPress = {
                        try {
                            tryAwaitRelease()
                        } finally {
                            if (isHolding2x) {
                                isHolding2x = false
                                latestOnLongPress2x(false)
                            }
                        }
                    }
                )
            }
            .pointerInput(isFullscreen, isControlsLocked, swipeBrightnessVolumeEnabled) {
                if (isControlsLocked) return@pointerInput
                var activeMode = 0 // 0 = undecided, 1 = minimize, 2 = brightness, 3 = volume
                var totalDx = 0f
                var totalDy = 0f
                val edgeGuardPx = 24.dp.toPx()
                detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                        totalDx = 0f
                        totalDy = 0f
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        if (startOffset.x < edgeGuardPx || startOffset.x > w - edgeGuardPx) {
                            activeMode = 0
                            return@detectVerticalDragGestures
                        }
                        val fractionX = startOffset.x / w
                        activeMode = when {
                            swipeBrightnessVolumeEnabled && fractionX < 0.333f -> 2
                            swipeBrightnessVolumeEnabled && fractionX > 0.667f -> 3
                            !isFullscreen -> 1
                            else -> 0
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        val deltaPos = change.position - change.previousPosition
                        totalDx += deltaPos.x
                        totalDy += deltaPos.y
                        if (activeMode == 2 || activeMode == 3) {
                            if (kotlin.math.abs(totalDy) <= kotlin.math.abs(totalDx) * 1.5f) return@detectVerticalDragGestures
                        }
                        when (activeMode) {
                            1 -> {
                                // YouTube-style drag-down from anywhere in the center 60% minimizes back to Home
                                change.consume()
                                onDragMinimize(dragAmount)
                            }
                            2 -> {
                                if (activity != null) {
                                    change.consume()
                                    val delta = -dragAmount / size.height.toFloat()
                                    val params = activity.window.attributes
                                    val current = if (params.screenBrightness < 0f) 0.5f else params.screenBrightness
                                    val next = (current + delta * 1.4f).coerceIn(0.05f, 1.0f)
                                    params.screenBrightness = next
                                    activity.window.attributes = params
                                    gestureIsBrightness = true
                                    gestureHudValue = next
                                    gestureHudLabel = "${(next * 100).toInt()}%"
                                }
                            }
                            3 -> {
                                change.consume()
                                val delta = -dragAmount / size.height.toFloat()
                                val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()
                                val nextVol = (currentVol + delta * 1.6f).coerceIn(0f, 1f)
                                audioManager.setStreamVolume(
                                    AudioManager.STREAM_MUSIC,
                                    (nextVol * maxVolume).toInt(),
                                    0
                                )
                                gestureIsBrightness = false
                                gestureHudValue = nextVol
                                gestureHudLabel = "${(nextVol * 100).toInt()}%"
                            }
                        }
                    },
                    onDragEnd = {
                        if (activeMode == 1) onDragMinimizeEnd()
                        activeMode = 0
                    },
                    onDragCancel = {
                        if (activeMode == 1) onDragMinimizeCancel()
                        activeMode = 0
                    }
                )
            }
            .pointerInput(isZoomedFill, isControlsLocked) {
                if (isControlsLocked) return@pointerInput
                detectTransformGestures { _, _, zoom, _ ->
                    if (zoom > 1.08f && !isZoomedFill) onToggleZoomFill(true)
                    else if (zoom < 0.92f && isZoomedFill) onToggleZoomFill(false)
                }
            }
    ) {
        if (showBuffering) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
            )
        }

        AnimatedVisibility(
            visible = isHolding2x,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp)
        ) {
            Surface(
                color = Color(0xE60B0B11),
                border = BorderStroke(1.dp, Color(0x99FF2E63)),
                shadowElevation = 10.dp,
                shape = CircleShape
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("2× Speed", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = seekFeedback != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (seekFeedback?.startsWith("-") == true) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 36.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = CircleShape
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (seekFeedback?.startsWith("-") == true) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(seekFeedback.orEmpty(), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedVisibility(
            visible = gestureHudLabel != null && !isHolding2x,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (gestureIsBrightness) Icons.Rounded.Brightness6 else Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = gestureHudLabel.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && isControlsLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        ) {
            Surface(
                onClick = onToggleControlsLocked,
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Unlock", tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("Tap to unlock controls", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !isControlsLocked,
            enter = fadeIn(LumaMotion.OverlayFade),
            exit = fadeOut(LumaMotion.OverlayFade),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.68f),
                                Color.Black.copy(alpha = 0.16f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onCollapse) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onToggleControlsLocked) {
                        Icon(
                            Icons.Rounded.LockOpen,
                            contentDescription = "Lock controls",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onToggleAudioOnly) {
                        Icon(
                            Icons.Rounded.Headphones,
                            contentDescription = "Audio only",
                            tint = if (state.audioOnlyMode) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                    IconButton(onClick = onOpenSubtitles) {
                        Icon(
                            Icons.Rounded.ClosedCaption,
                            contentDescription = "Captions",
                            tint = if (state.selectedSubtitle != null) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                    IconButton(onClick = onOpenSpeed) {
                        Icon(Icons.Rounded.Speed, contentDescription = "Speed", tint = Color.White)
                    }
                    IconButton(onClick = onOpenQuality) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Quality", tint = Color.White)
                    }
                    IconButton(onClick = onEnterPip) {
                        Icon(
                            Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Picture in Picture",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onOpenPlayerTools) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "Player controls",
                            tint = Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    IconButton(
                        onClick = { onSeekRelative(-doubleTapSeekSeconds * 1000L) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                    ) {
                        Icon(Icons.Rounded.FastRewind, contentDescription = "Rewind", tint = Color.White)
                    }

                    val playCorner by animateDpAsState(
                        targetValue = if (state.isPlaying) 22.dp else 32.dp,
                        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = androidx.compose.animation.core.Spring.StiffnessMedium),
                        label = "play_squircle_corner"
                    )
                    val playInteraction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .tactilePress(playInteraction, pressedScale = 0.90f)
                            .clip(RoundedCornerShape(playCorner))
                            .background(Color.Black.copy(alpha = 0.48f))
                            .clickable(interactionSource = playInteraction, indication = null) {
                                LumaHaptics.actionPulse(haptics)
                                onPlayPause()
                            }
                    ) {
                        AnimatedContent(
                            targetState = state.isPlaying,
                            transitionSpec = {
                                (fadeIn(LumaMotion.OverlayFade) + scaleIn(initialScale = 0.80f, animationSpec = LumaMotion.ExpressiveBounce)) togetherWith
                                    (fadeOut(LumaMotion.OverlayFade) + scaleOut(targetScale = 0.80f))
                            },
                            label = "play_pause_icon_morph"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next video", tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${FormatUtils.formatDurationMs(state.positionMs)} / ${FormatUtils.formatDurationMs(state.durationMs)}",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = state.selectedQualityLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = "Fullscreen",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    val parsedChapters = remember(state.videoDetails?.description) {
                        val raw = state.videoDetails?.description.orEmpty()
                        if (raw.isBlank()) emptyList()
                        else Regex("(?m)^\\s*(?:(\\d{1,2}):)?(\\d{1,2}):(\\d{2})\\s+[-–—•|]?\\s*(.+?)\\s*$")
                            .findAll(raw)
                            .mapNotNull { m ->
                                val h = m.groupValues[1].toLongOrNull() ?: 0L
                                val min = m.groupValues[2].toLongOrNull() ?: 0L
                                val sec = m.groupValues[3].toLongOrNull() ?: 0L
                                val title = m.groupValues[4].trim().take(48)
                                if (title.isBlank()) null else title to (h * 3600L + min * 60L + sec) * 1000L
                            }
                            .distinctBy { it.second }
                            .take(40)
                            .toList()
                    }
                    SponsorBlockSeekBar(
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        bufferedMs = state.bufferedPositionMs,
                        segments = state.sponsorSegments,
                        enabledCategories = enabledSponsorCategories,
                        chapters = parsedChapters,
                        abStartMs = state.abRepeatStartMs,
                        abEndMs = state.abRepeatEndMs,
                        onSeekTo = onSeekTo
                    )
                }
            }
        }

        if (state.activeSponsorSegment != null) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(24.dp),
                onClick = onSkipSponsorSegment,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 56.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Skip ${state.activeSponsorSegment.category.replaceFirstChar { it.uppercase() }}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
