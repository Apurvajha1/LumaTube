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

data class AccountProfile(
    val displayName: String,
    val handle: String,
    val avatarUrl: String
)

data class AccountPagedVideos(
    val items: List<VideoItem>,
    val continuation: String? = null
)

/**
 * Real authenticated YouTube InnerTube API client.
 * - Matches OkHttpDownloader.DEFAULT_USER_AGENT used by GoogleLoginScreen
 * - Lazily extracts live INNERTUBE_API_KEY, INNERTUBE_CLIENT_VERSION, and VISITOR_DATA from youtube.com
 * - Retries once silently on HTTP 403 after refreshing stale visitorData/client config
 * - Builds complete SAPISIDHASH + SAPISID1PHASH + SAPISID3PHASH Authorization headers
 * - Filters out Shorts renderers at parse time so feeds stay strictly standard videos
 */
class YouTubeAccountFeedApi(
    private val okHttpClient: OkHttpClient,
    private val accountStore: AccountStore,
    private val json: Json
) {
    @Volatile
    private var cachedClientVersion: String = DEFAULT_CLIENT_VERSION

    @Volatile
    private var cachedApiKey: String? = null

    @Volatile
    private var cachedVisitorData: String? = accountStore.cachedVisitorData.ifBlank { null }

    @Volatile
    private var cachedDataSyncId: String? = accountStore.cachedDataSyncId.ifBlank { null }

    suspend fun fetchAccountProfile(): Result<AccountProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureLiveClientConfig()
                val body = executeAuthenticatedPost(
                    baseUrl = "https://www.youtube.com/youtubei/v1/account/account_menu",
                    payloadBuilder = { buildClientContextJson() }
                )
                val root = json.parseToJsonElement(body)
                var name = ""
                var handle = ""
                var avatar = ""
                fun walk(el: JsonElement) {
                    if (el is JsonObject) {
                        val header = el["activeAccountHeaderRenderer"] as? JsonObject
                        if (header != null) {
                            name = readText(header["accountName"])
                            handle = readText(header["channelHandle"]).ifBlank { readText(header["email"]) }
                            avatar = header["accountPhoto"]?.jsonObject
                                ?.get("thumbnails")?.jsonArray
                                ?.lastOrNull()?.jsonObject
                                ?.get("url")?.jsonPrimitive?.content.orEmpty()
                            return
                        }
                        for ((_, v) in el) {
                            if (name.isNotBlank() && avatar.isNotBlank()) return
                            walk(v)
                        }
                    } else if (el is JsonArray) {
                        for (item in el) {
                            if (name.isNotBlank() && avatar.isNotBlank()) return
                            walk(item)
                        }
                    }
                }
                walk(root)
                AccountProfile(
                    displayName = name.ifBlank { "Google Account" },
                    handle = handle,
                    avatarUrl = avatar
                )
            }
        }

    suspend fun fetchPersonalizedHomeFeedPaged(continuation: String? = null): Result<AccountPagedVideos> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureLiveClientConfig()
                val innerTube = fetchBrowseFeedRaw(
                    browseId = "FEwhat_to_watch",
                    continuation = continuation,
                    maxItems = 48
                )
                if (continuation != null || innerTube.items.size >= 4) {
                    return@runCatching innerTube
                }

                val htmlFallback = fetchHtmlInitialDataFeed("https://www.youtube.com/", maxItems = 48)
                if (htmlFallback.items.isNotEmpty()) return@runCatching htmlFallback

                val mobileFallback = fetchHtmlInitialDataFeed("https://m.youtube.com/", maxItems = 48)
                if (mobileFallback.items.isNotEmpty()) return@runCatching mobileFallback

                innerTube
            }
        }

    suspend fun fetchPersonalizedHomeFeed(): Result<List<VideoItem>> =
        fetchPersonalizedHomeFeedPaged(continuation = null).map { it.items }

    suspend fun fetchSubscriptionsFeed(): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureLiveClientConfig()
                val primary = runCatching { fetchBrowseFeedRaw("FEsubscriptions", maxItems = 48) }
                    .getOrNull()
                    ?.items
                    .orEmpty()
                if (primary.isNotEmpty()) return@runCatching primary
                fetchHtmlInitialDataFeed("https://www.youtube.com/feed/subscriptions", maxItems = 48).items
            }
        }

    suspend fun fetchWatchHistory(): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureLiveClientConfig()
                val primary = runCatching { fetchBrowseFeedRaw("FEhistory", maxItems = 60) }
                    .getOrNull()
                    ?.items
                    .orEmpty()
                if (primary.isNotEmpty()) return@runCatching primary
                fetchHtmlInitialDataFeed("https://www.youtube.com/feed/history", maxItems = 60).items
            }
        }

    suspend fun fetchWatchLater(): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureLiveClientConfig()
                val primary = runCatching { fetchBrowseFeedRaw("VLWL", maxItems = 50) }
                    .getOrNull()
                    ?.items
                    .orEmpty()
                if (primary.isNotEmpty()) return@runCatching primary
                fetchHtmlInitialDataFeed("https://www.youtube.com/playlist?list=WL", maxItems = 50).items
            }
        }

    suspend fun fetchLikedVideos(): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureLiveClientConfig()
                val primary = runCatching { fetchBrowseFeedRaw("VLLL", maxItems = 50) }
                    .getOrNull()
                    ?.items
                    .orEmpty()
                if (primary.isNotEmpty()) return@runCatching primary
                fetchHtmlInitialDataFeed("https://www.youtube.com/playlist?list=LL", maxItems = 50).items
            }
        }

    suspend fun likeVideo(videoId: String): Result<Unit> =
        postVideoRating("https://www.youtube.com/youtubei/v1/like/like", videoId)

    suspend fun removeLike(videoId: String): Result<Unit> =
        postVideoRating("https://www.youtube.com/youtubei/v1/like/removelike", videoId)

    suspend fun dislikeVideo(videoId: String): Result<Unit> =
        postVideoRating("https://www.youtube.com/youtubei/v1/like/dislike", videoId)

    suspend fun subscribeChannel(channelId: String): Result<Unit> =
        postSubscription("https://www.youtube.com/youtubei/v1/subscription/subscribe", channelId)

    suspend fun unsubscribeChannel(channelId: String): Result<Unit> =
        postSubscription("https://www.youtube.com/youtubei/v1/subscription/unsubscribe", channelId)

    /**
     * Two-way YouTube History reporting via InnerTube playbackTracking.
     * Fetches videostatsPlaybackUrl and pings it so watches update real YouTube History.
     */
    suspend fun reportPlaybackStart(videoId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cookie = accountStore.cachedCookie.trim()
                if (cookie.isEmpty() || videoId.isBlank()) return@runCatching
                ensureLiveClientConfig()
                val body = executeAuthenticatedPost(
                    baseUrl = "https://www.youtube.com/youtubei/v1/player",
                    payloadBuilder = {
                        buildClientContextJson("\"videoId\": \"${escapeJson(videoId)}\"")
                    }
                )
                val root = json.parseToJsonElement(body).jsonObject
                val tracking = root["playbackTracking"]?.jsonObject
                val playbackUrl = tracking
                    ?.get("videostatsPlaybackUrl")?.jsonObject
                    ?.get("baseUrl")?.jsonPrimitive?.content
                    ?.takeIf { it.startsWith("https://") }
                val watchtimeUrl = tracking
                    ?.get("videostatsWatchtimeUrl")?.jsonObject
                    ?.get("baseUrl")?.jsonPrimitive?.content
                    ?.takeIf { it.startsWith("https://") }
                if (watchtimeUrl != null) {
                    cachedWatchtimeUrls[videoId] = watchtimeUrl
                }
                if (playbackUrl == null) return@runCatching

                val authHeader = buildMultiSapisidAuthHeader(cookie) ?: return@runCatching
                val pingReq = Request.Builder()
                    .url(playbackUrl)
                    .get()
                    .header("User-Agent", OkHttpDownloader.DEFAULT_USER_AGENT)
                    .header("Cookie", cookie)
                    .header("Authorization", authHeader)
                    .header("Origin", "https://www.youtube.com")
                    .header("Referer", "https://www.youtube.com/watch?v=$videoId")
                    .build()
                okHttpClient.newCall(pingReq).execute().close()
            }
        }

    private val cachedWatchtimeUrls = java.util.concurrent.ConcurrentHashMap<String, String>()

    /**
     * Periodically reports watch progress to YouTube's videostatsWatchtimeUrl
     * so LumaTube playback updates real Watch History timestamps and recommendations.
     */
    suspend fun reportWatchtime(videoId: String, positionSeconds: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cookie = accountStore.cachedCookie.trim()
                val baseUrl = cachedWatchtimeUrls[videoId] ?: return@runCatching
                if (cookie.isEmpty() || videoId.isBlank() || positionSeconds <= 0L) return@runCatching
                val authHeader = buildMultiSapisidAuthHeader(cookie) ?: return@runCatching
                val sep = if (baseUrl.contains("?")) "&" else "?"
                val url = "${baseUrl}${sep}st=${positionSeconds}&et=${positionSeconds}&cmt=${positionSeconds}&ver=2"
                val pageId = accountStore.cachedDataSyncId.trim()
                val reqBuilder = Request.Builder()
                    .url(url)
                    .get()
                    .header("User-Agent", OkHttpDownloader.DEFAULT_USER_AGENT)
                    .header("Cookie", cookie)
                    .header("Authorization", authHeader)
                    .header("Origin", "https://www.youtube.com")
                    .header("Referer", "https://www.youtube.com/watch?v=$videoId")
                if (pageId.isNotEmpty() && pageId.all { it.isDigit() }) {
                    reqBuilder.header("X-Goog-PageId", pageId)
                }
                okHttpClient.newCall(reqBuilder.build()).execute().close()
            }
        }

    private fun ensureLiveClientConfig(forceRefresh: Boolean = false) {
        if (!forceRefresh && !cachedApiKey.isNullOrBlank() && !cachedVisitorData.isNullOrBlank()) return
        val cookie = accountStore.cachedCookie.trim()
        if (cookie.isEmpty()) return
        runCatching {
            val request = Request.Builder()
                .url("https://www.youtube.com/")
                .get()
                .header("User-Agent", OkHttpDownloader.DEFAULT_USER_AGENT)
                .header("Cookie", cookie)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use
                val html = response.body?.string().orEmpty()
                extractClientConfigFromHtml(html)
            }
        }
    }

    private fun extractClientConfigFromHtml(html: String) {
        Regex("\"INNERTUBE_CLIENT_VERSION\":\"([^\"]+)\"").find(html)?.groupValues?.get(1)?.let {
            cachedClientVersion = it
        }
        Regex("\"INNERTUBE_API_KEY\":\"([^\"]+)\"").find(html)?.groupValues?.get(1)?.let {
            cachedApiKey = it
        }
        val visitor = Regex("\"VISITOR_DATA\":\"([^\"]+)\"").find(html)?.groupValues?.get(1)
            ?: Regex("\"visitorData\":\"([^\"]+)\"").find(html)?.groupValues?.get(1)
        val syncId = Regex("\"DATASYNC_ID\":\"([^\"]+)\"").find(html)?.groupValues?.get(1)
            ?: Regex("\"dataSyncId\":\"([^\"]+)\"").find(html)?.groupValues?.get(1)
        if (!visitor.isNullOrBlank()) {
            cachedVisitorData = visitor
        }
        if (!syncId.isNullOrBlank()) {
            cachedDataSyncId = syncId
        }
        accountStore.saveClientTokens(visitorData = visitor, dataSyncId = syncId)
    }

    private fun buildClientContextJson(extraField: String? = null): String {
        val visitorField = cachedVisitorData
            ?.takeIf { it.isNotBlank() }
            ?.let { ",\n          \"visitorData\": \"${escapeJson(it)}\"" }
            .orEmpty()
        val trailing = if (!extraField.isNullOrBlank()) ",\n      $extraField" else ""
        return """
            {
              "context": {
                "client": {
                  "clientName": "WEB",
                  "clientVersion": "${escapeJson(cachedClientVersion)}",
                  "hl": "en",
                  "gl": "US"$visitorField
                }
              }$trailing
            }
        """.trimIndent()
    }

    private fun appendKeyParam(baseUrl: String): String {
        val key = cachedApiKey
        return if (!key.isNullOrBlank()) "$baseUrl?key=$key&prettyPrint=false" else "$baseUrl?prettyPrint=false"
    }

    private suspend fun postVideoRating(baseUrl: String, videoId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (videoId.isBlank()) return@runCatching
                ensureLiveClientConfig()
                executeAuthenticatedPost(
                    baseUrl = baseUrl,
                    payloadBuilder = {
                        buildClientContextJson("\"target\": { \"videoId\": \"${escapeJson(videoId)}\" }")
                    }
                )
                Unit
            }
        }

    private suspend fun postSubscription(baseUrl: String, channelId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!channelId.startsWith("UC")) return@runCatching
                ensureLiveClientConfig()
                executeAuthenticatedPost(
                    baseUrl = baseUrl,
                    payloadBuilder = {
                        buildClientContextJson("\"channelIds\": [\"${escapeJson(channelId)}\"]")
                    }
                )
                Unit
            }
        }

    private fun executeAuthenticatedPost(
        baseUrl: String,
        payloadBuilder: () -> String,
        allowVisitorRetry: Boolean = true
    ): String {
        val cookie = accountStore.cachedCookie.trim()
        if (cookie.isEmpty()) throw YouTubeAuthExpiredException("Not signed in to YouTube.")

        val authHeader = buildMultiSapisidAuthHeader(cookie)
            ?: throw YouTubeAuthExpiredException("Session cookies are missing SAPISID. Please sign in again.")

        val url = appendKeyParam(baseUrl)
        val payload = payloadBuilder()
        val requestBuilder = Request.Builder()
            .url(url)
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("User-Agent", OkHttpDownloader.DEFAULT_USER_AGENT)
            .header("Cookie", cookie)
            .header("Authorization", authHeader)
            .header("Origin", "https://www.youtube.com")
            .header("Referer", "https://www.youtube.com/")
            .header("X-Origin", "https://www.youtube.com")
            .header("X-Goog-AuthUser", accountStore.cachedAuthUser.ifBlank { "0" })
            .header("X-YouTube-Client-Name", "1")
            .header("X-YouTube-Client-Version", cachedClientVersion)
            .header("Sec-Fetch-Site", "same-origin")
            .header("Accept-Language", "en-US,en;q=0.9")

        val activeVisitor = cachedVisitorData?.takeIf { it.isNotBlank() }
            ?: accountStore.cachedVisitorData.takeIf { it.isNotBlank() }
        activeVisitor?.let {
            requestBuilder.header("X-Goog-Visitor-Id", it)
        }
        val activeSyncId = cachedDataSyncId?.takeIf { it.isNotBlank() }
            ?: accountStore.cachedDataSyncId.takeIf { it.isNotBlank() }
        // Brand Account delegated session IDs carry "||" separator; extract pageId when present
        val pageId = activeSyncId?.substringBefore("||")?.takeIf { it.isNotBlank() && it.all(Char::isDigit) }
        if (pageId != null) {
            requestBuilder.header("X-Goog-PageId", pageId)
        }

        okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
            if (response.code == 403 && allowVisitorRetry) {
                // Refresh stale visitorData & client config once silently before failing
                cachedVisitorData = null
                cachedApiKey = null
                ensureLiveClientConfig(forceRefresh = true)
                return executeAuthenticatedPost(baseUrl, payloadBuilder, allowVisitorRetry = false)
            }
            if (response.code == 401 || response.code == 403) {
                throw YouTubeAuthExpiredException("YouTube session expired (HTTP ${response.code}). Please sign in again.")
            }
            if (!response.isSuccessful) {
                throw IllegalStateException("YouTube API returned HTTP ${response.code}")
            }
            return response.body?.string().orEmpty()
        }
    }

    private fun fetchBrowseFeedRaw(
        browseId: String,
        continuation: String? = null,
        maxItems: Int = 48
    ): AccountPagedVideos {
        val cookie = accountStore.cachedCookie.trim()
        if (cookie.isEmpty()) return AccountPagedVideos(emptyList(), null)

        val targetField = if (!continuation.isNullOrBlank()) {
            "\"continuation\": \"${escapeJson(continuation)}\""
        } else {
            "\"browseId\": \"${escapeJson(browseId)}\""
        }

        val body = executeAuthenticatedPost(
            baseUrl = "https://www.youtube.com/youtubei/v1/browse",
            payloadBuilder = { buildClientContextJson(targetField) }
        )
        if (body.isBlank()) return AccountPagedVideos(emptyList(), null)
        val root = json.parseToJsonElement(body)
        val results = mutableListOf<VideoItem>()
        collectRenderers(root, results, maxItems)
        val nextToken = findContinuationToken(root)
        return AccountPagedVideos(results.distinctBy { it.id }.filterNot { it.isShort }, nextToken)
    }

    private fun fetchHtmlInitialDataFeed(
        url: String,
        maxItems: Int = 48
    ): AccountPagedVideos {
        val cookie = accountStore.cachedCookie.trim()
        if (cookie.isEmpty()) return AccountPagedVideos(emptyList(), null)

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
                throw YouTubeAuthExpiredException("YouTube session expired (HTTP ${response.code}). Please sign in again.")
            }
            val html = response.body?.string().orEmpty()
            if (html.isBlank()) return AccountPagedVideos(emptyList(), null)

            extractClientConfigFromHtml(html)

            val jsonBlob = extractYtInitialDataJson(html) ?: return AccountPagedVideos(emptyList(), null)
            val root = json.parseToJsonElement(jsonBlob)
            val results = mutableListOf<VideoItem>()
            collectRenderers(root, results, maxItems)
            val nextToken = findContinuationToken(root)
            return AccountPagedVideos(results.distinctBy { it.id }.filterNot { it.isShort }, nextToken)
        }
    }

    private fun buildMultiSapisidAuthHeader(cookie: String): String? {
        val sapisid = extractCookieValue(cookie, "SAPISID")
        val sapisid1p = extractCookieValue(cookie, "__Secure-1PAPISID")
        val sapisid3p = extractCookieValue(cookie, "__Secure-3PAPISID")
        if (sapisid == null && sapisid1p == null && sapisid3p == null) return null

        val ts = System.currentTimeMillis() / 1000L
        val origin = "https://www.youtube.com"
        val parts = mutableListOf<String>()
        if (sapisid != null) parts.add("SAPISIDHASH ${ts}_${sha1("$ts $sapisid $origin")}")
        if (sapisid1p != null) parts.add("SAPISID1PHASH ${ts}_${sha1("$ts $sapisid1p $origin")}")
        if (sapisid3p != null) parts.add("SAPISID3PHASH ${ts}_${sha1("$ts $sapisid3p $origin")}")
        return parts.joinToString(" ")
    }

    private fun sha1(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun findContinuationToken(node: JsonElement): String? {
        when (node) {
            is JsonObject -> {
                val contItem = node["continuationItemRenderer"] as? JsonObject
                if (contItem != null) {
                    val token = contItem["continuationEndpoint"]?.jsonObject
                        ?.get("continuationCommand")?.jsonObject
                        ?.get("token")?.jsonPrimitive?.content
                    if (!token.isNullOrBlank()) return token
                }
                for ((_, value) in node) {
                    val found = findContinuationToken(value)
                    if (found != null) return found
                }
            }
            is JsonArray -> {
                for (item in node) {
                    val found = findContinuationToken(item)
                    if (found != null) return found
                }
            }
            else -> Unit
        }
        return null
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")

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

    private fun collectRenderers(
        node: JsonElement,
        out: MutableList<VideoItem>,
        maxItems: Int
    ) {
        if (out.size >= maxItems) return
        when (node) {
            is JsonObject -> {
                // Always skip Shorts shelves and vertical lockups
                if (node.containsKey("reelItemRenderer") || node.containsKey("shortsLockupViewModel") || node.containsKey("reelShelfRenderer")) {
                    return
                }
                val renderer = node["videoRenderer"] as? JsonObject
                    ?: node["gridVideoRenderer"] as? JsonObject
                    ?: node["compactVideoRenderer"] as? JsonObject
                    ?: node["playlistVideoRenderer"] as? JsonObject
                if (renderer != null) {
                    parseVideoRenderer(renderer)?.let { out.add(it) }
                    return
                }

                for ((_, value) in node) {
                    collectRenderers(value, out, maxItems)
                    if (out.size >= maxItems) return
                }
            }
            is JsonArray -> {
                for (item in node) {
                    collectRenderers(item, out, maxItems)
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

    companion object {
        private const val DEFAULT_CLIENT_VERSION = "2.20260115.01.00"
    }
}
