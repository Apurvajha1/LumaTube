package com.lumatube.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.ui.components.CompactVideoRow
import com.lumatube.app.ui.components.EmptyState
import com.lumatube.app.ui.components.ErrorState
import com.lumatube.app.ui.components.VideoCard
import com.lumatube.app.ui.motion.FeedCardSkeleton
import com.lumatube.app.ui.motion.HeroSkeleton
import com.lumatube.app.ui.motion.LumaHaptics
import com.lumatube.app.ui.motion.LumaMotion
import com.lumatube.app.ui.motion.rememberSharedShimmerBrush
import com.lumatube.app.ui.motion.staggeredEntrance
import com.lumatube.app.ui.motion.tactilePress
import com.lumatube.app.ui.theme.LumaPink
import com.lumatube.app.ui.theme.LocalLumaTokens
import com.lumatube.app.ui.theme.lumaGlass
import com.lumatube.app.ui.theme.tabular
import com.lumatube.app.util.FormatUtils
import kotlinx.coroutines.launch

private enum class IntentMode(val label: String) {
    ALL("All"),
    QUICK("Quick"),
    LEARN("Learn"),
    DEEP_DIVE("Deep Dive"),
    LIVE("Live")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onVideoClick: (VideoItem, List<VideoItem>) -> Unit,
    onChannelClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onVideoMenuClick: (VideoItem) -> Unit,
    bottomPadding: Dp,
    onSettingsClick: () -> Unit = {},
    onAddToQueue: (VideoItem) -> Unit = {},
    onToggleWatchLater: (VideoItem) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var intentMode by remember { mutableStateOf(IntentMode.ALL) }

    val filteredVideos = remember(state.videos, intentMode) {
        when (intentMode) {
            IntentMode.ALL -> state.videos
            IntentMode.QUICK -> state.videos.filter { !it.isLive && it.durationSeconds in 1..600 }
            IntentMode.LEARN -> state.videos.filter { v ->
                val t = "${v.title} ${v.channelName}".lowercase()
                t.contains("learn") || t.contains("tutorial") || t.contains("explained") ||
                    t.contains("guide") || t.contains("course") || t.contains("lecture") ||
                    t.contains("science") || t.contains("how to")
            }
            IntentMode.DEEP_DIVE -> state.videos.filter { !it.isLive && it.durationSeconds >= 1200 }
            IntentMode.LIVE -> state.videos.filter { it.isLive }
        }.ifEmpty { if (intentMode == IntentMode.ALL) state.videos else emptyList() }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
    }

    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    LaunchedEffect(shouldLoadMore, state.nextPageToken) {
        if (shouldLoadMore && state.nextPageToken != null && !state.isLoadingMore) {
            viewModel.loadMore()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF000000))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal top bar with frosted circular Search & Settings pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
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
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                val searchInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .tactilePress(searchInteraction, pressedScale = 0.92f)
                        .lumaGlass(shape = CircleShape, tokens = LocalLumaTokens.current)
                        .clickable(interactionSource = searchInteraction, indication = null, onClick = onSearchClick)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))

                val settingsInteraction = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .tactilePress(settingsInteraction, pressedScale = 0.92f)
                        .lumaGlass(shape = CircleShape, tokens = LocalLumaTokens.current)
                        .clickable(interactionSource = settingsInteraction, indication = null, onClick = onSettingsClick)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Intent Mode Chip Bar (All • Quick • Learn • Deep Dive • Live)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = IntentMode.entries,
                    key = { "intent_${it.name}" },
                    contentType = { "intent_chip" }
                ) { mode ->
                    val selected = intentMode == mode
                    val chipInteraction = remember { MutableInteractionSource() }
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainer,
                        animationSpec = tween(200),
                        label = "intent_bg_${mode.name}"
                    )
                    val fgColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(200),
                        label = "intent_fg_${mode.name}"
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = bgColor,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                        modifier = Modifier
                            .tactilePress(chipInteraction, pressedScale = 0.96f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(interactionSource = chipInteraction, indication = null) {
                                LumaHaptics.actionPulse(haptic)
                                intentMode = mode
                            }
                    ) {
                        Text(
                            text = if (mode == IntentMode.QUICK) "Quick (<10m)" else mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = fgColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    state.isLoading -> {
                        val shimmerBrush = rememberSharedShimmerBrush()
                        LazyColumn(
                            contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding + 100.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item(key = "hero_skel", contentType = "hero_skeleton") {
                                HeroSkeleton(brush = shimmerBrush)
                                Spacer(Modifier.height(14.dp))
                            }
                            items(4, key = { "skel_$it" }, contentType = { "feed_skeleton" }) {
                                FeedCardSkeleton(brush = shimmerBrush)
                            }
                        }
                    }
                    state.errorMessage != null && state.videos.isEmpty() -> {
                        ErrorState(
                            message = state.errorMessage.orEmpty(),
                            onRetry = viewModel::retry,
                            modifier = Modifier.padding(top = 64.dp)
                        )
                    }
                    state.selectedTab == HomeFeedTab.SUBSCRIPTIONS && state.subscriptionCount == 0 -> {
                        EmptyState(
                            icon = Icons.Rounded.Subscriptions,
                            title = "No subscriptions yet",
                            subtitle = "Subscribe to channels locally or import Takeout CSV in Settings → Backup.",
                            modifier = Modifier.padding(top = 72.dp)
                        )
                    }
                    filteredVideos.isEmpty() -> {
                        EmptyState(
                            icon = Icons.Rounded.PlayArrow,
                            title = if (intentMode == IntentMode.ALL) "No videos found" else "No ${intentMode.label.lowercase()} videos here",
                            subtitle = "Try switching back to All or pull down to refresh.",
                            modifier = Modifier.padding(top = 72.dp)
                        )
                    }
                    else -> {
                        AnimatedContent(
                            targetState = Pair(state.selectedTab, intentMode),
                            transitionSpec = {
                                (fadeIn(LumaMotion.OverlayFade) + slideInHorizontally { (it * 0.04f).toInt() }) togetherWith
                                    (fadeOut(LumaMotion.OverlayFade) + slideOutHorizontally { -(it * 0.04f).toInt() })
                            },
                            label = "home_feed_transition"
                        ) { _ ->
                            val heroVideo = if (!state.compactCards) filteredVideos.firstOrNull() else null
                            val feedVideos = if (heroVideo != null) filteredVideos.drop(1) else filteredVideos

                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding + 104.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (heroVideo != null) {
                                    item(key = "hero_${heroVideo.id}", contentType = "hero_card") {
                                        FeaturedHeroCard(
                                            video = heroVideo,
                                            onClick = { onVideoClick(heroVideo, filteredVideos) },
                                            onWatchLaterClick = {
                                                LumaHaptics.actionPulse(haptic)
                                                onToggleWatchLater(heroVideo)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Saved to Watch Later")
                                                }
                                            },
                                            modifier = Modifier.staggeredEntrance(0)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                    }
                                }

                                itemsIndexed(
                                    items = feedVideos,
                                    key = { _, it -> it.id },
                                    contentType = { _, _ -> if (state.compactCards) "compact" else "card" }
                                ) { index, video ->
                                    if (state.compactCards) {
                                        CompactVideoRow(
                                            video = video,
                                            onClick = { onVideoClick(video, filteredVideos) },
                                            modifier = Modifier.staggeredEntrance(index + 1)
                                        )
                                    } else {
                                        val dismissState = rememberSwipeToDismissBoxState(
                                            confirmValueChange = { value ->
                                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                                    LumaHaptics.actionPulse(haptic)
                                                    onAddToQueue(video)
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            message = "Added to queue",
                                                            actionLabel = "Undo"
                                                        ).let { res ->
                                                            if (res == SnackbarResult.ActionPerformed) {
                                                                snackbarHostState.showSnackbar("Kept feed intact")
                                                            }
                                                        }
                                                    }
                                                }
                                                false
                                            }
                                        )
                                        SwipeToDismissBox(
                                            state = dismissState,
                                            enableDismissFromStartToEnd = false,
                                            backgroundContent = {
                                                Box(
                                                    contentAlignment = Alignment.CenterEnd,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 24.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.QueueMusic,
                                                            contentDescription = "Queue",
                                                            tint = LumaPink
                                                        )
                                                        Text(
                                                            text = "Queue",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = LumaPink,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            },
                                            modifier = Modifier.staggeredEntrance(index + 1)
                                        ) {
                                            VideoCard(
                                                video = video,
                                                onClick = { onVideoClick(video, filteredVideos) },
                                                onChannelClick = {
                                                    if (video.channelUrl.isNotBlank()) onChannelClick(video.channelUrl)
                                                },
                                                onMoreClick = { onVideoMenuClick(video) }
                                            )
                                        }
                                    }
                                }

                                if (state.isLoadingMore) {
                                    item(key = "loading_more", contentType = "loader") {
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
                                    item(key = "spacer", contentType = "spacer") { Spacer(Modifier.height(8.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle top blur-style gradient scrim when content scrolls beneath the header
        if (isScrolled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xD9000000), Color.Transparent)
                        )
                    )
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding + 92.dp, start = 16.dp, end = 16.dp)
        )
    }
}

@Composable
private fun FeaturedHeroCard(
    video: VideoItem,
    onClick: () -> Unit,
    onWatchLaterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Soft ambient radial glow behind the hero showcase card
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(LumaPink.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(300f, 180f),
                        radius = 520f
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .tactilePress(interaction, pressedScale = 0.98f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(24.dp))
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Crisp bottom scrim for headline readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.10f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            )

            // Top-right one-tap Watch Later bookmark pill
            Surface(
                onClick = onWatchLaterClick,
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkBorder,
                        contentDescription = "Watch Later",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Later",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Bottom title, metadata & frosted tabular duration pill
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append(video.channelName)
                            val views = FormatUtils.formatViews(video.viewCount)
                            if (views.isNotBlank()) append(" • $views")
                        },
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                Surface(
                    color = if (video.isLive) LumaPink else Color.Black.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = FormatUtils.formatDuration(video.durationSeconds, isLive = video.isLive),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
