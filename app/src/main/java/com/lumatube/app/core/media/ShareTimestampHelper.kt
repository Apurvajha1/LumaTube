package com.lumatube.app.core.media

/**
 * Formats shareable YouTube links with optional ?t=<seconds> timestamp.
 */
object ShareTimestampHelper {
    fun buildShareUrl(videoId: String, positionMs: Long, includeTimestamp: Boolean): String {
        val cleanId = videoId.trim()
        if (cleanId.isEmpty()) return "https://www.youtube.com"
        val sec = (positionMs / 1000L).coerceAtLeast(0L)
        return if (includeTimestamp && sec > 0L) {
            "https://youtu.be/$cleanId?t=$sec"
        } else {
            "https://youtu.be/$cleanId"
        }
    }
}
