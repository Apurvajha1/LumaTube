package com.lumatube.app.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

@Immutable
data class LumaColorTokens(
    val canvas: Color,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val surfaceHigh: Color,
    val hairlineTop: Color,
    val hairlineBottom: Color,
    val glassOverlay: Color
)

object LumaTokens {
    val Amoled = LumaColorTokens(
        canvas = Color(0xFF000000),
        surfaceLow = Color(0xFF0D0D11),
        surfaceContainer = Color(0xFF14141A),
        surfaceHigh = Color(0xFF1E1E26),
        hairlineTop = Color.White.copy(alpha = 0.12f),
        hairlineBottom = Color.White.copy(alpha = 0.03f),
        glassOverlay = Color(0xFF121216).copy(alpha = 0.72f)
    )

    val Obsidian = LumaColorTokens(
        canvas = Color(0xFF09090B),
        surfaceLow = Color(0xFF121216),
        surfaceContainer = Color(0xFF1A1A20),
        surfaceHigh = Color(0xFF24242C),
        hairlineTop = Color.White.copy(alpha = 0.13f),
        hairlineBottom = Color.White.copy(alpha = 0.04f),
        glassOverlay = Color(0xFF18181E).copy(alpha = 0.76f)
    )

    val PureLight = LumaColorTokens(
        canvas = Color(0xFFF7F7FA),
        surfaceLow = Color(0xFFEFEFF4),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFF2F2F7),
        hairlineTop = Color.Black.copy(alpha = 0.10f),
        hairlineBottom = Color.Black.copy(alpha = 0.04f),
        glassOverlay = Color.White.copy(alpha = 0.82f)
    )
}

val LocalLumaTokens = staticCompositionLocalOf { LumaTokens.Amoled }
val LocalLumaCardCornerRadius = staticCompositionLocalOf { 16.dp }

/**
 * Applies a top-lit specular glass surface with translucent fill,
 * 1.dp vertical gradient border, and optional API 31+ hardware blur.
 */
fun Modifier.lumaGlass(
    shape: Shape,
    tokens: LumaColorTokens = LumaTokens.Amoled,
    highVisualEffects: Boolean = false
): Modifier {
    val borderBrush = Brush.verticalGradient(
        colors = listOf(tokens.hairlineTop, tokens.hairlineBottom)
    )
    val base = this
        .clip(shape)
        .background(tokens.glassOverlay, shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
    return if (highVisualEffects && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        base.blur(radius = 16.dp)
    } else {
        base
    }
}

/**
 * Enables tabular numerals (tnum) so timers, counts, and durations
 * never horizontally jitter during playback updates.
 */
fun TextStyle.tabular(): TextStyle = this.copy(fontFeatureSettings = "tnum")
