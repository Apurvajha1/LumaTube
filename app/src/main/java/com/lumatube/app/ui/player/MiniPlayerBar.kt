package com.lumatube.app.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lumatube.app.player.ActivePlayerState
import com.lumatube.app.ui.motion.LumaHaptics
import com.lumatube.app.ui.motion.LumaMotion
import com.lumatube.app.ui.theme.LumaPink
import com.lumatube.app.ui.theme.LocalLumaTokens
import com.lumatube.app.ui.theme.lumaGlass
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MiniPlayerBar(
    state: ActivePlayerState,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onDismiss: () -> Unit,
    progressProvider: () -> Float = {
        if (state.durationMs > 0L) (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    },
    accentTint: Color = LumaPink,
    modifier: Modifier = Modifier
) {
    val video = state.currentVideo ?: return
    val haptic = LocalHapticFeedback.current
    var rawDragX by remember { mutableFloatStateOf(0f) }
    var rawDragY by remember { mutableFloatStateOf(0f) }

    val animX by animateFloatAsState(
        targetValue = rawDragX,
        animationSpec = LumaMotion.SpatialSpring,
        label = "mini_x"
    )
    val animY by animateFloatAsState(
        targetValue = rawDragY,
        animationSpec = LumaMotion.SpatialSpring,
        label = "mini_y"
    )

    val cardShape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .graphicsLayer {
                translationX = animX
                translationY = animY
                val dismissFade = (1f - (abs(animX) / 560f) - (rawDragY.coerceAtLeast(0f) / 360f))
                alpha = dismissFade.coerceIn(0.32f, 1f)
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (abs(dragAmount.y) > abs(dragAmount.x)) {
                            val nextY = rawDragY + dragAmount.y
                            rawDragY = when {
                                nextY < -140f -> -140f + (nextY + 140f) * 0.45f
                                nextY > 140f -> 140f + (nextY - 140f) * 0.45f
                                else -> nextY
                            }.coerceIn(-220f, 220f)
                        } else {
                            rawDragX += dragAmount.x
                        }
                    },
                    onDragEnd = {
                        when {
                            rawDragY < -85f -> {
                                LumaHaptics.actionPulse(haptic)
                                onExpand()
                            }
                            rawDragY > 85f || abs(rawDragX) > 190f -> {
                                LumaHaptics.actionPulse(haptic)
                                onDismiss()
                            }
                        }
                        rawDragX = 0f
                        rawDragY = 0f
                    },
                    onDragCancel = {
                        rawDragX = 0f
                        rawDragY = 0f
                    }
                )
            }
            .lumaGlass(shape = cardShape, tokens = LocalLumaTokens.current)
            .background(
                Brush.radialGradient(
                    colors = listOf(accentTint.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(120f, 80f),
                    radius = 380f
                )
            )
            .drawWithContent {
                drawContent()
                val p = progressProvider().coerceIn(0f, 1f)
                val barHeight = 2.dp.toPx()
                val y = size.height - barHeight
                drawRect(
                    color = Color.Gray.copy(alpha = 0.28f),
                    topLeft = Offset(0f, y),
                    size = Size(size.width, barHeight)
                )
                if (p > 0f) {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFFFF2E63), Color(0xFFFF7B3D))),
                        topLeft = Offset(0f, y),
                        size = Size(size.width * p, barHeight)
                    )
                }
            }
            .clickable(onClick = onExpand)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(start = 8.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
                Text(
                    text = if (state.audioOnlyMode) "Audio only • ${video.channelName}" else video.channelName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            if (state.isLoadingStream || state.isBuffering) {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Surface(
                    onClick = {
                        LumaHaptics.actionPulse(haptic)
                        onPlayPause()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            IconButton(onClick = onSkipNext, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = {
                    LumaHaptics.actionPulse(haptic)
                    onDismiss()
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
