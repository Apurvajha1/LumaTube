package com.lumatube.app.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.lumatube.app.ui.motion.LumaHaptics
import com.lumatube.app.ui.motion.tactilePress
import com.lumatube.app.ui.theme.LumaGlassBorder
import com.lumatube.app.ui.theme.LumaPink
import com.lumatube.app.ui.theme.tabular
import com.lumatube.app.util.FormatUtils

@Immutable
data class WatchActionUiState(
    val likeCount: Long,
    val dislikeCount: Long,
    val isLiked: Boolean,
    val isDisliked: Boolean,
    val isSaved: Boolean
)

/**
 * Isolated action rail that NEVER receives currentPositionMs or raw PlayerState,
 * preventing second-by-second recomposition flicker during playback.
 */
@Composable
fun WatchActionRail(
    state: WatchActionUiState,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onBookmarkMoment: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        item(key = "like") {
            val label = if (state.likeCount > 0L) FormatUtils.formatCount(state.likeCount) else "Like"
            GlassActionPill(
                icon = if (state.isLiked) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                label = label,
                active = state.isLiked,
                onClick = {
                    LumaHaptics.actionPulse(haptic)
                    onLike()
                }
            )
        }
        item(key = "dislike") {
            var cachedDislikes by remember { mutableLongStateOf(0L) }
            if (state.dislikeCount > 0L && state.dislikeCount != cachedDislikes) {
                cachedDislikes = state.dislikeCount
            }
            val label = if (cachedDislikes > 0L) FormatUtils.formatCount(cachedDislikes) else "Dislike"
            GlassActionPill(
                icon = if (state.isDisliked) Icons.Rounded.ThumbDown else Icons.Rounded.ThumbDownOffAlt,
                label = label,
                active = state.isDisliked,
                onClick = {
                    LumaHaptics.actionPulse(haptic)
                    onDislike()
                }
            )
        }
        item(key = "details") {
            GlassActionPill(
                icon = Icons.Rounded.Description,
                label = "Details",
                active = false,
                onClick = onOpenDetails
            )
        }
        item(key = "save") {
            GlassActionPill(
                icon = if (state.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                label = if (state.isSaved) "Saved" else "Save",
                active = state.isSaved,
                onClick = {
                    LumaHaptics.actionPulse(haptic)
                    onSave()
                }
            )
        }
        item(key = "bookmark") {
            GlassActionPill(
                icon = Icons.Rounded.PlaylistAdd,
                label = "Bookmark",
                active = false,
                onClick = onBookmarkMoment
            )
        }
        item(key = "share") {
            GlassActionPill(
                icon = Icons.Rounded.Share,
                label = "Share",
                active = false,
                onClick = onShare
            )
        }
    }
}

@Composable
private fun GlassActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (active) LumaPink.copy(alpha = 0.22f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
        animationSpec = tween(220),
        label = "action_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) LumaPink else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(220),
        label = "action_pill_fg"
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.dp, if (active) LumaPink.copy(alpha = 0.45f) else LumaGlassBorder),
        modifier = Modifier
            .widthIn(min = 72.dp)
            .tactilePress(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
