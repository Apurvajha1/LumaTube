package com.lumatube.app.ui.home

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.ui.components.CompactVideoRow
import com.lumatube.app.ui.components.EmptyState
import com.lumatube.app.ui.components.ErrorState
import com.lumatube.app.ui.components.VideoCard
import com.lumatube.app.ui.components.VideoCardSkeleton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onVideoClick: (VideoItem, List<VideoItem>) -> Unit,
    onChannelClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onAccountClick: () -> Unit = {},
    onVideoMenuClick: (VideoItem) -> Unit,
    authExpired: Boolean = false,
    bottomPadding: Dp
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
    }

    LaunchedEffect(shouldLoadMore, state.nextPageToken) {
        if (shouldLoadMore && state.nextPageToken != null && !state.isLoadingMore) {
            viewModel.loadMore()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x28FF2E63),
                        Color(0x12FF7B3D),
                        Color.Transparent
                    ),
                    endY = 460f
                )
            )
    ) {
        // Ultra-clean Home top bar — zero theme clutter or ad-free badges plastered here
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFFFF2E63), Color(0xFFFF8C42))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Text(
                        text = "LumaTube",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            actions = {
                IconButton(onClick = onSearchClick) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search")
                }
                IconButton(onClick = onAccountClick) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = "Account",
                        tint = if (state.isSignedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (authExpired && state.isSignedIn) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "YouTube session expired",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    TextButton(onClick = onAccountClick) {
                        Text("Sign in again")
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(HomeFeedTab.entries, key = { it.name }) { tab ->
                FilterChip(
                    selected = state.selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    label = { Text(tab.label) },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                state.isLoading -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(4, key = { "skel_$it" }) { VideoCardSkeleton() }
                    }
                }
                state.errorMessage != null && state.videos.isEmpty() -> {
                    ErrorState(
                        message = state.errorMessage.orEmpty(),
                        onRetry = viewModel::retry,
                        modifier = Modifier.padding(top = 64.dp)
                    )
                }
                state.selectedTab == HomeFeedTab.SUBSCRIPTIONS && state.subscriptionCount == 0 && !state.isSignedIn -> {
                    EmptyState(
                        icon = Icons.Rounded.Subscriptions,
                        title = "No subscriptions yet",
                        subtitle = "Sign in with Google or subscribe to channels to see new uploads here.",
                        modifier = Modifier.padding(top = 72.dp)
                    )
                }
                state.videos.isEmpty() -> {
                    EmptyState(
                        icon = Icons.Rounded.PlayArrow,
                        title = "No videos found",
                        subtitle = "Pull down to refresh or try another category.",
                        modifier = Modifier.padding(top = 72.dp)
                    )
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = state.videos,
                            key = { it.id },
                            contentType = { if (state.compactCards) "compact" else "card" }
                        ) { video ->
                            if (state.compactCards) {
                                CompactVideoRow(
                                    video = video,
                                    onClick = { onVideoClick(video, state.videos) }
                                )
                            } else {
                                VideoCard(
                                    video = video,
                                    onClick = { onVideoClick(video, state.videos) },
                                    onChannelClick = {
                                        if (video.channelUrl.isNotBlank()) onChannelClick(video.channelUrl)
                                    },
                                    onMoreClick = { onVideoMenuClick(video) }
                                )
                            }
                        }

                        if (state.isLoadingMore) {
                            item(key = "loading_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                        } else {
                            item(key = "spacer") { Spacer(Modifier.height(8.dp)) }
                        }
                    }
                }
            }
        }
    }
}
