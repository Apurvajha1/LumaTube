package com.lumatube.app.ui.player

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.ui.components.CompactVideoRow
import com.lumatube.app.ui.components.ErrorState
import com.lumatube.app.util.FormatUtils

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
    val context = LocalContext.current

    val video = state.currentVideo ?: return

    var isZoomedFill by remember { mutableStateOf(false) }
    var showDescription by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSubtitlesDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var swipeOffsetY by remember { mutableFloatStateOf(0f) }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = swipeOffsetY.coerceAtLeast(0f)
                val progress = (swipeOffsetY / 900f).coerceIn(0f, 0.25f)
                scaleX = 1f - progress * 0.25f
                scaleY = 1f - progress * 0.25f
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
                    .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier.aspectRatio(16f / 9f))
                    .background(Color.Black)
                    .pointerInput(isFullscreen) {
                        if (!isFullscreen) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    if (dragAmount > 0f) {
                                        change.consume()
                                        swipeOffsetY += dragAmount
                                    }
                                },
                                onDragEnd = {
                                    if (swipeOffsetY > 160f) {
                                        viewModel.playerController.collapsePlayer()
                                    }
                                    swipeOffsetY = 0f
                                },
                                onDragCancel = { swipeOffsetY = 0f }
                            )
                        }
                    }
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
                        onToggleAudioOnly = { viewModel.toggleAudioOnly() }
                    )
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
                                    .animateContentSize()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .padding(bottom = 10.dp)
                                        .width(40.dp)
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
                                        Column {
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
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    if (isSubscribed) {
                                        FilledTonalButton(onClick = viewModel::toggleSubscribe) {
                                            Text("Subscribed", maxLines = 1)
                                        }
                                    } else {
                                        Button(onClick = viewModel::toggleSubscribe) {
                                            Text("Subscribe", maxLines = 1)
                                        }
                                    }
                                }

                                Spacer(Modifier.height(14.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item {
                                        PlayerActionPill(
                                            icon = if (isWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            label = if (isWatchLater) "Saved" else "Watch Later",
                                            onClick = viewModel::toggleWatchLater
                                        )
                                    }
                                    item {
                                        PlayerActionPill(
                                            icon = Icons.Rounded.PlaylistAdd,
                                            label = "Playlist",
                                            onClick = { onAddToPlaylistClick(video) }
                                        )
                                    }
                                    item {
                                        PlayerActionPill(
                                            icon = Icons.Rounded.Headphones,
                                            label = if (state.audioOnlyMode) "Video" else "Audio",
                                            onClick = { viewModel.toggleAudioOnly() }
                                        )
                                    }
                                    item {
                                        PlayerActionPill(
                                            icon = Icons.Rounded.QueueMusic,
                                            label = "Queue",
                                            onClick = { showQueueSheet = true }
                                        )
                                    }
                                    item {
                                        PlayerActionPill(
                                            icon = Icons.Rounded.Share,
                                            label = "Share",
                                            onClick = {
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, video.videoUrl)
                                                }
                                                context.startActivity(Intent.createChooser(share, "Share video"))
                                            }
                                        )
                                    }
                                    item {
                                        PlayerActionPill(
                                            icon = Icons.Rounded.OpenInBrowser,
                                            label = "Browser",
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(video.videoUrl)))
                                                }
                                            }
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = showDescription) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp)
                                    ) {
                                        Text(
                                            text = state.videoDetails?.description?.ifBlank { "No description." }
                                                ?: "Loading description...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "divider") {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Up Next",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }

                        items(state.queue.filter { it.id != video.id }.distinctBy { it.id }, key = { "upnext_${it.id}" }) { next ->
                            CompactVideoRow(
                                video = next,
                                onClick = {
                                    viewModel.playerController.playVideo(
                                        video = next,
                                        expand = true,
                                        initialQueue = state.queue
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQualityDialog && state.videoDetails != null) {
        val options = remember(state.videoDetails) {
            viewModel.getQualityOptions(state.videoDetails!!)
        }
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text("Video Quality") },
            text = {
                LazyColumn {
                    items(options, key = { "${it.label}_${it.isVideoOnly}" }) { stream ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectQuality(stream)
                                    showQualityDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.selectedQualityLabel == stream.label && !state.audioOnlyMode,
                                onClick = {
                                    viewModel.selectQuality(stream)
                                    showQualityDialog = false
                                }
                            )
                            Text(
                                text = if (stream.isVideoOnly) "${stream.label} (adaptive)" else stream.label,
                                style = MaterialTheme.typography.bodyLarge
                            )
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
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setSpeed(spd)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.playbackSpeed == spd,
                                onClick = {
                                    viewModel.setSpeed(spd)
                                    showSpeedDialog = false
                                }
                            )
                            Text("${spd}x", style = MaterialTheme.typography.bodyLarge)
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
        val subtitles = state.videoDetails?.subtitles.orEmpty()
        AlertDialog(
            onDismissRequest = { showSubtitlesDialog = false },
            title = { Text("Captions / Subtitles") },
            text = {
                LazyColumn {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectSubtitle(null)
                                    showSubtitlesDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.selectedSubtitle == null,
                                onClick = {
                                    viewModel.selectSubtitle(null)
                                    showSubtitlesDialog = false
                                }
                            )
                            Text("Off", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    items(subtitles, key = { "${it.languageCode}_${it.url.hashCode()}" }) { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectSubtitle(sub)
                                    showSubtitlesDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.selectedSubtitle?.url == sub.url,
                                onClick = {
                                    viewModel.selectSubtitle(sub)
                                    showSubtitlesDialog = false
                                }
                            )
                            Text(sub.displayName, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSubtitlesDialog = false }) { Text("Close") }
            }
        )
    }

    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }) {
            Text(
                text = "Up Next Queue (${state.queue.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
                items(state.queue, key = { "q_${it.id}" }) { item ->
                    CompactVideoRow(
                        video = item,
                        onClick = {
                            viewModel.playerController.playVideo(
                                video = item,
                                expand = true,
                                initialQueue = state.queue
                            )
                            showQueueSheet = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    video: VideoItem,
    viewModel: PlayerViewModel,
    onDismiss: () -> Unit
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save to playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                playlists.forEach { playlist ->
                    TextButton(
                        onClick = {
                            viewModel.addVideoToPlaylist(playlist.id, video)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(playlist.name, modifier = Modifier.fillMaxWidth())
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Or create new playlist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.createPlaylistAndAdd(newName, video)
                    onDismiss()
                },
                enabled = newName.isNotBlank()
            ) {
                Text("Create & Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
