package com.lumatube.app.ui.shorts

import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.lumatube.app.data.local.AccountStore
import com.lumatube.app.data.model.SearchFilter
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.data.remote.OkHttpDownloader
import com.lumatube.app.data.remote.YouTubeAccountFeedApi
import com.lumatube.app.data.remote.YouTubeRepository
import com.lumatube.app.util.FormatUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

@OptIn(UnstableApi::class)
@Composable
fun ShortsScreen(
    youTubeRepository: YouTubeRepository,
    accountFeedApi: YouTubeAccountFeedApi,
    accountStore: AccountStore,
    okHttpClient: OkHttpClient,
    onPlayShort: (VideoItem, List<VideoItem>) -> Unit,
    onAddToPlaylistClick: (VideoItem) -> Unit,
    bottomPadding: Dp
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var shorts by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableStateOf(0) }

    var likedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var dislikedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isMuted by remember { mutableStateOf(false) }
    var isPausedByUser by remember { mutableStateOf(false) }
    var isVideoReady by remember { mutableStateOf(false) }
    var isStreamLoading by remember { mutableStateOf(false) }
    var progressFraction by remember { mutableFloatStateOf(0f) }

    val heartScale = remember { Animatable(0f) }
    val heartAlpha = remember { Animatable(0f) }

    val dataSourceFactory = remember(okHttpClient) {
        OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(OkHttpDownloader.DEFAULT_USER_AGENT)
            .setDefaultRequestProperties(
                mapOf(
                    "Accept" to "*/*",
                    "Origin" to "https://www.youtube.com",
                    "Referer" to "https://www.youtube.com/"
                )
            )
    }

    // Single shared recycled ExoPlayer so only the visible Short decodes and plays
    val shortPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = true
        }
    }

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                isVideoReady = true
                isStreamLoading = false
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    isStreamLoading = false
                }
            }
        }
        shortPlayer.addListener(listener)
        onDispose {
            shortPlayer.removeListener(listener)
            shortPlayer.release()
        }
    }

    LaunchedEffect(isMuted) {
        shortPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(reloadNonce) {
        isLoading = true
        errorMessage = null
        val fromAccount = if (accountStore.cachedCookie.isNotBlank()) {
            accountFeedApi.fetchShortsFeed().getOrNull().orEmpty()
        } else emptyList()
        val resolved = if (fromAccount.isNotEmpty()) {
            fromAccount
        } else {
            youTubeRepository.search("#shorts", SearchFilter.VIDEOS, null)
                .getOrNull()
                ?.videos
                .orEmpty()
        }
        shorts = resolved.distinctBy { it.id }
        if (shorts.isEmpty()) errorMessage = "Could not load Shorts right now."
        isLoading = false
    }

    // Update thin progress bar
    LaunchedEffect(shortPlayer) {
        while (true) {
            val dur = shortPlayer.duration
            val pos = shortPlayer.currentPosition
            progressFraction = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
            delay(180L)
        }
    }

    val discTransition = rememberInfiniteTransition(label = "disc")
    val discRotation by discTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discAngle"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when {
            isLoading -> {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            shorts.isEmpty() -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = errorMessage ?: "No Shorts available.",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Button(onClick = { reloadNonce++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("Retry")
                    }
                }
            }
            else -> {
                val pagerState = rememberPagerState(pageCount = { shorts.size })

                // Load and play ONLY the currently visible Short
                LaunchedEffect(pagerState.currentPage, shorts) {
                    val activeShort = shorts.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
                    isVideoReady = false
                    isStreamLoading = true
                    isPausedByUser = false
                    shortPlayer.stop()
                    shortPlayer.clearMediaItems()

                    val details = youTubeRepository.getVideoDetails(activeShort.videoUrl).getOrNull()
                    if (details == null) {
                        isStreamLoading = false
                        return@LaunchedEffect
                    }

                    val progressive = details.progressiveStreams.firstOrNull()
                    val adaptiveVideo = details.adaptiveVideoStreams.firstOrNull { it.height <= 1080 }
                        ?: details.adaptiveVideoStreams.firstOrNull()
                    val audio = details.audioStreams.firstOrNull()

                    val mediaSource = when {
                        progressive != null -> ProgressiveMediaSource.Factory(dataSourceFactory)
                            .createMediaSource(MediaItem.fromUri(Uri.parse(progressive.url)))
                        adaptiveVideo != null && audio != null -> MergingMediaSource(
                            ProgressiveMediaSource.Factory(dataSourceFactory)
                                .createMediaSource(MediaItem.fromUri(Uri.parse(adaptiveVideo.url))),
                            ProgressiveMediaSource.Factory(dataSourceFactory)
                                .createMediaSource(MediaItem.fromUri(Uri.parse(audio.url)))
                        )
                        !details.hlsUrl.isNullOrBlank() -> HlsMediaSource.Factory(dataSourceFactory)
                            .createMediaSource(MediaItem.fromUri(Uri.parse(details.hlsUrl)))
                        else -> null
                    }

                    if (mediaSource != null) {
                        shortPlayer.setMediaSource(mediaSource)
                        shortPlayer.prepare()
                        shortPlayer.playWhenReady = true
                    } else {
                        isStreamLoading = false
                    }
                }

                VerticalPager(
                    state = pagerState,
                    key = { index -> shorts[index].id },
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val short = shorts[page]
                    val isCurrent = page == pagerState.currentPage
                    val isLiked = likedIds.contains(short.id)
                    val isDisliked = dislikedIds.contains(short.id)
                    var expandCaption by remember(short.id) { mutableStateOf(false) }

                    val likeScale by animateFloatAsState(
                        targetValue = if (isLiked) 1.18f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "shortLikeScale"
                    )

                    fun toggleLike(forceOn: Boolean = false) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val alreadyLiked = likedIds.contains(short.id)
                        if (forceOn || !alreadyLiked) {
                            likedIds = likedIds + short.id
                            dislikedIds = dislikedIds - short.id
                            if (accountStore.cachedCookie.isNotBlank()) {
                                scope.launch { accountFeedApi.likeVideo(short.id) }
                            }
                        } else {
                            likedIds = likedIds - short.id
                            if (accountStore.cachedCookie.isNotBlank()) {
                                scope.launch { accountFeedApi.removeLike(short.id) }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(short.id, isCurrent) {
                                detectTapGestures(
                                    onTap = {
                                        if (isCurrent) {
                                            isPausedByUser = !isPausedByUser
                                            shortPlayer.playWhenReady = !isPausedByUser
                                        }
                                    },
                                    onDoubleTap = {
                                        toggleLike(forceOn = true)
                                        scope.launch {
                                            heartScale.snapTo(0.4f)
                                            heartAlpha.snapTo(1f)
                                            heartScale.animateTo(
                                                1.35f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessLow
                                                )
                                            )
                                            delay(260L)
                                            heartAlpha.animateTo(0f, tween(280))
                                        }
                                    }
                                )
                            }
                    ) {
                        // Thumbnail backdrop visible immediately and while buffering
                        AsyncImage(
                            model = short.thumbnailUrl,
                            contentDescription = short.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Live ExoPlayer surface ONLY on the active page
                        if (isCurrent) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        useController = false
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        player = shortPlayer
                                        keepScreenOn = true
                                    }
                                },
                                update = { view ->
                                    if (view.player !== shortPlayer) view.player = shortPlayer
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (isVideoReady) 1f else 0f)
                            )
                        }

                        // Subtle top & bottom dark scrim gradients
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.42f),
                                            Color.Transparent,
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        )

                        // Buffering spinner
                        if (isCurrent && isStreamLoading && !isVideoReady) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(38.dp)
                            )
                        }

                        // Tap-to-pause indicator
                        AnimatedVisibility(
                            visible = isCurrent && isPausedByUser,
                            enter = fadeIn(tween(120)),
                            exit = fadeOut(tween(180)),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.52f),
                                shape = CircleShape,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Pause,
                                        contentDescription = "Paused",
                                        tint = Color.White,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                        }

                        // Double-tap heart burst
                        if (isCurrent && heartAlpha.value > 0.01f) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFFF2E63),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(96.dp)
                                    .scale(heartScale.value)
                                    .alpha(heartAlpha.value)
                            )
                        }

                        // Right-side vertical action rail
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 12.dp, bottom = bottomPadding + 28.dp)
                        ) {
                            ShortActionButton(
                                icon = if (isLiked) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                                label = if (isLiked) "Liked" else "Like",
                                tint = if (isLiked) Color(0xFFFF2E63) else Color.White,
                                iconModifier = Modifier.scale(likeScale),
                                onClick = { toggleLike() }
                            )
                            ShortActionButton(
                                icon = if (isDisliked) Icons.Rounded.ThumbDown else Icons.Rounded.ThumbDownOffAlt,
                                label = "Dislike",
                                tint = if (isDisliked) Color(0xFF90CAF9) else Color.White,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isDisliked) {
                                        dislikedIds = dislikedIds - short.id
                                    } else {
                                        dislikedIds = dislikedIds + short.id
                                        likedIds = likedIds - short.id
                                        if (accountStore.cachedCookie.isNotBlank()) {
                                            scope.launch { accountFeedApi.dislikeVideo(short.id) }
                                        }
                                    }
                                }
                            )
                            ShortActionButton(
                                icon = Icons.Rounded.PlaylistAdd,
                                label = "Save",
                                onClick = { onAddToPlaylistClick(short) }
                            )
                            ShortActionButton(
                                icon = Icons.Rounded.Share,
                                label = "Share",
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, short.videoUrl)
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(share, "Share Short")) }
                                }
                            )
                            ShortActionButton(
                                icon = Icons.Rounded.OpenInFull,
                                label = "Player",
                                bgColor = MaterialTheme.colorScheme.primary,
                                onClick = {
                                    shortPlayer.pause()
                                    onPlayShort(short, shorts)
                                }
                            )

                            // Rotating audio disc
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(40.dp)
                                    .rotate(if (isCurrent && !isPausedByUser) discRotation else 0f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Bottom metadata overlay
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(0.78f)
                                .padding(start = 16.dp, bottom = bottomPadding + 24.dp)
                                .clickable { expandCaption = !expandCaption }
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = short.channelName.ifBlank { "Shorts" },
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = short.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = if (expandCaption) 6 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val views = FormatUtils.formatViews(short.viewCount)
                            if (views.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = views,
                                    color = Color.White.copy(alpha = 0.80f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        // Razor-thin bottom progress bar
                        if (isCurrent) {
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = Color(0xFFFF2E63),
                                trackColor = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = bottomPadding)
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                            )
                        }
                    }
                }

                // Floating top Shorts header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Shorts",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.42f))
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortActionButton(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    bgColor: Color = Color.Black.copy(alpha = 0.44f),
    iconModifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(bgColor)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = iconModifier.size(24.dp)
            )
        }
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium
        )
    }
}
