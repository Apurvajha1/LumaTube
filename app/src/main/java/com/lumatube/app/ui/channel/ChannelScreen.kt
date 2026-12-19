package com.lumatube.app.ui.channel

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.ui.components.EmptyState
import com.lumatube.app.ui.components.ErrorState
import com.lumatube.app.ui.components.VideoCard
import com.lumatube.app.ui.components.VideoCardSkeleton
import com.lumatube.app.util.FormatUtils

private enum class ChannelTab(val label: String) {
    HOME("Home"),
    VIDEOS("Videos"),
    SHORTS("Shorts"),
    ABOUT("About")
}

private enum class ChannelSort(val label: String) {
    LATEST("Latest"),
    POPULAR("Popular")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelScreen(
    viewModel: ChannelViewModel,
    onBack: () -> Unit,
    onVideoClick: (VideoItem, List<VideoItem>) -> Unit,
    onVideoMenuClick: (VideoItem) -> Unit,
    bottomPadding: Dp
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var selectedTab by remember { mutableStateOf(ChannelTab.HOME) }
    var selectedSort by remember { mutableStateOf(ChannelSort.LATEST) }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
    }

    LaunchedEffect(shouldLoadMore, state.channel?.nextPageToken) {
        if (shouldLoadMore && state.channel?.nextPageToken != null && !state.isLoadingMore) {
            viewModel.loadMore()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = state.channel?.name ?: "Channel",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        val channel = state.channel
        when {
            state.isLoading -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(3, key = { "cskel_$it" }) { VideoCardSkeleton() }
                }
            }
            state.errorMessage != null || channel == null -> {
                ErrorState(
                    message = state.errorMessage ?: "Channel unavailable.",
                    onRetry = viewModel::loadChannel,
                    modifier = Modifier.padding(top = 64.dp)
                )
            }
            else -> {
                val longVideos = remember(channel.videos, selectedSort) {
                    val base = channel.videos.filterNot { it.isShort }
                    when (selectedSort) {
                        ChannelSort.LATEST -> base
                        ChannelSort.POPULAR -> base.sortedByDescending { it.viewCount }
                    }
                }
                val shortVideos = remember(channel.videos) {
                    channel.videos.filter { it.isShort }
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (!channel.bannerUrl.isNullOrBlank()) {
                        item(key = "banner") {
                            AsyncImage(
                                model = channel.bannerUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        }
                    }

                    item(key = "header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AsyncImage(
                                        model = channel.avatarUrl,
                                        contentDescription = channel.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = channel.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                if (channel.subscriberCount >= 0) {
                                                    append("${FormatUtils.formatCount(channel.subscriberCount)} subscribers")
                                                }
                                                if (channel.videos.isNotEmpty()) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append("${channel.videos.size} videos")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (state.isSubscribed) {
                                    FilledTonalButton(onClick = viewModel::toggleSubscribe) {
                                        Text("Subscribed")
                                    }
                                } else {
                                    Button(onClick = viewModel::toggleSubscribe) {
                                        Text("Subscribe")
                                    }
                                }
                            }
                        }
                    }

                    item(key = "tabs") {
                        ScrollableTabRow(
                            selectedTabIndex = selectedTab.ordinal,
                            edgePadding = 16.dp,
                            containerColor = MaterialTheme.colorScheme.background
                        ) {
                            ChannelTab.entries.forEach { tab ->
                                Tab(
                                    selected = selectedTab == tab,
                                    onClick = { selectedTab = tab },
                                    text = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    when (selectedTab) {
                        ChannelTab.HOME -> {
                            if (channel.videos.isEmpty()) {
                                item(key = "empty_home") {
                                    EmptyState(
                                        icon = Icons.Rounded.VideoLibrary,
                                        title = "No uploads yet",
                                        subtitle = "This channel hasn't published any visible videos.",
                                        modifier = Modifier.padding(top = 48.dp)
                                    )
                                }
                            } else {
                                items(channel.videos, key = { "h_${it.id}" }, contentType = { "card" }) { video ->
                                    VideoCard(
                                        video = video,
                                        onClick = { onVideoClick(video, channel.videos) },
                                        onChannelClick = {},
                                        onMoreClick = { onVideoMenuClick(video) }
                                    )
                                }
                            }
                        }

                        ChannelTab.VIDEOS -> {
                            item(key = "sort_chips") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(ChannelSort.entries) { sort ->
                                        FilterChip(
                                            selected = selectedSort == sort,
                                            onClick = { selectedSort = sort },
                                            label = { Text(sort.label) }
                                        )
                                    }
                                }
                            }
                            if (longVideos.isEmpty()) {
                                item(key = "empty_videos") {
                                    EmptyState(
                                        icon = Icons.Rounded.VideoLibrary,
                                        title = "No long-form videos",
                                        subtitle = "Check the Shorts tab for short vertical uploads.",
                                        modifier = Modifier.padding(top = 48.dp)
                                    )
                                }
                            } else {
                                items(longVideos, key = { "v_${it.id}" }, contentType = { "card" }) { video ->
                                    VideoCard(
                                        video = video,
                                        onClick = { onVideoClick(video, longVideos) },
                                        onChannelClick = {},
                                        onMoreClick = { onVideoMenuClick(video) }
                                    )
                                }
                            }
                        }

                        ChannelTab.SHORTS -> {
                            if (shortVideos.isEmpty()) {
                                item(key = "empty_shorts") {
                                    EmptyState(
                                        icon = Icons.Rounded.SlowMotionVideo,
                                        title = "No Shorts loaded",
                                        subtitle = "Scroll Home or Videos to load more uploads from this channel.",
                                        modifier = Modifier.padding(top = 48.dp)
                                    )
                                }
                            } else {
                                items(shortVideos, key = { "s_${it.id}" }, contentType = { "card" }) { video ->
                                    VideoCard(
                                        video = video,
                                        onClick = { onVideoClick(video, shortVideos) },
                                        onChannelClick = {},
                                        onMoreClick = { onVideoMenuClick(video) }
                                    )
                                }
                            }
                        }

                        ChannelTab.ABOUT -> {
                            item(key = "about_card") {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "About ${channel.name}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = channel.description.ifBlank { "No channel description provided." },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (channel.subscriberCount >= 0) {
                                            Spacer(Modifier.height(12.dp))
                                            Text(
                                                text = "Subscribers: ${FormatUtils.formatCount(channel.subscriberCount)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.isLoadingMore && (selectedTab == ChannelTab.HOME || selectedTab == ChannelTab.VIDEOS)) {
                        item(key = "loading_more_channel") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
