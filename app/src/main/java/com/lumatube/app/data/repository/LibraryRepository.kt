package com.lumatube.app.data.repository

import com.lumatube.app.data.local.LumaTubeDatabase
import com.lumatube.app.data.local.PlaylistEntity
import com.lumatube.app.data.local.PlaylistItemEntity
import com.lumatube.app.data.local.SearchHistoryEntity
import com.lumatube.app.data.local.SubscriptionEntity
import com.lumatube.app.data.local.WatchHistoryEntity
import com.lumatube.app.data.local.WatchLaterEntity
import com.lumatube.app.data.model.VideoItem
import kotlinx.coroutines.flow.Flow

class LibraryRepository(private val db: LumaTubeDatabase) {

    val subscriptions: Flow<List<SubscriptionEntity>> = db.subscriptionDao().observeAll()
    val watchHistory: Flow<List<WatchHistoryEntity>> = db.watchHistoryDao().observeAll()
    val watchLater: Flow<List<WatchLaterEntity>> = db.watchLaterDao().observeAll()
    val playlists: Flow<List<PlaylistEntity>> = db.playlistDao().observePlaylists()
    val allPlaylistItems: Flow<List<PlaylistItemEntity>> = db.playlistDao().observeAllItems()
    val searchHistory: Flow<List<SearchHistoryEntity>> = db.searchHistoryDao().observeRecent()

    fun observeIsSubscribed(channelId: String, channelUrl: String): Flow<Boolean> =
        db.subscriptionDao().observeIsSubscribed(channelId, channelUrl)

    fun observeIsWatchLater(videoId: String): Flow<Boolean> =
        db.watchLaterDao().observeContains(videoId)

    fun observePlaylistItems(playlistId: Long): Flow<List<PlaylistItemEntity>> =
        db.playlistDao().observeItems(playlistId)

    suspend fun toggleSubscription(
        channelId: String,
        channelName: String,
        channelUrl: String,
        avatarUrl: String,
        currentlySubscribed: Boolean
    ) {
        if (currentlySubscribed) {
            db.subscriptionDao().delete(channelId, channelUrl)
        } else {
            db.subscriptionDao().upsert(
                SubscriptionEntity(
                    channelId = channelId.ifBlank { channelUrl },
                    channelName = channelName,
                    channelUrl = channelUrl,
                    avatarUrl = avatarUrl
                )
            )
        }
    }

    suspend fun recordWatchHistory(video: VideoItem, positionMs: Long = 0L) {
        val existingPos = if (positionMs <= 0L) {
            db.watchHistoryDao().getLastPositionMs(video.id) ?: 0L
        } else {
            positionMs
        }
        db.watchHistoryDao().upsert(
            WatchHistoryEntity(
                videoId = video.id,
                title = video.title,
                channelName = video.channelName,
                channelUrl = video.channelUrl,
                thumbnailUrl = video.thumbnailUrl,
                durationSeconds = video.durationSeconds,
                viewCount = video.viewCount,
                uploadDateText = video.uploadDateText,
                lastPositionMs = existingPos,
                watchedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateWatchPosition(videoId: String, positionMs: Long) {
        db.watchHistoryDao().updatePosition(videoId, positionMs.coerceAtLeast(0L))
    }

    suspend fun getResumePositionMs(videoId: String): Long =
        db.watchHistoryDao().getLastPositionMs(videoId) ?: 0L

    suspend fun removeFromHistory(videoId: String) = db.watchHistoryDao().delete(videoId)
    suspend fun clearHistory() = db.watchHistoryDao().clearAll()

    suspend fun toggleWatchLater(video: VideoItem, currentlySaved: Boolean) {
        if (currentlySaved) {
            db.watchLaterDao().delete(video.id)
        } else {
            db.watchLaterDao().upsert(
                WatchLaterEntity(
                    videoId = video.id,
                    title = video.title,
                    channelName = video.channelName,
                    channelUrl = video.channelUrl,
                    thumbnailUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    viewCount = video.viewCount,
                    uploadDateText = video.uploadDateText
                )
            )
        }
    }

    suspend fun createPlaylist(name: String): Long =
        db.playlistDao().insertPlaylist(PlaylistEntity(name = name.trim()))

    suspend fun deletePlaylist(playlistId: Long) =
        db.playlistDao().deletePlaylist(playlistId)

    suspend fun addToPlaylist(playlistId: Long, video: VideoItem) {
        db.playlistDao().insertItem(
            PlaylistItemEntity(
                playlistId = playlistId,
                videoId = video.id,
                title = video.title,
                channelName = video.channelName,
                channelUrl = video.channelUrl,
                thumbnailUrl = video.thumbnailUrl,
                durationSeconds = video.durationSeconds,
                viewCount = video.viewCount,
                uploadDateText = video.uploadDateText
            )
        )
    }

    suspend fun removeFromPlaylist(playlistId: Long, videoId: String) =
        db.playlistDao().deleteItem(playlistId, videoId)

    suspend fun addSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            db.searchHistoryDao().upsert(SearchHistoryEntity(query = trimmed))
        }
    }

    suspend fun deleteSearchQuery(query: String) = db.searchHistoryDao().delete(query)
    suspend fun clearSearchHistory() = db.searchHistoryDao().clearAll()

    suspend fun importHistory(items: List<WatchHistoryEntity>) {
        if (items.isNotEmpty()) db.watchHistoryDao().upsertAll(items)
    }

    suspend fun importSubscriptions(items: List<SubscriptionEntity>) {
        if (items.isNotEmpty()) db.subscriptionDao().upsertAll(items)
    }

    suspend fun importWatchLater(items: List<WatchLaterEntity>) {
        if (items.isNotEmpty()) db.watchLaterDao().upsertAll(items)
    }

    suspend fun importLikedPlaylist(items: List<WatchHistoryEntity>) {
        if (items.isEmpty()) return
        val existing = db.playlistDao().getAllPlaylists().firstOrNull { it.name.equals("Liked Videos", ignoreCase = true) }
        val playlistId = existing?.id ?: db.playlistDao().insertPlaylist(PlaylistEntity(name = "Liked Videos"))
        val mapped = items.mapIndexed { idx, v ->
            PlaylistItemEntity(
                playlistId = playlistId,
                videoId = v.videoId,
                title = v.title,
                channelName = v.channelName,
                channelUrl = v.channelUrl,
                thumbnailUrl = v.thumbnailUrl,
                durationSeconds = v.durationSeconds,
                viewCount = v.viewCount,
                uploadDateText = v.uploadDateText,
                addedAt = System.currentTimeMillis() - idx * 1000L
            )
        }
        db.playlistDao().insertItems(mapped)
    }

    suspend fun importNamedPlaylist(name: String, items: List<WatchHistoryEntity>) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || items.isEmpty()) return
        val existing = db.playlistDao().getAllPlaylists().firstOrNull { it.name.equals(cleanName, ignoreCase = true) }
        val playlistId = existing?.id ?: db.playlistDao().insertPlaylist(PlaylistEntity(name = cleanName))
        val mapped = items.mapIndexed { idx, v ->
            PlaylistItemEntity(
                playlistId = playlistId,
                videoId = v.videoId,
                title = v.title,
                channelName = v.channelName,
                channelUrl = v.channelUrl,
                thumbnailUrl = v.thumbnailUrl,
                durationSeconds = v.durationSeconds,
                viewCount = v.viewCount,
                uploadDateText = v.uploadDateText,
                addedAt = System.currentTimeMillis() - idx * 1000L
            )
        }
        db.playlistDao().insertItems(mapped)
    }

    suspend fun getAllPlaylistsWithItems(): List<Pair<PlaylistEntity, List<PlaylistItemEntity>>> {
        return db.playlistDao().getAllPlaylists().map { pl ->
            pl to db.playlistDao().getItems(pl.id)
        }
    }
}
