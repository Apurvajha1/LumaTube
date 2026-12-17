package com.lumatube.app.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.ui.components.CompactVideoRow
import com.lumatube.app.ui.components.EmptyState
import com.lumatube.app.ui.components.VideoCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onVideoClick: (VideoItem, List<VideoItem>) -> Unit,
    onChannelClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    bottomPadding: Dp
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf(LibraryTab.SUBSCRIPTIONS) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var expandedPlaylistId by remember { mutableStateOf<Long?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        text = "Library",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (selectedTab == LibraryTab.HISTORY && state.history.isNotEmpty()) {
                        TextButton(onClick = viewModel::clearHistory) {
                            Text("Clear")
                        }
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                LibraryStatChip("Subs", state.subscriptions.size.toString(), selectedTab == LibraryTab.SUBSCRIPTIONS) {
                    selectedTab = LibraryTab.SUBSCRIPTIONS
                }
                LibraryStatChip("History", state.history.size.toString(), selectedTab == LibraryTab.HISTORY) {
                    selectedTab = LibraryTab.HISTORY
                }
                LibraryStatChip("Later", state.watchLater.size.toString(), selectedTab == LibraryTab.WATCH_LATER) {
                    selectedTab = LibraryTab.WATCH_LATER
                }
                LibraryStatChip("Lists", state.playlists.size.toString(), selectedTab == LibraryTab.PLAYLISTS) {
                    selectedTab = LibraryTab.PLAYLISTS
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab.ordinal,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                LibraryTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tab.label) }
                    )
                }
            }

            when (selectedTab) {
                LibraryTab.SUBSCRIPTIONS -> {
                    if (state.subscriptions.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.Subscriptions,
                            title = "No subscriptions",
                            subtitle = "Your subscriptions are stored privately on this device.",
                            modifier = Modifier.padding(top = 72.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.subscriptions, key = { it.channelId }) { sub ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onChannelClick(sub.channelUrl) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = sub.avatarUrl,
                                        contentDescription = sub.channelName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Text(
                                        text = sub.channelName,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { viewModel.unsubscribe(sub) }) {
                                        Text("Remove")
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.HISTORY -> {
                    if (state.history.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.History,
                            title = "No watch history",
                            subtitle = "Videos you watch will show up here with resume timestamps.",
                            modifier = Modifier.padding(top = 72.dp)
                        )
                    } else {
                        val mapped = remember(state.history) {
                            state.history.map {
                                VideoItem(
                                    id = it.videoId,
                                    title = it.title,
                                    channelName = it.channelName,
                                    channelUrl = it.channelUrl,
                                    channelAvatarUrl = null,
                                    thumbnailUrl = it.thumbnailUrl,
                                    durationSeconds = it.durationSeconds,
                                    viewCount = it.viewCount,
                                    uploadDateText = it.uploadDateText
                                )
                            }
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.history, key = { it.videoId }) { item ->
                                val video = VideoItem(
                                    id = item.videoId,
                                    title = item.title,
                                    channelName = item.channelName,
                                    channelUrl = item.channelUrl,
                                    channelAvatarUrl = null,
                                    thumbnailUrl = item.thumbnailUrl,
                                    durationSeconds = item.durationSeconds,
                                    viewCount = item.viewCount,
                                    uploadDateText = item.uploadDateText
                                )
                                val progress = if (item.durationSeconds > 0) {
                                    (item.lastPositionMs.toFloat() / (item.durationSeconds * 1000f))
                                } else null

                                VideoCard(
                                    video = video,
                                    progressFraction = progress,
                                    onClick = { onVideoClick(video, mapped) },
                                    onChannelClick = {
                                        if (item.channelUrl.isNotBlank()) onChannelClick(item.channelUrl)
                                    },
                                    onMoreClick = { viewModel.removeFromHistory(item.videoId) }
                                )
                            }
                        }
                    }
                }

                LibraryTab.WATCH_LATER -> {
                    if (state.watchLater.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.BookmarkBorder,
                            title = "Watch Later is empty",
                            subtitle = "Save videos from the feed or player to watch anytime.",
                            modifier = Modifier.padding(top = 72.dp)
                        )
                    } else {
                        val mapped = remember(state.watchLater) {
                            state.watchLater.map {
                                VideoItem(
                                    id = it.videoId,
                                    title = it.title,
                                    channelName = it.channelName,
                                    channelUrl = it.channelUrl,
                                    channelAvatarUrl = null,
                                    thumbnailUrl = it.thumbnailUrl,
                                    durationSeconds = it.durationSeconds,
                                    viewCount = it.viewCount,
                                    uploadDateText = it.uploadDateText
                                )
                            }
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(mapped, key = { it.id }) { video ->
                                CompactVideoRow(
                                    video = video,
                                    onClick = { onVideoClick(video, mapped) },
                                    trailingAction = {
                                        IconButton(onClick = { viewModel.removeFromWatchLater(video) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove")
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                LibraryTab.PLAYLISTS -> {
                    if (state.playlists.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.PlaylistPlay,
                            title = "No custom playlists",
                            subtitle = "Tap + to create a local playlist.",
                            modifier = Modifier.padding(top = 72.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = bottomPadding + 88.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.playlists, key = { it.id }) { playlist ->
                                val items = state.playlistItemsMap[playlist.id].orEmpty()
                                val isExpanded = expandedPlaylistId == playlist.id
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    expandedPlaylistId = if (isExpanded) null else playlist.id
                                                }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.PlaylistPlay,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = playlist.name,
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    text = "${items.size} videos",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { viewModel.deletePlaylist(playlist.id) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete playlist"
                                                )
                                            }
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = null
                                            )
                                        }

                                        if (isExpanded) {
                                            if (items.isEmpty()) {
                                                Text(
                                                    text = "No videos in this playlist yet.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(16.dp)
                                                )
                                            } else {
                                                val mapped = items.map {
                                                    VideoItem(
                                                        id = it.videoId,
                                                        title = it.title,
                                                        channelName = it.channelName,
                                                        channelUrl = it.channelUrl,
                                                        channelAvatarUrl = null,
                                                        thumbnailUrl = it.thumbnailUrl,
                                                        durationSeconds = it.durationSeconds,
                                                        viewCount = it.viewCount,
                                                        uploadDateText = it.uploadDateText
                                                    )
                                                }
                                                mapped.forEach { video ->
                                                    CompactVideoRow(
                                                        video = video,
                                                        onClick = { onVideoClick(video, mapped) },
                                                        trailingAction = {
                                                            IconButton(
                                                                onClick = {
                                                                    viewModel.removeFromPlaylist(playlist.id, video.id)
                                                                }
                                                            ) {
                                                                Icon(
                                                                    Icons.Rounded.DeleteOutline,
                                                                    contentDescription = "Remove"
                                                                )
                                                            }
                                                        }
                                                    )
                                                }
                                                Spacer(Modifier.height(6.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedTab == LibraryTab.PLAYLISTS) {
            FloatingActionButton(
                onClick = { showCreatePlaylistDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = bottomPadding + 20.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create playlist")
            }
        }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createPlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreatePlaylistDialog = false
                    },
                    enabled = newPlaylistName.isNotBlank()
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}


@Composable
private fun androidx.compose.foundation.layout.RowScope.LibraryStatChip(
    label: String,
    count: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.weight(1f)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            Text(
                text = count,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
