package com.lumatube.app.data.remote

import com.lumatube.app.data.local.AccountStore
import com.lumatube.app.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest

class YouTubeAuthExpiredException(message: String) : IllegalStateException(message)

/**
 * Fetches real authenticated YouTube feeds using the user's locally stored Google/YouTube
 * cookies. Uses InnerTube browse endpoints with SAPISIDHASH, plus an HTML ytInitialData
 * fallback from youtube.com so personalized Home recommendations always work reliably.
 */
class YouTubeAccountFeedApi(
    private val okHttpClient: OkHttpClient,
    private val accountStore: AccountStore,
    private val json: Json
) {
    suspend fun fetchPersonalizedHomeFeed(): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val innerTube = runCatching { fetchBrowseFeedRaw("FEwhat_to_watch", maxItems = 48) }
                    .getOrNull()
                    .orEmpty()
                if (innerTube.size >= 4) return@runCatching innerTube

                val htmlFallback = fetchHtmlInitialDataFeed("https://www.youtube.com/", maxItems = 48)
                if (htmlFallback.isNotEmpty()) return@runCatching htmlFallback

                val mobileFallback = fetchHtmlInitialDataFeed("https://m.youtube.com/", maxItems = 48)
                if (mobileFallback.isNotEmpty()) return@runCatching mobileFallback

                if (innerTube.isNotEmpty()) innerTube else emptyList()
            }
        }

    suspend fun fetchSubscriptionsFeed(): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val primary = runCatching { fetchBrowseFeedRaw("FEsubscriptions", maxItems = 48) }
                    .getOrNull()
                    .orEmpty()
                if (primary.isNotEmpty()) return@runCatching primary
                fetchHtmlInitialDataFeed("https://www.youtube.com/feed/subscriptions", maxItems = 48)
            }
        }

    suspend fun fetchWatchHistory(): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val primary = runCatching { fetchBrowseFeedRaw("FEhistory", maxItems = 60) }
                    .getOrNull()
                    .orEmpty()
                if (primary.isNotEmpty()) return@runCatching primary
                fetchHtmlInitialDataFeed("https://www.youtube.com/feed/history", maxItems = 60)
            }
        }

    suspend fun fetchWatchLater(): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val primary = runCatching { fetchBrowseFeedRaw("VLWL", maxItems = 50) }
                    .getOrNull()
                    .orEmpty()
                if (primary.isNotEmpty()) return@runCatching primary
                fetchHtmlInitialDataFeed("https://www.youtube.com/playlist?list=WL", maxItems = 50)
            }
        }

    suspend fun fetchLikedVideos(): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val primary = runCatching { fetchBrowseFeedRaw("VLLL", maxItems = 50) }
                    .getOrNull()
                    .orEmpty()
                if (primary.isNotEmpty()) return@runCatching primary
                fetchHtmlInitialDataFeed("https://www.youtube.com/playlist?list=LL", maxItems = 50)
            }
        }

    suspend fun fetchShortsFeed(): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val html = fetchHtmlInitialDataFeed("https://www.youtube.com/shorts", maxItems = 30, shortsOnly = true)
                if (html.isNotEmpty()) return@runCatching html
                fetchBrowseFeedRaw("FEshorts", maxItems = 30, shortsOnly = true)
            }
        }

    private fun fetchBrowseFeedRaw(
        browseId: String,
        maxItems: Int = 48,
        shortsOnly: Boolean = false
    ): List<VideoItem> {
        val cookie = accountStore.cachedCookie.trim()
        if (cookie.isEmpty()) return emptyList()

        val sapisid = extractCookieValue(cookie, "SAPISID")
            ?: extractCookieValue(cookie, "__Secure-3PAPISID")
            ?: extractCookieValue(cookie, "__Secure-1PAPISID")
            ?: throw YouTubeAuthExpiredException("Session cookies are missing SAPISID. Please sign in again.")

        val authHeader = buildSapisidHash(sapisid)
        val payload = """
            {
              "context": {
                "client": {
                  "clientName": "WEB",
                  "clientVersion": "2.20250301.01.00",
                  "hl": "en",
                  "gl": "IN"
                }
              },
              "browseId": "$browseId"
            }
        """.trimIndent()

        val request = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/browse?prettyPrint=false")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("User-Agent", OkHttpDownloader.DEFAULT_USER_AGENT)
            .header("Cookie", cookie)
            .header("Authorization", authHeader)
            .header("Origin", "https://www.youtube.com")
            .header("Referer", "https://www.youtube.com/")
            .header("X-Origin", "https://www.youtube.com")
            .header("X-Goog-AuthUser", "0")
            .header("X-YouTube-Client-Name", "1")
            .header("X-YouTube-Client-Version", "2.20250301.01.00")
            .header("Sec-Fetch-Site", "same-origin")
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (response.code == 401 || response.code == 403) {
                throw YouTubeAuthExpiredException("YouTube session expired (HTTP ${response.code}). Please sign in again.")
            }
            if (!response.isSuccessful) {
                throw IllegalStateException("YouTube feed returned HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val root = json.parseToJsonElement(body)
            val results = mutableListOf<VideoItem>()
            collectRenderers(root, results, maxItems, shortsOnly)
            return results.distinctBy { it.id }
        }
    }

    private fun fetchHtmlInitialDataFeed(
        url: String,
        maxItems: Int = 48,
        shortsOnly: Boolean = false
    ): List<VideoItem> {
        val cookie = accountStore.cachedCookie.trim()
        if (cookie.isEmpty()) return emptyList()

        val request = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", OkHttpDownloader.DEFAULT_USER_AGENT)
            .header("Cookie", cookie)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (response.code == 401 || response.code == 403) {
                throw YouTubeAuthExpiredException("YouTube session expired. Please sign in again.")
            }
            val html = response.body?.string().orEmpty()
            if (html.isBlank()) return emptyList()

            val jsonBlob = extractYtInitialDataJson(html) ?: return emptyList()
            val root = json.parseToJsonElement(jsonBlob)
            val results = mutableListOf<VideoItem>()
            collectRenderers(root, results, maxItems, shortsOnly)
            return results.distinctBy { it.id }
        }
    }

    private fun extractYtInitialDataJson(html: String): String? {
        val markers = listOf("var ytInitialData = ", "window[\"ytInitialData\"] = ")
        for (marker in markers) {
            val startIdx = html.indexOf(marker)
            if (startIdx == -1) continue
            val jsonStart = html.indexOf('{', startIdx + marker.length)
            if (jsonStart == -1) continue
            var depth = 0
            var inStr = false
            var escaped = false
            for (i in jsonStart until html.length) {
                val c = html[i]
                if (inStr) {
                    if (escaped) {
                        escaped = false
                    } else if (c == '\\') {
                        escaped = true
                    } else if (c == '"') {
                        inStr = false
                    }
                } else {
                    when (c) {
                        '"' -> inStr = true
                        '{' -> depth++
                        '}' -> {
                            depth--
                            if (depth == 0) {
                                return html.substring(jsonStart, i + 1)
                            }
                        }
                    }
                }
            }
        }
        return null
    }

    private fun extractCookieValue(cookieHeader: String, key: String): String? {
        return cookieHeader.split(";")
            .map { it.trim() }
            .firstOrNull { it.startsWith("$key=") }
            ?.substringAfter("=")
            ?.takeIf { it.isNotBlank() }
    }

    private fun buildSapisidHash(sapisid: String): String {
        val timestamp = System.currentTimeMillis() / 1000L
        val origin = "https://www.youtube.com"
        val input = "$timestamp $sapisid $origin"
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${timestamp}_$hex"
    }

    private fun collectRenderers(
        node: JsonElement,
        out: MutableList<VideoItem>,
        maxItems: Int,
        shortsOnly: Boolean
    ) {
        if (out.size >= maxItems) return
        when (node) {
            is JsonObject -> {
                if (!shortsOnly) {
                    val renderer = node["videoRenderer"] as? JsonObject
                        ?: node["gridVideoRenderer"] as? JsonObject
                        ?: node["compactVideoRenderer"] as? JsonObject
                        ?: node["playlistVideoRenderer"] as? JsonObject
                    if (renderer != null) {
                        parseVideoRenderer(renderer)?.let { out.add(it) }
                        return
                    }
                }

                val reel = node["reelItemRenderer"] as? JsonObject
                if (reel != null) {
                    parseReelRenderer(reel)?.let { out.add(it) }
                    return
                }

                val lockup = node["shortsLockupViewModel"] as? JsonObject
                if (lockup != null) {
                    parseShortsLockup(lockup)?.let { out.add(it) }
                    return
                }

                for ((_, value) in node) {
                    collectRenderers(value, out, maxItems, shortsOnly)
                    if (out.size >= maxItems) return
                }
            }
            is JsonArray -> {
                for (item in node) {
                    collectRenderers(item, out, maxItems, shortsOnly)
                    if (out.size >= maxItems) return
                }
            }
            else -> Unit
        }
    }

    private fun parseVideoRenderer(obj: JsonObject): VideoItem? {
        val videoId = obj["videoId"]?.jsonPrimitive?.content?.takeIf { it.length == 11 } ?: return null
        val title = readText(obj["title"]).ifBlank { return null }

        val ownerRuns = (obj["ownerText"] ?: obj["shortBylineText"] ?: obj["longBylineText"])
            ?.jsonObject
            ?.get("runs")
            ?.jsonArray
        val firstOwner = ownerRuns?.firstOrNull()?.jsonObject
        val channelName = firstOwner?.get("text")?.jsonPrimitive?.content.orEmpty().ifBlank { "YouTube" }
        val browseId = firstOwner
            ?.get("navigationEndpoint")?.jsonObject
            ?.get("browseEndpoint")?.jsonObject
            ?.get("browseId")?.jsonPrimitive?.content.orEmpty()
        val channelUrl = if (browseId.isNotBlank()) "https://www.youtube.com/channel/$browseId" else ""

        val avatarUrl = obj["channelThumbnailSupportedRenderers"]?.jsonObject
            ?.get("channelThumbnailWithLinkRenderer")?.jsonObject
            ?.get("thumbnail")?.jsonObject
            ?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject
            ?.get("url")?.jsonPrimitive?.content

        val thumbnailUrl = obj["thumbnail"]?.jsonObject
            ?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject
            ?.get("url")?.jsonPrimitive?.content
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

        val lengthText = readText(obj["lengthText"])
        val isLive = lengthText.equals("LIVE", ignoreCase = true) ||
            obj["badges"]?.toString()?.contains("\"LIVE\"", ignoreCase = true) == true
        val durationSec = parseDurationToSeconds(lengthText)

        val viewCountText = readText(obj["viewCountText"]).ifBlank { readText(obj["shortViewCountText"]) }
        val views = parseApproxCount(viewCountText)
        val published = readText(obj["publishedTimeText"])

        return VideoItem(
            id = videoId,
            title = title,
            channelName = channelName,
            channelUrl = channelUrl,
            channelAvatarUrl = avatarUrl,
            thumbnailUrl = thumbnailUrl,
            durationSeconds = durationSec,
            viewCount = views,
            uploadDateText = published,
            isLive = isLive
        )
    }

    private fun parseReelRenderer(obj: JsonObject): VideoItem? {
        val videoId = obj["videoId"]?.jsonPrimitive?.content?.takeIf { it.length == 11 } ?: return null
        val title = readText(obj["headline"]).ifBlank { "YouTube Short" }
        val thumb = obj["thumbnail"]?.jsonObject
            ?.get("thumbnails")?.jsonArray
            ?.lastOrNull()?.jsonObject
            ?.get("url")?.jsonPrimitive?.content
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        val views = parseApproxCount(readText(obj["viewCountText"]))
        return VideoItem(
            id = videoId,
            title = title,
            channelName = "Shorts",
            channelUrl = "",
            channelAvatarUrl = null,
            thumbnailUrl = thumb,
            durationSeconds = 45L,
            viewCount = views,
            uploadDateText = "",
            isLive = false
        )
    }

    private fun parseShortsLockup(obj: JsonObject): VideoItem? {
        val entityId = obj["entityId"]?.jsonPrimitive?.content.orEmpty()
        val videoId = entityId.substringAfterLast("-").takeIf { it.length == 11 }
            ?: Regex("[?&]v=([a-zA-Z0-9_-]{11})|/shorts/([a-zA-Z0-9_-]{11})").find(obj.toString())
                ?.let { it.groupValues[1].ifBlank { it.groupValues[2] } }
            ?: return null
        val overlay = obj["overlayMetadata"] as? JsonObject
        val title = overlay?.get("primaryText")?.jsonObject?.get("content")?.jsonPrimitive?.content
            ?.ifBlank { "YouTube Short" } ?: "YouTube Short"
        val viewsText = overlay?.get("secondaryText")?.jsonObject?.get("content")?.jsonPrimitive?.content.orEmpty()
        val thumb = obj["thumbnail"]?.jsonObject
            ?.get("sources")?.jsonArray
            ?.lastOrNull()?.jsonObject
            ?.get("url")?.jsonPrimitive?.content
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        return VideoItem(
            id = videoId,
            title = title,
            channelName = "Shorts",
            channelUrl = "",
            channelAvatarUrl = null,
            thumbnailUrl = thumb,
            durationSeconds = 45L,
            viewCount = parseApproxCount(viewsText),
            uploadDateText = "",
            isLive = false
        )
    }

    private fun readText(element: JsonElement?): String {
        val obj = element as? JsonObject ?: return ""
        obj["simpleText"]?.jsonPrimitive?.content?.let { return it }
        obj["content"]?.jsonPrimitive?.content?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return ""
        return runs.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.content }.joinToString("")
    }

    private fun parseDurationToSeconds(text: String): Long {
        if (text.isBlank() || !text.contains(":")) return 0L
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> 0L
        }
    }

    private fun parseApproxCount(text: String): Long {
        if (text.isBlank()) return 0L
        val cleaned = text.uppercase().replace("VIEWS", "").replace("VIEW", "").replace(",", "").trim()
        val match = Regex("([0-9]+(?:\\.[0-9]+)?)\\s*([KMB])?").find(cleaned) ?: return 0L
        val number = match.groupValues[1].toDoubleOrNull() ?: return 0L
        return when (match.groupValues[2]) {
            "K" -> (number * 1_000).toLong()
            "M" -> (number * 1_000_000).toLong()
            "B" -> (number * 1_000_000_000).toLong()
            else -> number.toLong()
        }
    }
}
