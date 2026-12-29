package com.lumatube.app.core.media

import android.graphics.Color
import android.graphics.Typeface
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.CaptionStyleCompat

/**
 * One-tap Subtitle / CC styling presets applied directly to Media3 SubtitleView.
 */
enum class SubtitlePreset(
    val label: String,
    val foregroundColor: Int,
    val backgroundColor: Int,
    val windowColor: Int,
    val edgeType: Int,
    val edgeColor: Int,
    val fontSizeSp: Float
) {
    CLASSIC_WHITE(
        label = "Classic White",
        foregroundColor = Color.WHITE,
        backgroundColor = Color.TRANSPARENT,
        windowColor = Color.TRANSPARENT,
        edgeType = CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
        edgeColor = Color.BLACK,
        fontSizeSp = 18f
    ),
    YOUTUBE_DARK_PILL(
        label = "YouTube Dark Pill",
        foregroundColor = Color.WHITE,
        backgroundColor = Color.argb(190, 8, 8, 12),
        windowColor = Color.TRANSPARENT,
        edgeType = CaptionStyleCompat.EDGE_TYPE_NONE,
        edgeColor = Color.TRANSPARENT,
        fontSizeSp = 17f
    ),
    YELLOW_CINEMA(
        label = "Yellow Cinema",
        foregroundColor = Color.rgb(255, 224, 71),
        backgroundColor = Color.TRANSPARENT,
        windowColor = Color.TRANSPARENT,
        edgeType = CaptionStyleCompat.EDGE_TYPE_OUTLINE,
        edgeColor = Color.BLACK,
        fontSizeSp = 19f
    ),
    HIGH_CONTRAST_AMOLED(
        label = "High-Contrast AMOLED",
        foregroundColor = Color.WHITE,
        backgroundColor = Color.BLACK,
        windowColor = Color.BLACK,
        edgeType = CaptionStyleCompat.EDGE_TYPE_OUTLINE,
        edgeColor = Color.rgb(40, 40, 48),
        fontSizeSp = 20f
    ),
    MINIMAL_TRANSPARENT(
        label = "Minimal Transparent",
        foregroundColor = Color.argb(235, 245, 245, 250),
        backgroundColor = Color.argb(90, 0, 0, 0),
        windowColor = Color.TRANSPARENT,
        edgeType = CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
        edgeColor = Color.argb(180, 0, 0, 0),
        fontSizeSp = 16f
    );

    @OptIn(UnstableApi::class)
    fun toCaptionStyle(): CaptionStyleCompat = CaptionStyleCompat(
        foregroundColor,
        backgroundColor,
        windowColor,
        edgeType,
        edgeColor,
        Typeface.DEFAULT_BOLD
    )
}
