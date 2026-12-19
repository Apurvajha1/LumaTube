package com.lumatube.app.data.remote

import com.lumatube.app.data.model.AudioStreamOption
import com.lumatube.app.data.model.ChannelDetails
import com.lumatube.app.data.model.ChannelSearchItem
import com.lumatube.app.data.model.PagedVideos
import com.lumatube.app.data.model.PlaylistSearchItem
import com.lumatube.app.data.model.SearchFilter
import com.lumatube.app.data.model.SearchResults
import com.lumatube.app.data.model.SubtitleOption
import com.lumatube.app.data.model.VideoDetails
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.data.model.VideoQualityStream
import com.lumatube.app.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap

interface YouTubeRepository {
    suspend fun getTrending(pageToken: String? = null): Result<PagedVideos>
    suspend fun getCategoryFeed(query: String, pageToken: String? = null): Result<PagedVideos>
    suspend fun getSubscriptionsFeed(channelUrls: List<String>): Result<List<VideoItem>>
    suspend fun getSearchSuggestions(query: String): List<String>
    suspend fun search(
        query: String,
        filter: SearchFilter,
        pageToken: String? = null
    ): Result<SearchResults>
    suspend fun getVideoDetails(videoUrl: String): Result<VideoDetails>
    suspend fun getChannelDetails(channelUrl: String, pageToken: String? = null): Result<ChannelDetails>
    suspend fun getPlaylistVideos(playlistUrl: String): Result<List<VideoItem>>
}

class NewPipeYouTubeRepository : YouTubeRepository {

    private val service = ServiceList.YouTube
    private val pageCache = ConcurrentHashMap<String, Page>()
    private var trendingKioskUrl: String? = null

    private fun cachePage(key: String, page: Page?): String? {
        if (page == null) return null
        val token = "${key}_${page.url}_${page.id ?: ""}".hashCode().toString()
        pageCache[token] = page
        return token
    }

    private fun resolveTrendingUrl(): String? {
        trendingKioskUrl?.let { return it }
        return runCatching {
            val kioskList = service.kioskList
            val url = kioskList.defaultKioskExtractor.url
            trendingKioskUrl = url
            url
        }.getOrNull()
    }

    override suspend fun getTrending(pageToken: String?): Result<PagedVideos> =
        withContext(Dispatchers.IO) {
            val kioskResult = runCatching {
                val kioskUrl = resolveTrendingUrl() ?: throw IllegalStateException("Trending unavailable")
                if (pageToken == null) {
                    val info = KioskInfo.getInfo(service, kioskUrl)
                    val items = info.relatedItems.filterIsInstance<StreamInfoItem>().map { it.toVideoItem() }
                    if (items.isEmpty()) throw IllegalStateException("Empty trending feed")
                    val nextToken = if (info.hasNextPage()) cachePage("trending", info.nextPage) else null
                    PagedVideos(items = items, nextPageToken = nextToken)
                } else {
                    val page = pageCache[pageToken] ?: return@runCatching PagedVideos(emptyList(), null)
                    val more = KioskInfo.getMoreItems(service, kioskUrl, page)
                    val items = more.items.filterIsInstance<StreamInfoItem>().map { it.toVideoItem() }
                    val nextToken = if (more.hasNextPage()) cachePage("trending", more.nextPage) else null
                    PagedVideos(items = items, nextPageToken = nextToken)
                }
            }

            if (kioskResult.isSuccess && kioskResult.getOrNull()?.items?.isNotEmpty() == true) {
                kioskResult
            } else {
                getCategoryFeed("popular videos today", pageToken)
            }
        }

    override suspend fun getCategoryFeed(query: String, pageToken: String?): Result<PagedVideos> =
        withContext(Dispatchers.IO) {
            search(query, SearchFilter.VIDEOS, pageToken).map { res ->
                PagedVideos(items = res.videos, nextPageToken = res.nextPageToken)
            }
        }

    override suspend fun getSubscriptionsFeed(channelUrls: List<String>): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (channelUrls.isEmpty()) return@runCatching emptyList()
                coroutineScope {
                    channelUrls.take(25).map { url ->
                        async {
                            runCatching {
                                val info = ChannelInfo.getInfo(service, url)
                                val videosTab = info.tabs.firstOrNull {
                                    it.contentFilters.contains(ChannelTabs.VIDEOS)
                                } ?: info.tabs.firstOrNull()
                                if (videosTab != null) {
                                    val tabInfo = ChannelTabInfo.getInfo(service, videosTab)
                                    tabInfo.relatedItems
                                        .filterIsInstance<StreamInfoItem>()
                                        .take(8)
                                        .map { it.toVideoItem(fallbackAvatar = info.avatars.lastOrNull()?.url) }
                                } else {
                                    emptyList()
                                }
                            }.getOrDefault(emptyList())
                        }
                    }.awaitAll()
                        .flatten()
                        .distinctBy { it.id }
                        .sortedByDescending { it.uploadTimestamp }
                }
            }
        }

    override suspend fun getSearchSuggestions(query: String): List<String> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            runCatching {
                service.suggestionExtractor.suggestionList(query)
            }.getOrDefault(emptyList())
        }

    override suspend fun search(
        query: String,
        filter: SearchFilter,
        pageToken: String?
    ): Result<SearchResults> = withContext(Dispatchers.IO) {
        runCatching {
            val handler = service.searchQHFactory.fromQuery(query, listOf(filter.apiFilter), "")
            val items: List<InfoItem>
            val nextPage: Page?

            if (pageToken == null) {
                val info = SearchInfo.getInfo(service, handler)
                items = info.relatedItems
                nextPage = if (info.hasNextPage()) info.nextPage else null
            } else {
                val page = pageCache[pageToken] ?: return@runCatching SearchResults()
                val more = SearchInfo.getMoreItems(service, handler, page)
                items = more.items
                nextPage = if (more.hasNextPage()) more.nextPage else null
            }

            val nextToken = cachePage("search_${filter.apiFilter}_$query", nextPage)
            SearchResults(
                videos = items.filterIsInstance<StreamInfoItem>().map { it.toVideoItem() },
                channels = items.filterIsInstance<ChannelInfoItem>().map { it.toChannelSearchItem() },
                playlists = items.filterIsInstance<PlaylistInfoItem>().map { it.toPlaylistSearchItem() },
                nextPageToken = nextToken
            )
        }
    }

    override suspend fun getVideoDetails(videoUrl: String): Result<VideoDetails> =
        withContext(Dispatchers.IO) {
            runCatching {
                val info = StreamInfo.getInfo(service, videoUrl)
                val videoId = FormatUtils.extractVideoId(info.url) ?: info.id
                val videoItem = VideoItem(
                    id = videoId,
                    title = info.name.orEmpty(),
                    channelName = info.uploaderName.orEmpty(),
                    channelUrl = info.uploaderUrl.orEmpty(),
                    channelAvatarUrl = info.uploaderAvatars.lastOrNull()?.url,
                    thumbnailUrl = info.thumbnails.lastOrNull()?.url.orEmpty(),
                    durationSeconds = info.duration.coerceAtLeast(0L),
                    viewCount = info.viewCount,
                    uploadDateText = info.textualUploadDate.orEmpty(),
                    uploadTimestamp = info.uploadDate?.offsetDateTime()?.toInstant()?.toEpochMilli() ?: 0L,
                    isLive = info.duration <= 0L
                )

                val progressive = info.videoStreams
                    .filter { it.isUrl && !it.content.isNullOrBlank() }
                    .map { s ->
                        VideoQualityStream(
                            label = s.resolution.ifBlank { "${s.height}p" },
                            height = s.height,
                            fps = s.fps,
                            url = s.content,
                            mimeType = s.format?.mimeType ?: "video/mp4",
                            isVideoOnly = false,
                            bitrate = s.bitrate
                        )
                    }
                    .sortedByDescending { it.height }

                val adaptive = info.videoOnlyStreams
                    .filter { it.isUrl && !it.content.isNullOrBlank() }
                    .map { s ->
                        val fpsSuffix = if (s.fps > 30) "${s.fps}" else ""
                        VideoQualityStream(
                            label = s.resolution.ifBlank { "${s.height}p" } + fpsSuffix,
                            height = s.height,
                            fps = s.fps,
                            url = s.content,
                            mimeType = s.format?.mimeType ?: "video/mp4",
                            isVideoOnly = true,
                            bitrate = s.bitrate
                        )
                    }
                    .groupBy { "${it.height}_${it.fps}" }
                    .mapNotNull { (_, group) -> group.maxByOrNull { it.bitrate } }
                    .sortedByDescending { it.height }

                val validAudioStreams = info.audioStreams
                    .filter { it.isUrl && !it.content.isNullOrBlank() }
                val hasExplicitOriginal = validAudioStreams.any { a ->
                    a.audioTrackType == AudioTrackType.ORIGINAL ||
                        a.audioTrackName?.contains("original", ignoreCase = true) == true
                }
                val audio = validAudioStreams
                    .map { a ->
                        val locale = a.audioLocale
                        val rawTrackId = a.audioTrackId.orEmpty().trim()
                        val rawTrackName = a.audioTrackName.orEmpty().trim()
                        val langCode = locale?.toLanguageTag().orEmpty()
                            .ifBlank { locale?.language.orEmpty() }
                            .ifBlank {
                                if (rawTrackId.contains('.')) rawTrackId.substringBefore('.') else ""
                            }
                        val isDubbed = a.audioTrackType == AudioTrackType.DUBBED ||
                            a.audioTrackType == AudioTrackType.DUBBED_AUTO ||
                            rawTrackName.contains("dubbed", ignoreCase = true) ||
                            rawTrackName.contains("auto-dub", ignoreCase = true)
                        val isDescriptive = a.audioTrackType == AudioTrackType.DESCRIPTIVE
                        val isOrig = a.audioTrackType == AudioTrackType.ORIGINAL ||
                            rawTrackName.contains("original", ignoreCase = true) ||
                            (!hasExplicitOriginal && a.audioTrackType == null && !isDubbed && !isDescriptive)
                        val typeLabel = when {
                            isOrig -> "Original audio"
                            a.audioTrackType == AudioTrackType.DUBBED_AUTO || rawTrackName.contains("auto", ignoreCase = true) -> "Auto-dubbed"
                            isDubbed -> "Dubbed"
                            isDescriptive -> "Descriptive"
                            else -> "Alternate audio"
                        }
                        val baseLabel = rawTrackName.takeIf { it.isNotBlank() }
                            ?: locale?.displayName?.takeIf { it.isNotBlank() }
                            ?: if (langCode.isNotBlank()) langCode else if (isOrig) "Original" else "Audio"
                        val label = if (isOrig && !baseLabel.contains("original", ignoreCase = true) && langCode.isNotBlank()) {
                            "$baseLabel (Original)"
                        } else {
                            baseLabel
                        }
                        AudioStreamOption(
                            url = a.content,
                            mimeType = a.format?.mimeType ?: "audio/mp4",
                            averageBitrate = a.averageBitrate,
                            languageCode = langCode,
                            displayName = label,
                            isOriginal = isOrig,
                            trackId = rawTrackId,
                            trackTypeLabel = typeLabel
                        )
                    }
                    .groupBy { opt ->
                        when {
                            opt.trackId.isNotBlank() -> "id:${opt.trackId.lowercase()}"
                            else -> "lbl:${opt.languageCode.lowercase()}_${opt.isOriginal}_${opt.displayName.lowercase()}"
                        }
                    }
                    .mapNotNull { (_, group) -> group.maxByOrNull { it.averageBitrate } }
                    .sortedWith(
                        compareByDescending<AudioStreamOption> { it.isOriginal }
                            .thenBy { it.trackTypeLabel == "Auto-dubbed" }
                            .thenBy { it.trackTypeLabel == "Dubbed" }
                            .thenBy { it.trackTypeLabel == "Descriptive" }
                            .thenByDescending { it.averageBitrate }
                    )

                val subtitles = info.subtitles
                    .filter { it.isUrl && !it.content.isNullOrBlank() }
                    .map { sub ->
                        SubtitleOption(
                            languageCode = sub.languageTag.orEmpty(),
                            displayName = sub.displayLanguageName.orEmpty().ifBlank { sub.languageTag.orEmpty() },
                            url = sub.content,
                            mimeType = sub.format?.mimeType ?: "text/vtt"
                        )
                    }

                val related = info.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .map { it.toVideoItem() }

                VideoDetails(
                    video = videoItem,
                    description = info.description?.content.orEmpty(),
                    likeCount = info.likeCount,
                    subscriberCount = info.uploaderSubscriberCount,
                    hlsUrl = info.hlsUrl?.takeIf { it.isNotBlank() },
                    progressiveStreams = progressive,
                    adaptiveVideoStreams = adaptive,
                    audioStreams = audio,
                    subtitles = subtitles,
                    relatedVideos = related,
                    isLive = info.duration <= 0L
                )
            }
        }

    override suspend fun getChannelDetails(
        channelUrl: String,
        pageToken: String?
    ): Result<ChannelDetails> = withContext(Dispatchers.IO) {
        runCatching {
            val info = ChannelInfo.getInfo(service, channelUrl)
            val videosTab = info.tabs.firstOrNull {
                it.contentFilters.contains(ChannelTabs.VIDEOS)
            } ?: info.tabs.firstOrNull()

            val avatarUrl = info.avatars.lastOrNull()?.url.orEmpty()
            val videos: List<VideoItem>
            val nextToken: String?

            if (videosTab == null) {
                videos = emptyList()
                nextToken = null
            } else if (pageToken == null) {
                val tabInfo = ChannelTabInfo.getInfo(service, videosTab)
                videos = tabInfo.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .map { it.toVideoItem(fallbackAvatar = avatarUrl) }
                nextToken = if (tabInfo.hasNextPage()) cachePage("channel_$channelUrl", tabInfo.nextPage) else null
            } else {
                val page = pageCache[pageToken]
                if (page == null) {
                    videos = emptyList()
                    nextToken = null
                } else {
                    val more = ChannelTabInfo.getMoreItems(service, videosTab, page)
                    videos = more.items
                        .filterIsInstance<StreamInfoItem>()
                        .map { it.toVideoItem(fallbackAvatar = avatarUrl) }
                    nextToken = if (more.hasNextPage()) cachePage("channel_$channelUrl", more.nextPage) else null
                }
            }

            ChannelDetails(
                id = info.id.ifBlank { channelUrl },
                name = info.name.orEmpty(),
                url = info.url.orEmpty(),
                avatarUrl = avatarUrl,
                bannerUrl = info.banners.lastOrNull()?.url,
                subscriberCount = info.subscriberCount,
                description = info.description.orEmpty(),
                videos = videos,
                nextPageToken = nextToken
            )
        }
    }

    override suspend fun getPlaylistVideos(playlistUrl: String): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val info = PlaylistInfo.getInfo(service, playlistUrl)
                info.relatedItems.filterIsInstance<StreamInfoItem>().map { it.toVideoItem() }
            }
        }

    private fun StreamInfoItem.toVideoItem(fallbackAvatar: String? = null): VideoItem {
        val extractedId = FormatUtils.extractVideoId(url) ?: url.hashCode().toString()
        val thumb = thumbnails.lastOrNull()?.url.orEmpty()
        val avatar = uploaderAvatars.lastOrNull()?.url ?: fallbackAvatar
        val timestamp = uploadDate?.offsetDateTime()?.toInstant()?.toEpochMilli() ?: 0L
        return VideoItem(
            id = extractedId,
            title = name.orEmpty(),
            channelName = uploaderName.orEmpty(),
            channelUrl = uploaderUrl.orEmpty(),
            channelAvatarUrl = avatar,
            thumbnailUrl = thumb,
            durationSeconds = duration.coerceAtLeast(0L),
            viewCount = viewCount,
            uploadDateText = textualUploadDate.orEmpty(),
            uploadTimestamp = timestamp,
            isLive = duration <= 0L
        )
    }

    private fun ChannelInfoItem.toChannelSearchItem(): ChannelSearchItem {
        return ChannelSearchItem(
            id = url.substringAfterLast("/").ifBlank { url },
            name = name.orEmpty(),
            url = url.orEmpty(),
            avatarUrl = thumbnails.lastOrNull()?.url.orEmpty(),
            subscriberCount = subscriberCount,
            description = description.orEmpty()
        )
    }

    private fun PlaylistInfoItem.toPlaylistSearchItem(): PlaylistSearchItem {
        return PlaylistSearchItem(
            id = url.substringAfter("list=").ifBlank { url },
            name = name.orEmpty(),
            url = url.orEmpty(),
            thumbnailUrl = thumbnails.lastOrNull()?.url.orEmpty(),
            uploaderName = uploaderName.orEmpty(),
            videoCount = streamCount
        )
    }
}
