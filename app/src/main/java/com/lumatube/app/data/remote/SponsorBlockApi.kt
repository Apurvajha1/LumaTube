package com.lumatube.app.data.remote

import com.lumatube.app.data.model.SponsorSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Serializable
private data class SponsorBlockResponseItem(
    val category: String = "",
    val actionType: String = "skip",
    val segment: List<Double> = emptyList(),
    val UUID: String = ""
)

class SponsorBlockApi(
    private val client: OkHttpClient,
    private val json: Json
) {
    suspend fun getSegments(
        videoId: String,
        categories: Set<String>
    ): List<SponsorSegment> = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || categories.isEmpty()) return@withContext emptyList()
        runCatching {
            val categoriesJson = categories.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }
            val url = "https://sponsor.ajay.app/api/skipSegments".toHttpUrl().newBuilder()
                .addQueryParameter("videoID", videoId)
                .addEncodedQueryParameter(
                    "categories",
                    URLEncoder.encode(categoriesJson, StandardCharsets.UTF_8.name())
                )
                .build()

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val items = json.decodeFromString<List<SponsorBlockResponseItem>>(body)
                items.mapNotNull { item ->
                    if (item.segment.size < 2) return@mapNotNull null
                    val startMs = (item.segment[0] * 1000.0).toLong().coerceAtLeast(0L)
                    val endMs = (item.segment[1] * 1000.0).toLong().coerceAtLeast(startMs)
                    SponsorSegment(
                        uuid = item.UUID.ifBlank { "${item.category}_${startMs}_$endMs" },
                        startMs = startMs,
                        endMs = endMs,
                        category = item.category,
                        actionType = item.actionType
                    )
                }.sortedBy { it.startMs }
            }
        }.getOrDefault(emptyList())
    }
}
