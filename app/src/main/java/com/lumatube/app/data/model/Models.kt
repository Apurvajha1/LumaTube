package com.lumatube.app.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

enum class ThemeMode(val label: String, val previewBg: Long, val previewAccent: Long, val isDark: Boolean) {
    OLED_DARK("OLED", 0xFF000000, 0xFFFF4D6D, true),
    MIDNIGHT("Midnight", 0xFF0A0F1E, 0xFF4DA3FF, true),
    EMERALD("Emerald", 0xFF07140E, 0xFF34D399, true),
    AMETHYST("Amethyst", 0xFF110B1C, 0xFFA78BFA, true),
    SAKURA("Sakura", 0xFF180D14, 0xFFF472B6, true),
    SUNSET("Sunset", 0xFF18100A, 0xFFFB923C, true),
    LIGHT("Light", 0xFFFAFAFC, 0xFFD93025, false),
    CUSTOM("Custom", 0xFF121216, 0xFF22D3EE, true),
    SYSTEM("System", 0xFF202124, 0xFFFF4D6D, true)
}

enum class StartupTab(val label: String) {
    FOR_YOU("For You"),
    TRENDING("Trending"),
    SUBSCRIPTIONS("Subscriptions")
}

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
    OUTRO("outro", "Outro", 0xFF4466FF),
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
    val isShort: Boolean
        get() = (!isLive && durationSeconds in 1L..60L) || title.contains("#shorts", ignoreCase = true)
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
    val averageBitrate: Int,
    val languageCode: String = "",
    val displayName: String = "Original",
    val isOriginal: Boolean = true,
    val trackId: String = "",
    val trackTypeLabel: String = "Original audio"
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
    val dynamicColor: Boolean = false,
    val customAccentHex: Long = 0xFF22D3EE,
    val customBgHex: Long = 0xFF000000,
    val customIsDark: Boolean = true,
    val startupTab: StartupTab = StartupTab.FOR_YOU,
    val compactCards: Boolean = false,
    val ambientMode: Boolean = true,
    val hapticFeedback: Boolean = true,
    val fontScale: Float = 1.0f,
    val cornerRadiusDp: Int = 16,
    val statsForNerds: Boolean = false,
    val wifiQuality: QualityPreset = QualityPreset.P720,
    val mobileQuality: QualityPreset = QualityPreset.P480,
    val defaultPlaybackSpeed: Float = 1.0f,
    val pitchCorrection: Boolean = true,
    val doubleTapSeekSeconds: Int = 10,
    val swipeBrightnessVolume: Boolean = true,
    val longPress2xSpeed: Boolean = true,
    val backgroundPlayback: Boolean = true,
    val pipEnabled: Boolean = true,
    val autoEnterPip: Boolean = false,
    val autoPlayNext: Boolean = true,
    val sponsorBlockEnabled: Boolean = true,
    val sponsorBlockAutoSkip: Boolean = true,
    val deArrowEnabled: Boolean = false,
    val focusModeEnabled: Boolean = false,
    val mutedKeywords: Set<String> = emptySet(),
    val mutedChannels: Set<String> = emptySet(),
    val subtitlePreset: String = "CLASSIC_WHITE",
    val loudnessBoostEnabled: Boolean = false,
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
