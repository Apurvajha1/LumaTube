package com.lumatube.app.util

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {
    private val displayDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return "LIVE"
        val hrs = seconds / 3600
        val mins = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    fun formatDurationMs(ms: Long): String = formatDuration((ms.coerceAtLeast(0L)) / 1000L)

    fun formatViews(views: Long): String {
        return when {
            views < 0 -> ""
            views >= 1_000_000_000 -> String.format(Locale.US, "%.1fB views", views / 1_000_000_000.0)
            views >= 1_000_000 -> String.format(Locale.US, "%.1fM views", views / 1_000_000.0)
            views >= 1_000 -> String.format(Locale.US, "%.1fK views", views / 1_000.0)
            else -> "$views views"
        }
    }

    fun formatCount(count: Long): String {
        return when {
            count < 0 -> ""
            count >= 1_000_000_000 -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
            count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }

    fun formatUploadDate(raw: String): String {
        if (raw.isBlank()) return ""
        val trimmed = raw.trim()
        // If it already looks human-readable (e.g. "2 days ago", "Dec 7, 2026"), keep it.
        if (!trimmed.contains("T") || trimmed.length < 16) return trimmed
        return runCatching {
            val instant = OffsetDateTime.parse(trimmed).toInstant()
            val now = Instant.now()
            val days = Duration.between(instant, now).toDays()
            when {
                days < 0L -> instant.atZone(ZoneId.systemDefault()).format(displayDateFormatter)
                days == 0L -> {
                    val hours = Duration.between(instant, now).toHours()
                    if (hours <= 0L) "Just now" else "${hours}h ago"
                }
                days < 7L -> "${days}d ago"
                days < 30L -> "${days / 7}w ago"
                days < 365L -> "${days / 30}mo ago"
                else -> instant.atZone(ZoneId.systemDefault()).format(displayDateFormatter)
            }
        }.getOrElse {
            trimmed.substringBefore("T")
        }
    }

    fun extractVideoId(urlOrId: String): String? {
        val trimmed = urlOrId.trim()
        if (Regex("^[a-zA-Z0-9_-]{11}$").matches(trimmed)) return trimmed
        val patterns = listOf(
            Regex("[?&]v=([a-zA-Z0-9_-]{11})"),
            Regex("youtu\\.be/([a-zA-Z0-9_-]{11})"),
            Regex("youtube\\.com/shorts/([a-zA-Z0-9_-]{11})"),
            Regex("youtube\\.com/embed/([a-zA-Z0-9_-]{11})"),
            Regex("youtube\\.com/live/([a-zA-Z0-9_-]{11})")
        )
        for (regex in patterns) {
            val match = regex.find(trimmed)
            if (match != null) return match.groupValues[1]
        }
        return null
    }
}
