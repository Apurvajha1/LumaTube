package com.lumatube.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class DeArrowBranding(
    val title: String? = null,
    val thumbnailUrl: String? = null
)

/**
 * Fetches community-submitted clean titles & thumbnails from DeArrow (sponsor.ajay.app).
 * Cached in-memory with a short timeout and silent fallback.
 */
class DeArrowApi(
    okHttpClient: OkHttpClient,
    private val json: Json
) {
    private val client: OkHttpClient = okHttpClient.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    private val cache = ConcurrentHashMap<String, DeArrowBranding>()

    suspend fun getBranding(videoId: String): DeArrowBranding? = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext null
        cache[videoId]?.let { return@withContext it }

        runCatching {
            val request = Request.Builder()
                .url("https://sponsor.ajay.app/api/branding?videoID=$videoId")
                .get()
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val root = json.parseToJsonElement(body).jsonObject
                val title = root["titles"]?.jsonArray
                    ?.firstOrNull()?.jsonObject
                    ?.get("title")?.jsonPrimitive?.content
                    ?.replace(">", "")
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                val hasThumb = root["thumbnails"]?.jsonArray?.isNotEmpty() == true
                val thumbUrl = if (hasThumb) {
                    "https://dearrow-thumb.ajay.app/api/v1/getThumbnail?videoID=$videoId"
                } else {
                    null
                }
                val branding = DeArrowBranding(title = title, thumbnailUrl = thumbUrl)
                cache[videoId] = branding
                branding
            }
        }.getOrNull()
    }
}
