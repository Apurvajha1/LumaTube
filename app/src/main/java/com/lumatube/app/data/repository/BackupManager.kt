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
            val lines = rawCsv.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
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
            val data = json.decodeFromString<BackupData>(rawJson)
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
}
