package com.lumatube.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Fetches community dislike counts from Return YouTube Dislike (RYD).
 * Cached in-memory with a short timeout and silent fallback so playback is never blocked.
 */
class ReturnYouTubeDislikeApi(
    okHttpClient: OkHttpClient,
    private val json: Json
) {
    private val client: OkHttpClient = okHttpClient.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    private val cache = ConcurrentHashMap<String, Long>()

    suspend fun getDislikeCount(videoId: String): Long? = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext null
        cache[videoId]?.let { return@withContext it }

        runCatching {
            val request = Request.Builder()
                .url("https://returnyoutubedislikeapi.com/votes?videoId=$videoId")
                .get()
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val root = json.parseToJsonElement(body).jsonObject
                val dislikes = root["dislikes"]?.jsonPrimitive?.longOrNull ?: return@use null
                if (dislikes >= 0L) {
                    cache[videoId] = dislikes
                    dislikes
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
