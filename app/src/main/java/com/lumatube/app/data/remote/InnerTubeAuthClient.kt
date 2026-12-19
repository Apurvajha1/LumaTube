package com.lumatube.app.data.remote

import com.lumatube.app.data.local.SubscriptionEntity
import com.lumatube.app.data.local.WatchHistoryEntity
import com.lumatube.app.data.local.WatchLaterEntity
import com.lumatube.app.data.model.PagedVideos
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.data.repository.LibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import kotlin.random.Random

data class GoogleAccountInfo(
    val name: String,
    val handle: String,
    val avatarUrl: String = ""
)

data class AccountSyncResult(
    val historyCount: Int,
    val subscriptionsCount: Int,
    val watchLaterCount: Int,
    val likedCount: Int,
    val playlistsCount: Int
)

/**
 * InnerTube client for optional on-device Google session auth (Metrolist-style).
 * Supports profile info, history/subs/playlist import, playback history reporting,
 * and exporting local playlists back to YouTube.
 */
class InnerTubeAuthClient(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    private data class ClientConfig(val apiKey: String, val clientVersion: String)

    @Volatile
    private var cachedConfig: ClientConfig? = null

    suspend fun fetchAccountInfo(cookie: String): GoogleAccountInfo? = withContext(Dispatchers.IO) {
        if (!hasRequiredCookies(cookie)) return@withContext null
        val root = postInnerTube(
            endpoint = "account/account_menu",
            cookie = cookie,
            extraFields = emptyMap()
        ) ?: return@withContext null

        val header = findFirstObject(root, "activeAccountHeaderRenderer") ?: return@withContext null
        val name = extractText(header["accountName"]) ?: return@withContext null
        val handle = extractText(header["channelHandle"]).orEmpty()
        val avatarUrl = extractBestThumbnail(header["accountPhoto"])
        GoogleAccountInfo(name = name, handle = handle, avatarUrl = avatarUrl)
    }


    suspend fun importHistoryOnly(
        cookie: String,
        libraryRepository: LibraryRepository
    ): Int = withContext(Dispatchers.IO) {
        if (!hasRequiredCookies(cookie)) return@withContext 0
        val history = fetchWatchHistory(cookie)
        if (history.isNotEmpty()) libraryRepository.importHistory(history)
        history.size
    }

    suspend fun importAllToLibrary(
        cookie: String,
        libraryRepository: LibraryRepository
    ): AccountSyncResult = withContext(Dispatchers.IO) {
        val history = fetchWatchHistory(cookie)
        if (history.isNotEmpty()) libraryRepository.importHistory(history)

        val subs = fetchSubscriptions(cookie)
        if (subs.isNotEmpty()) libraryRepository.importSubscriptions(subs)

        val watchLater = fetchPlaylistVideos(cookie, browseId = "VLWL")
        if (watchLater.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val entities = watchLater.mapIndexed { idx, v ->
                WatchLaterEntity(
                    videoId = v.videoId,
                    title = v.title,
                    channelName = v.channelName,
                    channelUrl = v.channelUrl,
                    thumbnailUrl = v.thumbnailUrl,
                    durationSeconds = v.durationSeconds,
                    viewCount = 0L,
                    uploadDateText = v.uploadDateText,
                    addedAt = now - idx * 1000L
                )
            }
            libraryRepository.importWatchLater(entities)
        }

        val liked = fetchPlaylistVideos(cookie, browseId = "VLLL")
        if (liked.isNotEmpty()) libraryRepository.importLikedPlaylist(liked)

        var importedPlaylists = 0
        val remotePlaylists = fetchUserPlaylists(cookie)
        for ((title, browseId) in remotePlaylists) {
            if (browseId == "VLWL" || browseId == "VLLL") continue
            val videos = fetchPlaylistVideos(cookie, browseId)
            if (videos.isNotEmpty()) {
                libraryRepository.importNamedPlaylist(title, videos)
                importedPlaylists++
            }
        }

        AccountSyncResult(
            historyCount = history.size,
            subscriptionsCount = subs.size,
            watchLaterCount = watchLater.size,
            likedCount = liked.size,
            playlistsCount = importedPlaylists
        )
    }

    suspend fun exportLocalPlaylistsToYouTube(
        cookie: String,
        libraryRepository: LibraryRepository
    ): Int = withContext(Dispatchers.IO) {
        if (!hasRequiredCookies(cookie)) return@withContext 0
        val allPlaylists = libraryRepository.getAllPlaylistsWithItems()
        var exportedCount = 0
        for ((playlist, items) in allPlaylists) {
            if (items.isEmpty()) continue
            if (playlist.name.equals("Liked Videos", ignoreCase = true)) continue
            val videoIds = items.map { it.videoId }.distinct().take(100)
            if (createYouTubePlaylist(cookie, playlist.name, videoIds)) {
                exportedCount++
            }
        }
        exportedCount
    }

    suspend fun reportPlaybackToYouTube(
        cookie: String,
        videoId: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (!hasRequiredCookies(cookie) || videoId.isBlank()) return@withContext false
        val root = postInnerTube(
            endpoint = "player",
            cookie = cookie,
            extraFields = mapOf("videoId" to JsonPrimitive(videoId))
        ) ?: return@withContext false

        val baseUrl = root["playbackTracking"]?.jsonObject
            ?.get("videostatsPlaybackUrl")?.jsonObject
            ?.get("baseUrl")?.jsonPrimitive?.contentOrNull
            ?.takeIf { it.isNotBlank() }
            ?: return@withContext false

        val config = resolveClientConfig(cookie)
        val authHeader = buildAuthorizationHeader(cookie) ?: return@withContext false
        val cpn = randomCpn()
        val pingUrl = baseUrl.toHttpUrlOrNull()?.newBuilder()
            ?.addQueryParameter("cpn", cpn)
            ?.addQueryParameter("c", "WEB")
            ?.addQueryParameter("cver", config.clientVersion)
            ?.addQueryParameter("ver", "2")
            ?.build()
            ?: return@withContext false

        val req = Request.Builder()
            .url(pingUrl)
            .header("User-Agent", OkHttpDownloader.DEFAULT_USER_AGENT)
            .header("Cookie", cookie)
            .header("Authorization", authHeader)
            .header("Origin", ORIGIN)
            .header("X-Origin", ORIGIN)
            .get()
            .build()

        runCatching {
            okHttpClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    private fun createYouTubePlaylist(
        cookie: String,
        title: String,
        videoIds: List<String>
    ): Boolean {
        val config = resolveClientConfig(cookie)
        val authHeader = buildAuthorizationHeader(cookie) ?: return false

        val bodyJson = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "WEB")
                    put("clientVersion", config.clientVersion)
                    put("hl", "en")
                    put("gl", "US")
                }
            }
            put("title", title)
            put("privacyStatus", "PRIVATE")
            putJsonArray("videoIds") {
                videoIds.forEach { add(it) }
            }
        }.toString()

        val url = "https://www.youtube.com/youtubei/v1/playlist/create?key=${config.apiKey}&prettyPrint=false"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", OkHttpDownloader.DEFAULT_USER_AGENT)
            .header("Cookie", cookie)
            .header("Authorization", authHeader)
            .header("X-Origin", ORIGIN)
            .header("Origin", ORIGIN)
            .header("X-YouTube-Client-Name", "1")
            .header("X-YouTube-Client-Version", config.clientVersion)
            .header("Content-Type", "application/json")
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return runCatching {
            okHttpClient.newCall(req).execute().use { resp -> resp.isSuccessful }
        }.getOrDefault(false)
    }

    private fun fetchUserPlaylists(cookie: String): List<Pair<String, String>> {
        val root = postInnerTube(
            endpoint = "browse",
            cookie = cookie,
            extraFields = mapOf("browseId" to JsonPrimitive("FElibrary"))
        ) ?: return emptyList()

        val found = LinkedHashMap<String, String>()
        collectObjects(root, setOf("gridPlaylistRenderer", "playlistRenderer", "richItemRenderer")) { obj ->
            val playlistId = obj["playlistId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: return@collectObjects
            val title = extractText(obj["title"])?.takeIf { it.isNotBlank() } ?: return@collectObjects
            val browseId = if (playlistId.startsWith("VL")) playlistId else "VL$playlistId"
            found[browseId] = title
        }
        return found.entries.map { (browseId, title) -> title to browseId }
    }


    suspend fun fetchHomeFeed(
        cookie: String,
        continuation: String? = null
    ): Result<PagedVideos> = withContext(Dispatchers.IO) {
        runCatching {
            if (!hasRequiredCookies(cookie)) throw IllegalStateException("Not signed in")
            val extra: Map<String, JsonElement> = if (continuation.isNullOrBlank()) {
                mapOf("browseId" to JsonPrimitive("FEwhat_to_watch"))
            } else {
                mapOf("continuation" to JsonPrimitive(continuation))
            }
            val root = postInnerTube(
                endpoint = "browse",
                cookie = cookie,
                extraFields = extra
            ) ?: throw IllegalStateException("Could not reach YouTube Home feed")

            val collected = LinkedHashMap<String, VideoItem>()
            collectObjects(root, setOf("videoRenderer", "compactVideoRenderer")) { obj ->
                val videoId = obj["videoId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: return@collectObjects
                if (isShort(obj) || collected.containsKey(videoId)) return@collectObjects

                val title = extractText(obj["title"])?.takeIf { it.isNotBlank() } ?: return@collectObjects
                val channelRun = firstRun(obj["ownerText"]) ?: firstRun(obj["longBylineText"]) ?: firstRun(obj["shortBylineText"])
                val channelName = channelRun?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "YouTube" }
                val channelUrl = extractChannelUrl(channelRun)
                val avatarUrl = extractBestThumbnail(
                    obj["channelThumbnailSupportedRenderers"]?.jsonObject
                        ?.get("channelThumbnailWithLinkRenderer")?.jsonObject
                        ?.get("thumbnail")
                ).ifBlank { null }
                val thumb = extractBestThumbnail(obj["thumbnail"])
                    .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
                val lengthText = extractText(obj["lengthText"]).orEmpty()
                val duration = parseDurationSeconds(lengthText)
                val uploadDate = extractText(obj["publishedTimeText"]).orEmpty()
                val viewsText = extractText(obj["viewCountText"]) ?: extractText(obj["shortViewCountText"]).orEmpty()
                val viewCount = parseViewCount(viewsText)
                val isLive = lengthText.equals("LIVE", ignoreCase = true) ||
                    obj["badges"]?.toString()?.contains("LIVE", ignoreCase = true) == true

                collected[videoId] = VideoItem(
                    id = videoId,
                    title = title,
                    channelName = channelName,
                    channelUrl = channelUrl,
                    channelAvatarUrl = avatarUrl,
                    thumbnailUrl = thumb,
                    durationSeconds = duration,
                    viewCount = viewCount,
                    uploadDateText = uploadDate,
                    isLive = isLive,
                    isShort = false
                )
            }

            val nextToken = findContinuationToken(root)
            if (collected.isEmpty()) throw IllegalStateException("No recommendations returned")
            PagedVideos(items = collected.values.toList(), nextPageToken = nextToken)
        }
    }

    private fun parseViewCount(text: String): Long {
        if (text.isBlank()) return 0L
        val clean = text.lowercase().replace(",", "").replace("views", "").replace("view", "").trim()
        val numPart = Regex("[0-9]+(\\.[0-9]+)?").find(clean)?.value?.toDoubleOrNull() ?: return 0L
        return when {
            clean.contains("b") -> (numPart * 1_000_000_000).toLong()
            clean.contains("m") -> (numPart * 1_000_000).toLong()
            clean.contains("k") -> (numPart * 1_000).toLong()
            else -> numPart.toLong()
        }
    }

    private fun findContinuationToken(root: JsonElement): String? {
        var token: String? = null
        collectObjects(root, setOf("continuationCommand")) { obj ->
            if (token == null) {
                token = obj["token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            }
        }
        return token
    }

    private fun fetchWatchHistory(cookie: String): List<WatchHistoryEntity> {
        val root = postInnerTube(
            endpoint = "browse",
            cookie = cookie,
            extraFields = mapOf("browseId" to JsonPrimitive("FEhistory"))
        ) ?: return emptyList()

        val collected = LinkedHashMap<String, WatchHistoryEntity>()
        val now = System.currentTimeMillis()

        collectObjects(root, setOf("videoRenderer", "compactVideoRenderer")) { obj ->
            val videoId = obj["videoId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@collectObjects
            if (isShort(obj) || collected.containsKey(videoId)) return@collectObjects

            val title = extractText(obj["title"])?.takeIf { it.isNotBlank() } ?: return@collectObjects
            val channelRun = firstRun(obj["ownerText"]) ?: firstRun(obj["longBylineText"]) ?: firstRun(obj["shortBylineText"])
            val channelName = channelRun?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "YouTube" }
            val channelUrl = extractChannelUrl(channelRun)
            val thumb = extractBestThumbnail(obj["thumbnail"])
                .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
            val duration = parseDurationSeconds(extractText(obj["lengthText"]).orEmpty())
            val uploadDate = extractText(obj["publishedTimeText"]).orEmpty()

            collected[videoId] = WatchHistoryEntity(
                videoId = videoId,
                title = title,
                channelName = channelName,
                channelUrl = channelUrl,
                thumbnailUrl = thumb,
                durationSeconds = duration,
                viewCount = 0L,
                uploadDateText = uploadDate,
                lastPositionMs = 0L,
                watchedAt = now - collected.size * 1000L
            )
        }
        return collected.values.toList()
    }

    private fun fetchSubscriptions(cookie: String): List<SubscriptionEntity> {
        val root = postInnerTube(
            endpoint = "browse",
            cookie = cookie,
            extraFields = mapOf("browseId" to JsonPrimitive("FEchannels"))
        ) ?: return emptyList()

        val collected = LinkedHashMap<String, SubscriptionEntity>()
        val now = System.currentTimeMillis()

        collectObjects(root, setOf("channelRenderer", "gridChannelRenderer")) { obj ->
            val channelId = obj["channelId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: return@collectObjects
            if (collected.containsKey(channelId)) return@collectObjects

            val title = extractText(obj["title"])?.takeIf { it.isNotBlank() } ?: return@collectObjects
            val navUrl = obj["navigationEndpoint"]?.jsonObject
                ?.get("commandMetadata")?.jsonObject
                ?.get("webCommandMetadata")?.jsonObject
                ?.get("url")?.jsonPrimitive?.contentOrNull
            val channelUrl = when {
                !navUrl.isNullOrBlank() && navUrl.startsWith("http") -> navUrl
                !navUrl.isNullOrBlank() -> "https://www.youtube.com$navUrl"
                else -> "https://www.youtube.com/channel/$channelId"
            }
            val avatar = extractBestThumbnail(obj["thumbnail"])

            collected[channelId] = SubscriptionEntity(
                channelId = channelId,
                channelName = title,
                channelUrl = channelUrl,
                avatarUrl = avatar,
                subscribedAt = now - collected.size * 1000L
            )
        }
        return collected.values.toList()
    }

    private fun fetchPlaylistVideos(cookie: String, browseId: String): List<WatchHistoryEntity> {
        val root = postInnerTube(
            endpoint = "browse",
            cookie = cookie,
            extraFields = mapOf("browseId" to JsonPrimitive(browseId))
        ) ?: return emptyList()

        val collected = LinkedHashMap<String, WatchHistoryEntity>()
        val now = System.currentTimeMillis()

        collectObjects(root, setOf("playlistVideoRenderer", "videoRenderer")) { obj ->
            val videoId = obj["videoId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@collectObjects
            if (isShort(obj) || collected.containsKey(videoId)) return@collectObjects

            val title = extractText(obj["title"])?.takeIf { it.isNotBlank() } ?: return@collectObjects
            val channelRun = firstRun(obj["shortBylineText"]) ?: firstRun(obj["ownerText"]) ?: firstRun(obj["longBylineText"])
            val channelName = channelRun?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "YouTube" }
            val channelUrl = extractChannelUrl(channelRun)
            val thumb = extractBestThumbnail(obj["thumbnail"])
                .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
            val duration = obj["lengthSeconds"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                ?: parseDurationSeconds(extractText(obj["lengthText"]).orEmpty())

            collected[videoId] = WatchHistoryEntity(
                videoId = videoId,
                title = title,
                channelName = channelName,
                channelUrl = channelUrl,
                thumbnailUrl = thumb,
                durationSeconds = duration,
                viewCount = 0L,
                uploadDateText = "",
                lastPositionMs = 0L,
                watchedAt = now - collected.size * 1000L
            )
        }
        return collected.values.toList()
    }

    private fun postInnerTube(
        endpoint: String,
        cookie: String,
        extraFields: Map<String, JsonElement>
    ): JsonObject? {
        val config = resolveClientConfig(cookie)
        val authHeader = buildAuthorizationHeader(cookie) ?: return null

        val bodyJson = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "WEB")
                    put("clientVersion", config.clientVersion)
                    put("hl", "en")
                    put("gl", "US")
                }
            }
            extraFields.forEach { (k, v) -> put(k, v) }
        }.toString()

        val url = "https://www.youtube.com/youtubei/v1/$endpoint?key=${config.apiKey}&prettyPrint=false"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", OkHttpDownloader.DEFAULT_USER_AGENT)
            .header("Cookie", cookie)
            .header("Authorization", authHeader)
            .header("X-Origin", ORIGIN)
            .header("Origin", ORIGIN)
            .header("X-YouTube-Client-Name", "1")
            .header("X-YouTube-Client-Version", config.clientVersion)
            .header("Content-Type", "application/json")
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return runCatching {
            okHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) null else json.parseToJsonElement(raw).jsonObject
            }
        }.getOrNull()
    }

    private fun resolveClientConfig(cookie: String): ClientConfig {
        cachedConfig?.let { return it }
        val extracted = runCatching {
            val req = Request.Builder()
                .url("https://www.youtube.com/")
                .header("User-Agent", OkHttpDownloader.DEFAULT_USER_AGENT)
                .header("Cookie", cookie)
                .get()
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                val html = resp.body?.string().orEmpty()
                val key = API_KEY_REGEX.find(html)?.groupValues?.getOrNull(1)
                val ver = CLIENT_VER_REGEX.find(html)?.groupValues?.getOrNull(1)
                if (!key.isNullOrBlank() && !ver.isNullOrBlank()) {
                    ClientConfig(apiKey = key, clientVersion = ver)
                } else {
                    null
                }
            }
        }.getOrNull()
        val resolved = extracted ?: ClientConfig(apiKey = FALLBACK_API_KEY, clientVersion = FALLBACK_CLIENT_VERSION)
        cachedConfig = resolved
        return resolved
    }

    private fun isShort(obj: JsonObject): Boolean {
        val url = obj["navigationEndpoint"]?.jsonObject
            ?.get("commandMetadata")?.jsonObject
            ?.get("webCommandMetadata")?.jsonObject
            ?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
        return url.startsWith("/shorts/")
    }

    private fun firstRun(element: JsonElement?): JsonObject? =
        (element as? JsonObject)?.get("runs")?.jsonArray?.firstOrNull()?.jsonObject

    private fun extractChannelUrl(run: JsonObject?): String {
        val url = run?.get("navigationEndpoint")?.jsonObject
            ?.get("commandMetadata")?.jsonObject
            ?.get("webCommandMetadata")?.jsonObject
            ?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
        return when {
            url.startsWith("http") -> url
            url.isNotBlank() -> "https://www.youtube.com$url"
            else -> ""
        }
    }

    private fun extractText(element: JsonElement?): String? {
        val obj = element as? JsonObject ?: return null
        obj["simpleText"]?.jsonPrimitive?.contentOrNull?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return null
        return runs.joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull.orEmpty() }
            .takeIf { it.isNotBlank() }
    }

    private fun extractBestThumbnail(element: JsonElement?): String {
        val thumbs = (element as? JsonObject)?.get("thumbnails") as? JsonArray ?: return ""
        val url = thumbs.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
        return when {
            url.startsWith("//") -> "https:$url"
            else -> url
        }
    }

    private fun parseDurationSeconds(text: String): Long {
        if (text.isBlank()) return 0L
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            2 -> parts[0] * 60 + parts[1]
            1 -> parts[0]
            else -> 0L
        }
    }

    private fun randomCpn(): String {
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
        return (1..16).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    private fun findFirstObject(element: JsonElement, key: String): JsonObject? {
        when (element) {
            is JsonObject -> {
                element[key]?.let { if (it is JsonObject) return it }
                for (value in element.values) {
                    findFirstObject(value, key)?.let { return it }
                }
            }
            is JsonArray -> {
                for (item in element) {
                    findFirstObject(item, key)?.let { return it }
                }
            }
            else -> Unit
        }
        return null
    }

    private fun collectObjects(
        element: JsonElement,
        targetKeys: Set<String>,
        onMatch: (JsonObject) -> Unit
    ) {
        when (element) {
            is JsonObject -> {
                for ((k, v) in element) {
                    if (k in targetKeys && v is JsonObject) {
                        onMatch(v)
                    } else {
                        collectObjects(v, targetKeys, onMatch)
                    }
                }
            }
            is JsonArray -> {
                for (item in element) {
                    collectObjects(item, targetKeys, onMatch)
                }
            }
            else -> Unit
        }
    }

    companion object {
        private const val ORIGIN = "https://www.youtube.com"
        private const val FALLBACK_API_KEY = "AIzaSyAO_FJ2SlqU8Q4STEHLGCilw_Y9_11qcW8"
        private const val FALLBACK_CLIENT_VERSION = "2.20261201.00.00"
        private val API_KEY_REGEX = Regex("\"INNERTUBE_API_KEY\"\\s*:\\s*\"([^\"]+)\"")
        private val CLIENT_VER_REGEX = Regex("\"INNERTUBE_CLIENT_VERSION\"\\s*:\\s*\"([^\"]+)\"")

        fun parseCookieMap(cookie: String): Map<String, String> =
            cookie.split(";")
                .mapNotNull { part ->
                    val idx = part.indexOf('=')
                    if (idx <= 0) return@mapNotNull null
                    val k = part.substring(0, idx).trim()
                    val v = part.substring(idx + 1).trim()
                    if (k.isNotEmpty() && v.isNotEmpty()) k to v else null
                }
                .toMap()

        fun hasRequiredCookies(cookie: String): Boolean {
            val map = parseCookieMap(cookie)
            val hasSapisid = !map["SAPISID"].isNullOrBlank() || !map["__Secure-3PAPISID"].isNullOrBlank()
            val hasSession = !map["SID"].isNullOrBlank() || !map["LOGIN_INFO"].isNullOrBlank()
            return hasSapisid && hasSession
        }

        fun buildAuthorizationHeader(cookie: String): String? {
            val map = parseCookieMap(cookie)
            val sapisid = map["SAPISID"] ?: map["__Secure-3PAPISID"] ?: return null
            val sapisid1p = map["__Secure-1PAPISID"] ?: sapisid
            val sapisid3p = map["__Secure-3PAPISID"] ?: sapisid
            val ts = System.currentTimeMillis() / 1000L
            return listOf(
                "SAPISIDHASH ${ts}_${sha1("$ts $sapisid $ORIGIN")}",
                "SAPISID1PHASH ${ts}_${sha1("$ts $sapisid1p $ORIGIN")}",
                "SAPISID3PHASH ${ts}_${sha1("$ts $sapisid3p $ORIGIN")}"
            ).joinToString(" ")
        }

        private fun sha1(input: String): String {
            val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
