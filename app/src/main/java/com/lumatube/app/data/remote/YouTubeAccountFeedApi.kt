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

/**
 * Fetches personalized YouTube Home recommendations ("FEwhat_to_watch") and
 * subscribed channels feed ("FEsubscriptions") using the user's locally stored
 * Google/YouTube session cookies via YouTube InnerTube.
 */
class YouTubeAccountFeedApi(
    private val okHttpClient: OkHttpClient,
    private val accountStore: AccountStore,
    private val json: Json
) {
    suspend fun fetchPersonalizedHomeFeed(): Result<List<VideoItem>> =
        fetchBrowseFeed("FEwhat_to_watch")

    suspend fun fetchSubscriptionsFeed(): Result<List<VideoItem>> =
        fetchBrowseFeed("FEsubscriptions")

    private suspend fun fetchBrowseFeed(browseId: String): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cookie = accountStore.cachedCookie.trim()
                if (cookie.isEmpty()) return@runCatching emptyList()

                val sapisid = extractCookieValue(cookie, "SAPISID")
                    ?: extractCookieValue(cookie, "__Secure-3PAPISID")
                    ?: return@runCatching emptyList()

                val authHeader = buildSapisidHash(sapisid)
                val payload = """
                    {
                      "context": {
                        "client": {
                          "clientName": "WEB",
                          "clientVersion": "2.20261201.01.00",
                          "hl": "en",
                          "gl": "US"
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
                    .header("X-YouTube-Client-Version", "2.20261201.01.00")
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("YouTube feed request returned HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) return@runCatching emptyList()
                    val root = json.parseToJsonElement(body)
                    val results = mutableListOf<VideoItem>()
                    collectVideoRenderers(root, results)
                    results.distinctBy { it.id }
                }
            }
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

    private fun collectVideoRenderers(node: JsonElement, out: MutableList<VideoItem>) {
        if (out.size >= 48) return
        when (node) {
            is JsonObject -> {
                val renderer = node["videoRenderer"] as? JsonObject
                    ?: node["gridVideoRenderer"] as? JsonObject
                    ?: node["compactVideoRenderer"] as? JsonObject
                if (renderer != null) {
                    parseVideoRenderer(renderer)?.let { out.add(it) }
                    return
                }
                for ((_, value) in node) {
                    collectVideoRenderers(value, out)
                    if (out.size >= 48) return
                }
            }
            is JsonArray -> {
                for (item in node) {
                    collectVideoRenderers(item, out)
                    if (out.size >= 48) return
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

    private fun readText(element: JsonElement?): String {
        val obj = element as? JsonObject ?: return ""
        obj["simpleText"]?.jsonPrimitive?.content?.let { return it }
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
