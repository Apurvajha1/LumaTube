package com.lumatube.app.data.repository

import com.lumatube.app.data.local.LumaTubeDatabase
import com.lumatube.app.data.local.PlaylistEntity
import com.lumatube.app.data.local.PlaylistItemEntity
import com.lumatube.app.data.local.SubscriptionEntity
import com.lumatube.app.data.local.WatchHistoryEntity
import com.lumatube.app.data.local.WatchLaterEntity
import com.lumatube.app.data.model.BackupData
import com.lumatube.app.data.model.BackupHistoryItem
import com.lumatube.app.data.model.BackupPlaylist
import com.lumatube.app.data.model.BackupSubscription
import com.lumatube.app.data.model.BackupVideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupManager(
    private val db: LumaTubeDatabase,
    private val json: Json
) {
    suspend fun exportToJson(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val subs = db.subscriptionDao().getAll().map {
                BackupSubscription(it.channelId, it.channelName, it.channelUrl, it.avatarUrl, it.subscribedAt)
            }
            val history = db.watchHistoryDao().getAll().map {
                BackupHistoryItem(
                    videoId = it.videoId,
                    title = it.title,
                    channelName = it.channelName,
                    channelUrl = it.channelUrl,
                    thumbnailUrl = it.thumbnailUrl,
                    durationSeconds = it.durationSeconds,
                    viewCount = it.viewCount,
                    uploadDateText = it.uploadDateText,
                    lastPositionMs = it.lastPositionMs,
                    watchedAt = it.watchedAt
                )
            }
            val watchLater = db.watchLaterDao().getAll().map {
                BackupVideoItem(
                    videoId = it.videoId,
                    title = it.title,
                    channelName = it.channelName,
                    channelUrl = it.channelUrl,
                    thumbnailUrl = it.thumbnailUrl,
                    durationSeconds = it.durationSeconds,
                    viewCount = it.viewCount,
                    uploadDateText = it.uploadDateText,
                    addedAt = it.addedAt
                )
            }
            val playlists = db.playlistDao().getAllPlaylists().map { playlist ->
                val items = db.playlistDao().getItems(playlist.id).map {
                    BackupVideoItem(
                        videoId = it.videoId,
                        title = it.title,
                        channelName = it.channelName,
                        channelUrl = it.channelUrl,
                        thumbnailUrl = it.thumbnailUrl,
                        durationSeconds = it.durationSeconds,
                        viewCount = it.viewCount,
                        uploadDateText = it.uploadDateText,
                        addedAt = it.addedAt
                    )
                }
                BackupPlaylist(playlist.name, playlist.createdAt, items)
            }

            json.encodeToString(
                BackupData(
                    subscriptions = subs,
                    watchHistory = history,
                    watchLater = watchLater,
                    playlists = playlists
                )
            )
        }
    }

    suspend fun importSubscriptionsCsv(rawCsv: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanedCsv = rawCsv.removePrefix("\uFEFF")
            val lines = cleanedCsv.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
            if (lines.isEmpty()) throw IllegalArgumentException("CSV file is empty")
            val parsed = lines.drop(1).mapNotNull { line ->
                val cols = line.split(",", limit = 3).map { it.trim().trim('"') }
                if (cols.size >= 3 && cols[1].startsWith("http")) {
                    SubscriptionEntity(
                        channelId = cols[0].ifBlank { cols[1] },
                        channelUrl = cols[1],
                        channelName = cols[2].ifBlank { "YouTube Channel" },
                        avatarUrl = ""
                    )
                } else null
            }
            db.subscriptionDao().upsertAll(parsed)
            "Imported ${parsed.size} YouTube subscriptions from CSV!"
        }
    }

    suspend fun importFromJson(rawJson: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val data = json.decodeFromString<BackupData>(rawJson.removePrefix("\uFEFF").trim())
            db.subscriptionDao().upsertAll(
                data.subscriptions.map {
                    SubscriptionEntity(it.channelId, it.channelName, it.channelUrl, it.avatarUrl, it.subscribedAt)
                }
            )
            db.watchHistoryDao().upsertAll(
                data.watchHistory.map {
                    WatchHistoryEntity(
                        videoId = it.videoId,
                        title = it.title,
                        channelName = it.channelName,
                        channelUrl = it.channelUrl,
                        thumbnailUrl = it.thumbnailUrl,
                        durationSeconds = it.durationSeconds,
                        viewCount = it.viewCount,
                        uploadDateText = it.uploadDateText,
                        lastPositionMs = it.lastPositionMs,
                        watchedAt = it.watchedAt
                    )
                }
            )
            db.watchLaterDao().upsertAll(
                data.watchLater.map {
                    WatchLaterEntity(
                        videoId = it.videoId,
                        title = it.title,
                        channelName = it.channelName,
                        channelUrl = it.channelUrl,
                        thumbnailUrl = it.thumbnailUrl,
                        durationSeconds = it.durationSeconds,
                        viewCount = it.viewCount,
                        uploadDateText = it.uploadDateText,
                        addedAt = it.addedAt
                    )
                }
            )
            data.playlists.forEach { playlist ->
                val newId = db.playlistDao().insertPlaylist(
                    PlaylistEntity(name = playlist.name, createdAt = playlist.createdAt)
                )
                db.playlistDao().insertItems(
                    playlist.videos.map {
                        PlaylistItemEntity(
                            playlistId = newId,
                            videoId = it.videoId,
                            title = it.title,
                            channelName = it.channelName,
                            channelUrl = it.channelUrl,
                            thumbnailUrl = it.thumbnailUrl,
                            durationSeconds = it.durationSeconds,
                            viewCount = it.viewCount,
                            uploadDateText = it.uploadDateText,
                            addedAt = it.addedAt
                        )
                    }
                )
            }
            "Restored ${data.subscriptions.size} subscriptions, ${data.watchHistory.size} history items, ${data.watchLater.size} watch later, and ${data.playlists.size} playlists."
        }
    }

    suspend fun exportPlaylistsToCsv(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val sb = StringBuilder()
            sb.appendLine("playlist_name,video_id,title,channel_name,channel_url,duration_seconds")
            db.playlistDao().getAllPlaylists().forEach { playlist ->
                db.playlistDao().getItems(playlist.id).forEach { item ->
                    sb.append(csvEscape(playlist.name)).append(',')
                        .append(csvEscape(item.videoId)).append(',')
                        .append(csvEscape(item.title)).append(',')
                        .append(csvEscape(item.channelName)).append(',')
                        .append(csvEscape(item.channelUrl)).append(',')
                        .append(item.durationSeconds)
                        .appendLine()
                }
            }
            sb.toString()
        }
    }

    suspend fun importPlaylistsCsv(rawCsv: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleaned = rawCsv.removePrefix("\uFEFF")
            val lines = cleaned.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
            if (lines.size <= 1) return@runCatching "Imported 0 videos, skipped 0 duplicates, 0 invalid."
            val existingByName = db.playlistDao().getAllPlaylists().associateBy { it.name.lowercase() }.toMutableMap()
            val existingVideoIds = mutableMapOf<Long, MutableSet<String>>()
            var imported = 0
            var duplicates = 0
            var invalid = 0

            lines.drop(1).forEach { line ->
                val cols = parseCsvLine(line)
                if (cols.size < 3 || cols[1].length != 11) {
                    invalid++
                    return@forEach
                }
                val pName = cols[0].ifBlank { "Imported Playlist" }
                val videoId = cols[1]
                val title = cols[2].ifBlank { "YouTube Video" }
                val channel = cols.getOrNull(3).orEmpty().ifBlank { "YouTube" }
                val channelUrl = cols.getOrNull(4).orEmpty()
                val duration = cols.getOrNull(5)?.toLongOrNull() ?: 0L

                val pEntity = existingByName.getOrPut(pName.lowercase()) {
                    val newId = db.playlistDao().insertPlaylist(PlaylistEntity(name = pName))
                    PlaylistEntity(id = newId, name = pName)
                }
                val seen = existingVideoIds.getOrPut(pEntity.id) {
                    db.playlistDao().getItems(pEntity.id).map { it.videoId }.toMutableSet()
                }
                if (!seen.add(videoId)) {
                    duplicates++
                    return@forEach
                }
                db.playlistDao().insertItem(
                    PlaylistItemEntity(
                        playlistId = pEntity.id,
                        videoId = videoId,
                        title = title,
                        channelName = channel,
                        channelUrl = channelUrl,
                        thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                        durationSeconds = duration,
                        viewCount = 0L,
                        uploadDateText = ""
                    )
                )
                imported++
            }
            "Imported $imported videos, skipped $duplicates duplicates, $invalid invalid."
        }
    }

    
    /**
     * Auto-detects YouTube Takeout subscriptions.csv, watch-history.json,
     * playlists.csv, or LumaTube backup JSON on Dispatchers.IO (UTF-8 BOM safe).
     */
    suspend fun autoDetectAndImport(rawContent: String): Result<String> = withContext(Dispatchers.IO) {
        val cleaned = rawContent.removePrefix("\uFEFF").trim()
        when {
            cleaned.startsWith("{") && cleaned.contains("\"subscriptions\"") -> importFromJson(cleaned)
            cleaned.startsWith("[") && cleaned.contains("titleUrl") -> importTakeoutWatchHistoryJson(cleaned)
            cleaned.lineSequence().firstOrNull()?.contains("Channel Id", ignoreCase = true) == true ||
                cleaned.lineSequence().firstOrNull()?.contains("Channel URL", ignoreCase = true) == true ->
                importSubscriptionsCsv(cleaned)
            cleaned.lineSequence().firstOrNull()?.contains("playlist_name", ignoreCase = true) == true ||
                cleaned.lineSequence().firstOrNull()?.contains("Video ID", ignoreCase = true) == true ->
                importPlaylistsCsv(cleaned)
            else -> Result.failure(
                IllegalArgumentException("Unrecognized format. Pick subscriptions.csv, watch-history.json, playlists.csv, or LumaTube JSON.")
            )
        }
    }

    suspend fun importTakeoutWatchHistoryJson(rawJson: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val arr = json.parseToJsonElement(rawJson.removePrefix("\uFEFF").trim())
            if (arr !is kotlinx.serialization.json.JsonArray) {
                throw IllegalArgumentException("Expected a JSON array from Takeout watch-history.json")
            }
            var imported = 0
            val entities = mutableListOf<WatchHistoryEntity>()
            val seen = mutableSetOf<String>()
            arr.forEach { elem ->
                val obj = elem as? kotlinx.serialization.json.JsonObject ?: return@forEach
                val url = (obj["titleUrl"] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: return@forEach
                val videoId = Regex("""[?&]v=([A-Za-z0-9_-]{11})""").find(url)?.groupValues?.get(1) ?: return@forEach
                if (!seen.add(videoId)) return@forEach
                val rawTitle = (obj["title"] as? kotlinx.serialization.json.JsonPrimitive)?.content.orEmpty()
                val title = rawTitle.removePrefix("Watched ").ifBlank { "YouTube Video" }
                val sub = (obj["subtitles"] as? kotlinx.serialization.json.JsonArray)?.firstOrNull() as? kotlinx.serialization.json.JsonObject
                val channelName = (sub?.get("name") as? kotlinx.serialization.json.JsonPrimitive)?.content ?: "YouTube"
                val channelUrl = (sub?.get("url") as? kotlinx.serialization.json.JsonPrimitive)?.content.orEmpty()
                entities.add(
                    WatchHistoryEntity(
                        videoId = videoId,
                        title = title,
                        channelName = channelName,
                        channelUrl = channelUrl,
                        thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                        durationSeconds = 0L,
                        viewCount = 0L,
                        uploadDateText = "",
                        lastPositionMs = 0L,
                        watchedAt = System.currentTimeMillis() - (imported * 1000L)
                    )
                )
                imported++
            }
            if (entities.isNotEmpty()) {
                db.watchHistoryDao().upsertAll(entities)
            }
            "Imported $imported videos from YouTube Takeout watch history!"
        }
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(',') || escaped.contains('"') || escaped.contains('\n')) "\"$escaped\"" else escaped
    }

    private fun parseCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (inQuotes) {
                if (c == '"' && i + 1 < line.length && line[i + 1] == '"') {
                    cur.append('"')
                    i++
                } else if (c == '"') {
                    inQuotes = false
                } else {
                    cur.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        out.add(cur.toString().trim())
                        cur.setLength(0)
                    }
                    else -> cur.append(c)
                }
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }
}
