package com.lumatube.app.data.repository

import com.lumatube.app.data.local.AccountStore
import com.lumatube.app.data.remote.YouTubeAccountFeedApi
import com.lumatube.app.data.remote.YouTubeAuthExpiredException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Parallelized YouTube account sync manager.
 * Fetches profile, watch history, subscriptions, Watch Later, and Liked Videos concurrently.
 */
class AccountSyncManager(
    private val accountStore: AccountStore,
    private val accountFeedApi: YouTubeAccountFeedApi,
    private val libraryRepository: LibraryRepository
) {
    suspend fun syncAll(): Result<String> = withContext(Dispatchers.IO) {
        if (accountStore.cachedCookie.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not signed in."))
        }
        accountStore.setSyncing(true)
        try {
            var historyCount = 0
            var subsCount = 0
            var watchLaterCount = 0
            var likedCount = 0
            var authExpired = false
            val errors = mutableListOf<String>()

            coroutineScope {
                val profileDef = async { accountFeedApi.fetchAccountProfile() }
                val historyDef = async { accountFeedApi.fetchWatchHistory() }
                val subsDef = async { accountFeedApi.fetchSubscriptionsFeed() }
                val wlDef = async { accountFeedApi.fetchWatchLater() }
                val likedDef = async { accountFeedApi.fetchLikedVideos() }

                profileDef.await()
                    .onSuccess { profile ->
                        accountStore.updateProfile(profile.displayName, profile.handle, profile.avatarUrl)
                    }
                    .onFailure { err ->
                        if (err is YouTubeAuthExpiredException) authExpired = true
                    }

                historyDef.await()
                    .onSuccess { items ->
                        items.forEach { video -> libraryRepository.recordWatchHistory(video) }
                        historyCount = items.size
                    }
                    .onFailure { err ->
                        if (err is YouTubeAuthExpiredException) authExpired = true
                        errors.add("History: ${err.message ?: "failed"}")
                    }

                subsDef.await()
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
                    .onFailure { err ->
                        if (err is YouTubeAuthExpiredException) authExpired = true
                        errors.add("Subscriptions: ${err.message ?: "failed"}")
                    }

                wlDef.await()
                    .onSuccess { items ->
                        items.forEach { video -> libraryRepository.toggleWatchLater(video, currentlySaved = false) }
                        watchLaterCount = items.size
                    }
                    .onFailure { err ->
                        if (err is YouTubeAuthExpiredException) authExpired = true
                        errors.add("Watch Later: ${err.message ?: "failed"}")
                    }

                likedDef.await()
                    .onSuccess { items ->
                        if (items.isNotEmpty()) {
                            val existing = libraryRepository.playlists.first()
                                .firstOrNull { it.name.equals("Liked Videos", ignoreCase = true) }
                            val playlistId = existing?.id ?: libraryRepository.createPlaylist("Liked Videos")
                            items.forEach { video -> libraryRepository.addToPlaylist(playlistId, video) }
                            likedCount = items.size
                        }
                    }
                    .onFailure { err ->
                        if (err is YouTubeAuthExpiredException) authExpired = true
                        errors.add("Liked: ${err.message ?: "failed"}")
                    }
            }

            val summary = when {
                authExpired -> "Session expired — tap Re-login to refresh cookies."
                errors.isNotEmpty() && (historyCount + subsCount + watchLaterCount + likedCount == 0) ->
                    errors.first()
                else -> buildString {
                    append("Synced $historyCount history • $subsCount channels • $watchLaterCount Watch Later • $likedCount liked")
                    if (errors.isNotEmpty()) append(" (${errors.size} partial errors)")
                }
            }
            accountStore.updateSyncResult(summary = summary, authExpired = authExpired)
            if (authExpired) Result.failure(YouTubeAuthExpiredException(summary)) else Result.success(summary)
        } finally {
            accountStore.setSyncing(false)
        }
    }
}
