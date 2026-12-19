package com.lumatube.app.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.lumatube.app.ui.theme.tabular
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumatube.app.data.model.SponsorCategory
import com.lumatube.app.data.model.SponsorSegment
import com.lumatube.app.util.FormatUtils

@Composable
fun SponsorBlockSeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    segments: List<SponsorSegment>,
    enabledCategories: Set<String>,
    onSeekTo: (Long) -> Unit,
    abStartMs: Long? = null,
    abEndMs: Long? = null,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val currentFraction = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val bufferedFraction = (bufferedMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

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
                color = Color.Black.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = FormatUtils.formatDurationMs((dragFraction * safeDuration).toLong()),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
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
                    .pointerInput(safeDuration) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                onSeekTo((dragFraction * safeDuration).toLong())
                                isDragging = false
                            },
                            onDragCancel = { isDragging = false }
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

                segments.filter { enabledCategories.contains(it.category) }.forEach { seg ->
                    val startX = (seg.startMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) * size.width
                    val endX = (seg.endMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) * size.width
                    val segWidth = (endX - startX).coerceAtLeast(3.dp.toPx())
                    val colorHex = SponsorCategory.entries.firstOrNull { it.key == seg.category }?.colorHex ?: 0xFF00D400
                    drawRoundRect(
                        color = Color(colorHex),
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
