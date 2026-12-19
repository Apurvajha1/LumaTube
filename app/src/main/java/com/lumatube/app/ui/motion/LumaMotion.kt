package com.lumatube.app.ui.motion

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

object LumaMotion {
    /** Sheets, bottom bar, mini-player, layout morphs */
    val SpatialSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow
    )

    /** Active tab pill, Subscribe morph, Like/Save & Play/Pause pops */
    val ExpressiveBounce: SpringSpec<Float> = spring(
        dampingRatio = 0.62f,
        stiffness = Spring.StiffnessMedium
    )

    /** Legacy alias kept for existing callers */
    val PressSpring: SpringSpec<Float> = ExpressiveBounce

    /** Ambient glow shifts, scrims, crossfades */
    val SmoothFade: TweenSpec<Float> = tween(
        durationMillis = 320,
        easing = FastOutSlowInEasing
    )

    /** Crisp video overlay / control bar fade */
    val OverlayFade: TweenSpec<Float> = tween(
        durationMillis = 200,
        easing = FastOutSlowInEasing
    )

    val AmbientTween: TweenSpec<Color> = tween(
        durationMillis = 600,
        easing = FastOutSlowInEasing
    )
}

/**
 * Returns true when system Animator Duration Scale is set to 0f (reduced motion).
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Scales the composable down to pressedScale strictly inside graphicsLayer
 * on press for crisp tactile feedback with zero relayout.
 */
fun Modifier.tactilePress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val reduced = rememberReducedMotion()
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = if (reduced) snap() else LumaMotion.ExpressiveBounce,
        label = "tactile_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Subtle upward fade-in strictly for the first visible batch of feed items.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    maxAnimatedIndex: Int = 5
): Modifier = composed {
    if (index > maxAnimatedIndex) return@composed this
    val reduced = rememberReducedMotion()
    if (reduced) return@composed this
    val density = LocalDensity.current
    val initialOffsetPx = remember(density) { with(density) { 18.dp.toPx() } }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((index * 42L).coerceAtMost(210L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = LumaMotion.SpatialSpring
        )
    }
    this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * initialOffsetPx
    }
}
