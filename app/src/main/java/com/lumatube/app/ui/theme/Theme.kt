package com.lumatube.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.lumatube.app.data.model.ThemeMode

private val OledDarkColorScheme = darkColorScheme(
    primary = LumaRed,
    onPrimary = Color.White,
    primaryContainer = LumaRedContainerDark,
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFE5BDB8),
    background = OledBlack,
    onBackground = Color(0xFFF3F3F5),
    surface = OledBlack,
    onSurface = Color(0xFFF3F3F5),
    surfaceVariant = OledSurfaceContainerHigh,
    onSurfaceVariant = Color(0xFFB5B7C2),
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = OledSurface,
    surfaceContainer = OledSurfaceContainer,
    surfaceContainerHigh = OledSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF282830),
    outline = Color(0xFF343640),
    outlineVariant = Color(0xFF23242C)
)

private val LumaLightColorScheme = lightColorScheme(
    primary = LumaRedDark,
    onPrimary = Color.White,
    primaryContainer = LumaRedContainerLight,
    onPrimaryContainer = Color(0xFF410002),
    background = LightBackground,
    onBackground = Color(0xFF16181D),
    surface = LightSurface,
    onSurface = Color(0xFF16181D),
    surfaceVariant = LightSurfaceContainerHigh,
    onSurfaceVariant = Color(0xFF555966),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFDCDEE6),
    outline = Color(0xFFC8CCD6),
    outlineVariant = Color(0xFFE2E4EC)
)

@Composable
fun LumaTubeTheme(
    themeMode: ThemeMode = ThemeMode.OLED_DARK,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.OLED_DARK -> true
    }

    val context = LocalContext.current
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> OledDarkColorScheme
        else -> LumaLightColorScheme
    }

    val colorScheme = if (useDark && themeMode == ThemeMode.OLED_DARK) {
        baseScheme.copy(
            background = OledBlack,
            surface = OledBlack,
            surfaceContainerLowest = OledBlack,
            surfaceContainerLow = OledSurface,
            surfaceContainer = OledSurfaceContainer,
            surfaceContainerHigh = OledSurfaceContainerHigh
        )
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LumaTypography,
        content = content
    )
}
