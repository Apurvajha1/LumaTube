package com.lumatube.app.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class AmbientSwatch(
    val vibrant: Color,
    val mutedDark: Color
) {
    companion object {
        val Default = AmbientSwatch(
            vibrant = LumaPink.copy(alpha = 0.28f),
            mutedDark = Color(0xFF0A0A10)
        )
    }
}

/**
 * Extracts dual-tone ambient glow swatches from active video thumbnails
 * on Dispatchers.Default and caches them in an LRU cache keyed by videoId.
 * Zero extra Palette artifact required.
 */
object AmbientPaletteEngine {
    private val cache = LruCache<String, AmbientSwatch>(64)

    fun getCached(videoId: String): AmbientSwatch? = cache.get(videoId)

    suspend fun extract(
        context: Context,
        videoId: String,
        thumbnailUrl: String
    ): AmbientSwatch {
        cache.get(videoId)?.let { return it }
        if (videoId.isBlank() || thumbnailUrl.isBlank()) return AmbientSwatch.Default

        return withContext(Dispatchers.Default) {
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(thumbnailUrl)
                    .size(48, 27)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(req)
                val bmp = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                    ?: return@withContext AmbientSwatch.Default
                val swatch = computeSwatch(bmp)
                cache.put(videoId, swatch)
                swatch
            }.getOrElse {
                AmbientSwatch.Default
            }
        }
    }

    private fun computeSwatch(bitmap: Bitmap): AmbientSwatch {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return AmbientSwatch.Default

        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        var bestR = 255
        var bestG = 46
        var bestB = 99
        var bestSat = -1f
        val hsv = FloatArray(3)

        val stepX = (w / 12).coerceAtLeast(1)
        val stepY = (h / 8).coerceAtLeast(1)
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val px = bitmap.getPixel(x, y)
                val r = android.graphics.Color.red(px)
                val g = android.graphics.Color.green(px)
                val b = android.graphics.Color.blue(px)
                rSum += r
                gSum += g
                bSum += b
                count++
                android.graphics.Color.RGBToHSV(r, g, b, hsv)
                val score = hsv[1] * (0.4f + hsv[2])
                if (hsv[2] > 0.22f && score > bestSat) {
                    bestSat = score
                    bestR = r
                    bestG = g
                    bestB = b
                }
                x += stepX
            }
            y += stepY
        }

        val avgR = if (count > 0) (rSum / count).toInt() else 16
        val avgG = if (count > 0) (gSum / count).toInt() else 16
        val avgB = if (count > 0) (bSum / count).toInt() else 22

        return AmbientSwatch(
            vibrant = Color(bestR, bestG, bestB, alpha = 82),
            mutedDark = Color((avgR * 0.25f).toInt(), (avgG * 0.25f).toInt(), (avgB * 0.28f).toInt(), alpha = 255)
        )
    }
}
