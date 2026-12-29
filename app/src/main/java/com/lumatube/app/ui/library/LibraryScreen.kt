package com.lumatube.app.ui.library

import androidx.compose.foundation.background
import com.lumatube.app.ui.theme.lumaGlass
import com.lumatube.app.ui.theme.LocalLumaTokens
import com.lumatube.app.ui.theme.tabular
import com.lumatube.app.ui.theme.LumaPink
import com.lumatube.app.ui.motion.tactilePress
import com.lumatube.app.ui.motion.LumaMotion
import com.lumatube.app.ui.motion.LumaHaptics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Surface
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    var selectedCreatorId by remember { mutableStateOf<String?>(null) }
    var selectedSubGroup by remember { mutableStateOf("All") }
    val subGroups = remember { listOf("All", "Tech", "Study", "Favorites") }
    val haptic = LocalHapticFeedback.current
    var longPressSubId by remember { mutableStateOf<String?>(null) }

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

            val watchLaterSeconds = remember(state.watchLater) {
                state.watchLater.sumOf { it.durationSeconds.coerceAtLeast(0L) }
            }
            val watchLaterRuntimeText = remember(watchLaterSeconds) {
                val hrs = watchLaterSeconds / 3600L
                val mins = (watchLaterSeconds % 3600L) / 60L
                when {
                    hrs > 0 -> "${hrs}h ${mins}m queued"
                    mins > 0 -> "${mins}m queued"
                    else -> "${state.watchLater.size} saved"
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    BentoLibraryTile(
                        title = "Subs",
                        subtitle = "${state.subscriptions.size} channels",
                        icon = Icons.Rounded.Subscriptions,
                        tint = Color(0xFFFF2E63),
                        selected = selectedTab == LibraryTab.SUBSCRIPTIONS,
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 8.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
                        onClick = { selectedTab = LibraryTab.SUBSCRIPTIONS },
                        modifier = Modifier.weight(1f)
                    )
                    BentoLibraryTile(
                        title = "Watch History",
                        subtitle = "${state.history.size} watched",
                        icon = Icons.Rounded.History,
                        tint = Color(0xFF4DA3FF),
                        selected = selectedTab == LibraryTab.HISTORY,
                        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 20.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
                        onClick = { selectedTab = LibraryTab.HISTORY },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    BentoLibraryTile(
                        title = "Watch Later",
                        subtitle = watchLaterRuntimeText,
                        icon = Icons.Rounded.BookmarkBorder,
                        tint = Color(0xFFFF9F43),
                        selected = selectedTab == LibraryTab.WATCH_LATER,
                        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 20.dp, bottomEnd = 8.dp),
                        onClick = { selectedTab = LibraryTab.WATCH_LATER },
                        modifier = Modifier.weight(1f)
                    )
                    BentoLibraryTile(
                        title = "Playlists",
                        subtitle = "${state.playlists.size} lists",
                        icon = Icons.Rounded.PlaylistPlay,
                        tint = Color(0xFF2ED573),
                        selected = selectedTab == LibraryTab.PLAYLISTS,
                        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 8.dp, bottomEnd = 20.dp),
                        onClick = { selectedTab = LibraryTab.PLAYLISTS },
                        modifier = Modifier.weight(1f)
                    )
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
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 48.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .lumaGlass(RoundedCornerShape(28.dp), tokens = LocalLumaTokens.current)
                                    .padding(horizontal = 24.dp, vertical = 32.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(LumaPink.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Subscriptions,
                                        contentDescription = null,
                                        tint = LumaPink,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = "No subscriptions yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Your channels stay private on this device. Import from Google or Takeout CSV anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(20.dp))
                                Button(
                                    onClick = onSettingsClick,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
                                ) {
                                    Text("Import Subscriptions", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    } else {
                        val visibleSubs = remember(state.subscriptions, selectedCreatorId, selectedSubGroup) {
                            val byCreator = if (selectedCreatorId != null) {
                                state.subscriptions.filter { it.channelId == selectedCreatorId }
                            } else {
                                state.subscriptions
                            }
                            if (selectedSubGroup == "All") byCreator else byCreator
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomPadding + 108.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // 56.dp circular creator avatar strip with ambient selected ring
                            item(key = "creator_strip", contentType = "creator_strip") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(
                                        items = state.subscriptions,
                                        key = { "av_${it.channelId}" },
                                        contentType = { "creator_avatar" }
                                    ) { sub ->
                                        val isSelected = selectedCreatorId == sub.channelId
                                        val scale by animateFloatAsState(
                                            targetValue = if (isSelected) 1.06f else 1.0f,
                                            animationSpec = LumaMotion.ExpressiveBounce,
                                            label = "sub_av_scale"
                                        )
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(64.dp)
                                                .graphicsLayer {
                                                    scaleX = scale
                                                    scaleY = scale
                                                }
                                                .combinedClickable(
                                                    onClick = {
                                                        LumaHaptics.actionPulse(haptic)
                                                        selectedCreatorId = if (isSelected) null else sub.channelId
                                                    },
                                                    onLongClick = {
                                                        LumaHaptics.longPress(haptic)
                                                        longPressSubId = sub.channelId
                                                    }
                                                )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape)
                                                    .border(
                                                        width = if (isSelected) 2.dp else 1.dp,
                                                        color = if (isSelected) LumaPink else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                                        shape = CircleShape
                                                    )
                                                    .padding(3.dp)
                                            ) {
                                                AsyncImage(
                                                    model = sub.avatarUrl,
                                                    contentDescription = sub.channelName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                )
                                            }
                                            Spacer(Modifier.height(5.dp))
                                            Text(
                                                text = sub.channelName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Folder / Group pill strip
                            item(key = "sub_groups", contentType = "group_pills") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(
                                        items = subGroups,
                                        key = { "grp_$it" },
                                        contentType = { "group_pill" }
                                    ) { grp ->
                                        val selected = selectedSubGroup == grp
                                        val pInt = remember { MutableInteractionSource() }
                                        val bg by animateColorAsState(
                                            targetValue = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainer,
                                            animationSpec = tween(200),
                                            label = "grp_bg_$grp"
                                        )
                                        val fg by animateColorAsState(
                                            targetValue = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                                            animationSpec = tween(200),
                                            label = "grp_fg_$grp"
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = bg,
                                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                                            modifier = Modifier
                                                .tactilePress(pInt, pressedScale = 0.96f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable(interactionSource = pInt, indication = null) {
                                                    LumaHaptics.actionPulse(haptic)
                                                    selectedSubGroup = grp
                                                }
                                        ) {
                                            Text(
                                                text = grp,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = fg,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "subs_header", contentType = "section_header") {
                                Text(
                                    text = if (selectedCreatorId != null) "SELECTED CHANNEL" else "CHANNELS (${visibleSubs.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF8E8E98),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }

                            items(
                                items = visibleSubs,
                                key = { it.channelId },
                                contentType = { "subscription_row" }
                            ) { sub ->
                                val rowInt = remember { MutableInteractionSource() }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .tactilePress(rowInt, pressedScale = 0.98f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .combinedClickable(
                                            interactionSource = rowInt,
                                            indication = null,
                                            onClick = { onChannelClick(sub.channelUrl) },
                                            onLongClick = {
                                                LumaHaptics.longPress(haptic)
                                                longPressSubId = sub.channelId
                                            }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = sub.avatarUrl,
                                            contentDescription = sub.channelName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Text(
                                            text = sub.channelName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFFF5F5F7),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { viewModel.unsubscribe(sub) }) {
                                            Text("Remove")
                                        }
                                    }
                                }
                            }
                        }

                        longPressSubId?.let { targetId ->
                            val targetSub = state.subscriptions.firstOrNull { it.channelId == targetId }
                            if (targetSub != null) {
                                AlertDialog(
                                    onDismissRequest = { longPressSubId = null },
                                    containerColor = Color(0xFF14141A),
                                    title = { Text(targetSub.channelName) },
                                    text = { Text("Open channel page or remove from your local subscriptions?") },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            longPressSubId = null
                                            onChannelClick(targetSub.channelUrl)
                                        }) { Text("Open Channel") }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = {
                                            viewModel.unsubscribe(targetSub)
                                            if (selectedCreatorId == targetSub.channelId) selectedCreatorId = null
                                            longPressSubId = null
                                        }) { Text("Unfollow") }
                                    }
                                )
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
                            contentPadding = PaddingValues(bottom = bottomPadding + 108.dp),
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
                            contentPadding = PaddingValues(bottom = bottomPadding + 108.dp),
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
                                bottom = bottomPadding + 108.dp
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
                                            Box(modifier = Modifier.width(64.dp).height(44.dp)) {
                                                val secondThumb = items.getOrNull(1)?.thumbnailUrl
                                                val firstThumb = items.firstOrNull()?.thumbnailUrl
                                                if (!secondThumb.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = secondThumb,
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(width = 52.dp, height = 34.dp)
                                                            .align(Alignment.TopEnd)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(Color(0xFF1F1F28))
                                                    )
                                                }
                                                if (!firstThumb.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = firstThumb,
                                                        contentDescription = playlist.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(width = 56.dp, height = 36.dp)
                                                            .align(Alignment.BottomStart)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                                            .background(Color(0xFF1A1A22))
                                                    )
                                                } else {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(width = 56.dp, height = 36.dp)
                                                            .align(Alignment.CenterStart)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(Color(0xFF1E1E28))
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.PlaylistPlay,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            val plSeconds = items.sumOf { it.durationSeconds.coerceAtLeast(0L) }
                                            val plRuntime = if (plSeconds >= 3600L) "${plSeconds / 3600L}h ${(plSeconds % 3600L) / 60L}m" else "${plSeconds / 60L}m"
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = playlist.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (plSeconds > 0L) "${items.size} videos • $plRuntime" else "${items.size} videos",
                                                    style = MaterialTheme.typography.bodySmall.tabular(),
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

@Composable
private fun BentoLibraryTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    selected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileInteraction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (selected) tint.copy(alpha = 0.16f) else Color(0xFF121218),
        animationSpec = tween(220),
        label = "bento_bg_$title"
    )
    Surface(
        shape = shape,
        color = bg,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) tint.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f)
        ),
        modifier = modifier
            .tactilePress(tileInteraction, pressedScale = 0.96f)
            .clip(shape)
            .clickable(interactionSource = tileInteraction, indication = null, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tint.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF5F5F7),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = Color(0xFF9E9EA8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
