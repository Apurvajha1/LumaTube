package com.lumatube.app.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

enum class ThemeMode { SYSTEM, LIGHT, OLED_DARK }

enum class SearchFilter(val apiFilter: String, val label: String) {
    VIDEOS("videos", "Videos"),
    CHANNELS("channels", "Channels"),
    PLAYLISTS("playlists", "Playlists")
}

enum class QualityPreset(val heightPx: Int, val label: String) {
    AUTO(0, "Auto"),
    P144(144, "144p"),
    P240(240, "240p"),
    P360(360, "360p"),
    P480(480, "480p"),
    P720(720, "720p"),
    P1080(1080, "1080p");

    companion object {
        fun fromHeight(height: Int): QualityPreset =
            entries.firstOrNull { it.heightPx == height } ?: AUTO
    }
}

enum class SponsorCategory(val key: String, val label: String, val colorHex: Long) {
    SPONSOR("sponsor", "Sponsor", 0xFF00D400),
    INTRO("intro", "Intro", 0xFF00FFFF),
    OUTRO("outro", "Outro", 0xFF0202ED),
    SELF_PROMO("selfpromo", "Self-Promo", 0xFFFFFF00),
    INTERACTION("interaction", "Interaction Reminder", 0xFFCC00FF),
    PREVIEW("preview", "Preview / Recap", 0xFF008FD6),
    MUSIC_OFFTOPIC("music_offtopic", "Non-Music", 0xFFFF9900)
}

@Immutable
data class VideoItem(
    val id: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val channelAvatarUrl: String?,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDateText: String,
    val uploadTimestamp: Long = 0L,
    val isLive: Boolean = false
) {
    val videoUrl: String get() = "https://www.youtube.com/watch?v=$id"
}

@Immutable
data class ChannelSearchItem(
    val id: String,
    val name: String,
    val url: String,
    val avatarUrl: String,
    val subscriberCount: Long,
    val description: String
)

@Immutable
data class PlaylistSearchItem(
    val id: String,
    val name: String,
    val url: String,
    val thumbnailUrl: String,
    val uploaderName: String,
    val videoCount: Long
)

@Immutable
data class SearchResults(
    val videos: List<VideoItem> = emptyList(),
    val channels: List<ChannelSearchItem> = emptyList(),
    val playlists: List<PlaylistSearchItem> = emptyList(),
    val nextPageToken: String? = null
)

@Immutable
data class PagedVideos(
    val items: List<VideoItem>,
    val nextPageToken: String?
)

@Immutable
data class VideoQualityStream(
    val label: String,
    val height: Int,
    val fps: Int,
    val url: String,
    val mimeType: String,
    val isVideoOnly: Boolean,
    val bitrate: Int
)

@Immutable
data class AudioStreamOption(
    val url: String,
    val mimeType: String,
    val averageBitrate: Int
)

@Immutable
data class SubtitleOption(
    val languageCode: String,
    val displayName: String,
    val url: String,
    val mimeType: String
)

@Immutable
data class VideoDetails(
    val video: VideoItem,
    val description: String,
    val likeCount: Long,
    val subscriberCount: Long,
    val hlsUrl: String?,
    val progressiveStreams: List<VideoQualityStream>,
    val adaptiveVideoStreams: List<VideoQualityStream>,
    val audioStreams: List<AudioStreamOption>,
    val subtitles: List<SubtitleOption>,
    val relatedVideos: List<VideoItem>,
    val isLive: Boolean
)

@Immutable
data class ChannelDetails(
    val id: String,
    val name: String,
    val url: String,
    val avatarUrl: String,
    val bannerUrl: String?,
    val subscriberCount: Long,
    val description: String,
    val videos: List<VideoItem>,
    val nextPageToken: String?
)

@Immutable
data class SponsorSegment(
    val uuid: String,
    val startMs: Long,
    val endMs: Long,
    val category: String,
    val actionType: String
)

@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.OLED_DARK,
    val dynamicColor: Boolean = true,
    val wifiQuality: QualityPreset = QualityPreset.P1080,
    val mobileQuality: QualityPreset = QualityPreset.P480,
    val backgroundPlayback: Boolean = true,
    val pipEnabled: Boolean = true,
    val autoPlayNext: Boolean = true,
    val sponsorBlockEnabled: Boolean = true,
    val sponsorBlockAutoSkip: Boolean = true,
    val enabledSponsorCategories: Set<String> = setOf(
        SponsorCategory.SPONSOR.key,
        SponsorCategory.INTRO.key,
        SponsorCategory.OUTRO.key,
        SponsorCategory.SELF_PROMO.key
    )
)

@Serializable
data class BackupData(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val subscriptions: List<BackupSubscription> = emptyList(),
    val watchHistory: List<BackupHistoryItem> = emptyList(),
    val watchLater: List<BackupVideoItem> = emptyList(),
    val playlists: List<BackupPlaylist> = emptyList()
)

@Serializable
data class BackupSubscription(
    val channelId: String,
    val channelName: String,
    val channelUrl: String,
    val avatarUrl: String,
    val subscribedAt: Long
)

@Serializable
data class BackupHistoryItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDateText: String,
    val lastPositionMs: Long,
    val watchedAt: Long
)

@Serializable
data class BackupVideoItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDateText: String,
    val addedAt: Long
)

@Serializable
data class BackupPlaylist(
    val name: String,
    val createdAt: Long,
    val videos: List<BackupVideoItem>
)
