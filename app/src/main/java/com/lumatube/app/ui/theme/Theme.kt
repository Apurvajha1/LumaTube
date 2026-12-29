package com.lumatube.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.lumatube.app.data.model.ThemeMode

private fun buildDarkPalette(
    primary: Color,
    background: Color,
    onSurfaceVariant: Color = Color(0xFFB4B8C4)
): ColorScheme {
    val surfaceLow = lerp(background, Color.White, 0.04f)
    val surface = lerp(background, Color.White, 0.075f)
    val surfaceHigh = lerp(background, Color.White, 0.11f)
    val surfaceHighest = lerp(background, Color.White, 0.16f)
    val outline = lerp(background, Color.White, 0.22f)
    val primaryContainer = lerp(background, primary, 0.28f)
    return darkColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = Color.White,
        secondary = LumaOrange,
        background = background,
        onBackground = LumaTextPrimary,
        surface = background,
        onSurface = LumaTextPrimary,
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLowest = background,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        outline = outline,
        outlineVariant = outline.copy(alpha = 0.55f)
    )
}

private fun buildLightPalette(primary: Color, background: Color): ColorScheme {
    val surfaceLow = lerp(background, Color.Black, 0.025f)
    val surface = lerp(background, Color.Black, 0.05f)
    val surfaceHigh = lerp(background, Color.Black, 0.08f)
    val surfaceHighest = lerp(background, Color.Black, 0.12f)
    val outline = lerp(background, Color.Black, 0.20f)
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = lerp(Color.White, primary, 0.18f),
        onPrimaryContainer = Color(0xFF14161B),
        background = background,
        onBackground = Color(0xFF14161B),
        surface = Color.White,
        onSurface = Color(0xFF14161B),
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = Color(0xFF535866),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        outline = outline,
        outlineVariant = outline.copy(alpha = 0.45f)
    )
}

private val OledScheme = buildDarkPalette(LumaPink, Color(0xFF000000), LumaTextMuted).copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF000000),
    surfaceContainer = Color(0xFF000000),
    surfaceContainerHigh = Color(0xFF000000),
    surfaceContainerHighest = Color(0xFF000000),
    outlineVariant = Color.White.copy(alpha = 0.25f)
)
private val MidnightScheme = buildDarkPalette(Color(0xFF4DA3FF), Color(0xFF0A0F1E), Color(0xFFAAB8D6))
private val EmeraldScheme = buildDarkPalette(Color(0xFF34D399), Color(0xFF07140E), Color(0xFFA8C9BA))
private val AmethystScheme = buildDarkPalette(Color(0xFFA78BFA), Color(0xFF110B1C), Color(0xFFC1B4DC))
private val SakuraScheme = buildDarkPalette(Color(0xFFF472B6), Color(0xFF180D14), Color(0xFFD8B8CB))
private val SunsetScheme = buildDarkPalette(Color(0xFFFB923C), Color(0xFF18100A), Color(0xFFD9C0AC))
private val LumaLightColorScheme = buildLightPalette(Color(0xFFE11D48), Color(0xFFFAFAFC))

@Composable
fun LumaTubeTheme(
    themeMode: ThemeMode = ThemeMode.OLED_DARK,
    dynamicColor: Boolean = false,
    customAccentHex: Long = 0xFF22D3EE,
    customBgHex: Long = 0xFF0B0E14,
    customIsDark: Boolean = true,
    fontScale: Float = 1.0f,
    cornerRadiusDp: Int = 16,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.CUSTOM -> customIsDark
        else -> true
    }

    val context = LocalContext.current
    val targetScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && themeMode != ThemeMode.CUSTOM -> {
            val dyn = if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (themeMode == ThemeMode.OLED_DARK) {
                dyn.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceContainerLowest = Color.Black
                )
            } else dyn
        }
        themeMode == ThemeMode.CUSTOM -> {
            if (customIsDark) buildDarkPalette(Color(customAccentHex), Color(customBgHex))
            else buildLightPalette(Color(customAccentHex), Color(customBgHex))
        }
        themeMode == ThemeMode.MIDNIGHT -> MidnightScheme
        themeMode == ThemeMode.EMERALD -> EmeraldScheme
        themeMode == ThemeMode.AMETHYST -> AmethystScheme
        themeMode == ThemeMode.SAKURA -> SakuraScheme
        themeMode == ThemeMode.SUNSET -> SunsetScheme
        themeMode == ThemeMode.LIGHT -> LumaLightColorScheme
        themeMode == ThemeMode.SYSTEM -> if (systemDark) OledScheme else LumaLightColorScheme
        else -> OledScheme
    }

    val animSpec = tween<Color>(durationMillis = 320)
    val animatedScheme = targetScheme.copy(
        primary = animateColorAsState(targetScheme.primary, animSpec, label = "primary").value,
        primaryContainer = animateColorAsState(targetScheme.primaryContainer, animSpec, label = "primaryContainer").value,
        background = animateColorAsState(targetScheme.background, animSpec, label = "background").value,
        onBackground = animateColorAsState(targetScheme.onBackground, animSpec, label = "onBackground").value,
        surface = animateColorAsState(targetScheme.surface, animSpec, label = "surface").value,
        onSurface = animateColorAsState(targetScheme.onSurface, animSpec, label = "onSurface").value,
        surfaceContainerLow = animateColorAsState(targetScheme.surfaceContainerLow, animSpec, label = "sLow").value,
        surfaceContainer = animateColorAsState(targetScheme.surfaceContainer, animSpec, label = "s").value,
        surfaceContainerHigh = animateColorAsState(targetScheme.surfaceContainerHigh, animSpec, label = "sHigh").value
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    val lumaTokens = when {
        !useDark -> LumaTokens.PureLight
        themeMode == ThemeMode.OLED_DARK -> LumaTokens.Amoled
        else -> LumaTokens.Obsidian
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * fontScale.coerceIn(0.85f, 1.3f)
    )
    CompositionLocalProvider(
        LocalLumaTokens provides lumaTokens,
        LocalLumaCardCornerRadius provides cornerRadiusDp.coerceIn(6, 28).dp,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = LumaTypography,
            content = content
        )
    }
}
