package com.lumatube.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Luma Glass brand accents (matched to website/styles.css)
val LumaPink = Color(0xFFFF2E63)
val LumaOrange = Color(0xFFFF7B3D)
val LumaRed = Color(0xFFFF2E63)
val LumaRedDark = Color(0xFFD61F50)
val LumaRedContainerDark = Color(0xFF3E1020)
val LumaRedContainerLight = Color(0xFFFFD9E2)

val LumaGradientColors = listOf(LumaPink, LumaOrange)
val LumaGradientBrush = Brush.linearGradient(LumaGradientColors)

// Dark / AMOLED / Obsidian glass surfaces
val OledBlack = Color(0xFF000000)
val LumaObsidian = Color(0xFF050508)
val LumaElevated = Color(0xFF0D0D14)
val LumaGlassFill = Color(0xE60B0B11)
val LumaGlassBorder = Color(0x1AFFFFFF)
val LumaTextPrimary = Color(0xFFF5F5F7)
val LumaTextMuted = Color(0xFF9DA0B3)

val OledSurface = Color(0xFF08080D)
val OledSurfaceContainer = Color(0xFF101018)
val OledSurfaceContainerHigh = Color(0xFF181822)

// Light surfaces
val LightBackground = Color(0xFFFAFAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceContainer = Color(0xFFF1F2F6)
val LightSurfaceContainerHigh = Color(0xFFE7E9EF)
