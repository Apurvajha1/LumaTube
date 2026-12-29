package com.lumatube.app.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lumatube.app.data.model.SponsorCategory
import com.lumatube.app.data.model.SponsorSegment
import com.lumatube.app.ui.theme.tabular
import com.lumatube.app.util.FormatUtils

private data class NormalizedSegment(
    val startFraction: Float,
    val endFraction: Float,
    val color: Color
)

private data class NormalizedChapter(
    val title: String,
    val startMs: Long,
    val fraction: Float
)

@Composable
fun SponsorBlockSeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    segments: List<SponsorSegment>,
    enabledCategories: Set<String>,
    onSeekTo: (Long) -> Unit,
    chapters: List<Pair<String, Long>> = emptyList(),
    abStartMs: Long? = null,
    abEndMs: Long? = null,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var lastHapticChapterIndex by remember { mutableIntStateOf(-1) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val currentFraction = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val bufferedFraction = (bufferedMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    // Precompute normalized fractions outside Canvas draw block (zero frame allocations)
    val normalizedSegments = remember(segments, enabledCategories, safeDuration) {
        segments
            .filter { enabledCategories.contains(it.category) }
            .map { seg ->
                val colorHex = SponsorCategory.entries.firstOrNull { it.key == seg.category }?.colorHex ?: 0xFF00D400
                NormalizedSegment(
                    startFraction = (seg.startMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                    endFraction = (seg.endMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                    color = Color(colorHex).copy(alpha = 0.72f)
                )
            }
    }

    val normalizedChapters = remember(chapters, safeDuration) {
        chapters
            .sortedBy { it.second }
            .map { (title, ms) ->
                NormalizedChapter(
                    title = title,
                    startMs = ms,
                    fraction = (ms.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                )
            }
    }

    val dragMs = (dragFraction * safeDuration).toLong()
    val activeChapterIndex = remember(normalizedChapters, dragMs) {
        normalizedChapters.indexOfLast { it.startMs <= dragMs }
    }
    val activeChapterTitle = if (activeChapterIndex in normalizedChapters.indices) {
        normalizedChapters[activeChapterIndex].title
    } else {
        ""
    }

    Column(modifier = modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = isDragging,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 4.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.88f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    if (activeChapterTitle.isNotBlank()) {
                        Text(
                            text = activeChapterTitle,
                            color = Color.White.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = FormatUtils.formatDurationMs(dragMs),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .systemGestureExclusion()
                    .pointerInput(safeDuration) {
                        detectTapGestures { offset ->
                            val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeekTo((fraction * safeDuration).toLong())
                        }
                    }
                    .pointerInput(safeDuration, normalizedChapters) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                dragFraction = f
                                val ms = (f * safeDuration).toLong()
                                lastHapticChapterIndex = normalizedChapters.indexOfLast { it.startMs <= ms }
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val f = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                dragFraction = f
                                if (normalizedChapters.isNotEmpty()) {
                                    val ms = (f * safeDuration).toLong()
                                    val idx = normalizedChapters.indexOfLast { it.startMs <= ms }
                                    if (idx != lastHapticChapterIndex && idx >= 0) {
                                        lastHapticChapterIndex = idx
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                            onDragEnd = {
                                onSeekTo((dragFraction * safeDuration).toLong())
                                isDragging = false
                                lastHapticChapterIndex = -1
                            },
                            onDragCancel = {
                                isDragging = false
                                lastHapticChapterIndex = -1
                            }
                        )
                    }
            ) {
                val trackHeight = if (isDragging) 7.dp.toPx() else 4.dp.toPx()
                val trackTop = (size.height - trackHeight) / 2f
                val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.25f),
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width, trackHeight),
                    cornerRadius = radius
                )

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.45f),
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width * bufferedFraction, trackHeight),
                    cornerRadius = radius
                )

                normalizedSegments.forEach { seg ->
                    val startX = seg.startFraction * size.width
                    val endX = seg.endFraction * size.width
                    val segWidth = (endX - startX).coerceAtLeast(3.dp.toPx())
                    drawRoundRect(
                        color = seg.color,
                        topLeft = Offset(startX, trackTop),
                        size = Size(segWidth, trackHeight),
                        cornerRadius = radius
                    )
                }

                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width * currentFraction, trackHeight),
                    cornerRadius = radius
                )

                // Subtle vertical chapter boundary dividers
                val tickWidth = 1.5.dp.toPx()
                normalizedChapters.forEach { ch ->
                    if (ch.fraction > 0.01f && ch.fraction < 0.99f) {
                        val x = ch.fraction * size.width
                        drawRect(
                            color = Color.Black.copy(alpha = 0.72f),
                            topLeft = Offset(x - tickWidth / 2f, trackTop - 1.dp.toPx()),
                            size = Size(tickWidth, trackHeight + 2.dp.toPx())
                        )
                    }
                }

                if (abStartMs != null) {
                    val aX = (abStartMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) * size.width
                    val bX = ((abEndMs ?: safeDuration).toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) * size.width
                    if (bX > aX) {
                        drawRoundRect(
                            color = Color(0xFF22D3EE).copy(alpha = 0.42f),
                            topLeft = Offset(aX, trackTop - 3.dp.toPx()),
                            size = Size((bX - aX).coerceAtLeast(4.dp.toPx()), trackHeight + 6.dp.toPx()),
                            cornerRadius = radius
                        )
                    }
                    drawCircle(color = Color(0xFF22D3EE), radius = 4.dp.toPx(), center = Offset(aX, size.height / 2f))
                    if (abEndMs != null) {
                        drawCircle(color = Color(0xFF22D3EE), radius = 4.dp.toPx(), center = Offset(bX, size.height / 2f))
                    }
                }

                val thumbRadius = if (isDragging) 10.dp.toPx() else 6.5.dp.toPx()
                drawCircle(
                    color = activeColor,
                    radius = thumbRadius,
                    center = Offset(size.width * currentFraction, size.height / 2f)
                )
            }
        }
    }
}
