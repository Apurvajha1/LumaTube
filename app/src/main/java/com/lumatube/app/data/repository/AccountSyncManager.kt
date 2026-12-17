package com.lumatube.app.data.repository

import com.lumatube.app.data.local.AccountStore
import com.lumatube.app.data.remote.YouTubeAccountFeedApi
import com.lumatube.app.data.remote.YouTubeAuthExpiredException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class AccountSyncManager(
    private val accountStore: AccountStore,
    private val accountFeedApi: YouTubeAccountFeedApi,
    private val libraryRepository: LibraryRepository
) {
    suspend fun syncAll(): Result<String> = withContext(Dispatchers.IO) {
        if (accountStore.cachedCookie.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not signed in."))
        }
        accountStore.isSyncingNow = true
        try {
            var historyCount = 0
            var subsCount = 0
            var watchLaterCount = 0
            var likedCount = 0
            var authExpired = false

            accountFeedApi.fetchWatchHistory()
                .onSuccess { items ->
                    items.forEach { video ->
                        libraryRepository.recordWatchHistory(video)
                    }
                    historyCount = items.size
                }
                .onFailure { if (it is YouTubeAuthExpiredException) authExpired = true }

            accountFeedApi.fetchSubscriptionsFeed()
                .onSuccess { items ->
                    val channels = items.filter { it.channelUrl.isNotBlank() }.distinctBy { it.channelUrl }
                    channels.forEach { v ->
                        val id = v.channelUrl.substringAfterLast("/").ifBlank { v.channelName }
                        libraryRepository.toggleSubscription(
                            channelId = id,
                            channelName = v.channelName,
                            channelUrl = v.channelUrl,
                            avatarUrl = v.channelAvatarUrl.orEmpty(),
                            currentlySubscribed = false
                        )
                    }
                    subsCount = channels.size
                }
                .onFailure { if (it is YouTubeAuthExpiredException) authExpired = true }

            accountFeedApi.fetchWatchLater()
                .onSuccess { items ->
                    items.forEach { video ->
                        libraryRepository.toggleWatchLater(video, currentlySaved = false)
                    }
                    watchLaterCount = items.size
                }
                .onFailure { if (it is YouTubeAuthExpiredException) authExpired = true }

            accountFeedApi.fetchLikedVideos()
                .onSuccess { items ->
                    if (items.isNotEmpty()) {
                        val existing = libraryRepository.playlists.first()
                            .firstOrNull { it.name.equals("Liked Videos", ignoreCase = true) }
                        val playlistId = existing?.id ?: libraryRepository.createPlaylist("Liked Videos")
                        items.forEach { video ->
                            libraryRepository.addToPlaylist(playlistId, video)
                        }
                        likedCount = items.size
                    }
                }
                .onFailure { if (it is YouTubeAuthExpiredException) authExpired = true }

            val summary = if (authExpired) {
                "Session expired — please sign in again."
            } else {
                "Synced $historyCount history • $subsCount channels • $watchLaterCount Watch Later • $likedCount liked"
            }
            accountStore.updateSyncResult(summary = summary, authExpired = authExpired)
            if (authExpired) Result.failure(YouTubeAuthExpiredException(summary)) else Result.success(summary)
        } finally {
            accountStore.isSyncingNow = false
        }
    }
}
