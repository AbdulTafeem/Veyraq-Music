package com.ivor.ivormusic.ui.theme

import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset

/**
 * ColorOS 17-inspired Luminous & Parallel Motion Engine.
 * Adapts automatically between modern 120Hz devices (full parallel parallax +
 * depth-scale recession) and older/low-RAM devices (zero-overdraw GPU slides).
 */
object VeyraqMotion {

    @Volatile
    private var cachedLowEnd: Boolean? = null

    fun isLowEndDevice(context: Context): Boolean {
        cachedLowEnd?.let { return it }
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        val lowCores = Runtime.getRuntime().availableProcessors() <= 4
        return (isLowRam || lowCores).also { cachedLowEnd = it }
    }

    /** ColorOS 17 non-linear spring for interruptible page & sheet travel. */
    val FluidPageSpring = spring<IntOffset>(
        dampingRatio = 0.88f,
        stiffness = 380f
    )

    /** Snappier low-overhead spring for 60Hz / older hardware. */
    val LitePageSpring = spring<IntOffset>(
        dampingRatio = 0.96f,
        stiffness = 480f
    )

    /** Depth-scale spring for background screen recession (1.0f -> 0.955f). */
    val DepthScaleSpring = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 400f
    )

    /** Crisp tactile spring for card, pill, and transport button press feedback. */
    val TactileSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 520f
    )

    /** Smooth spring for bottom sheets and mini-player morphs. */
    val SheetSpring = spring<Float>(
        dampingRatio = 0.86f,
        stiffness = 420f
    )

    fun pageEnter(lowEnd: Boolean = cachedLowEnd == true): EnterTransition =
        if (lowEnd) {
            slideInHorizontally(
                animationSpec = LitePageSpring,
                initialOffsetX = { fullWidth -> fullWidth }
            )
        } else {
            slideInHorizontally(
                animationSpec = FluidPageSpring,
                initialOffsetX = { fullWidth -> fullWidth }
            ) + fadeIn(animationSpec = tween(durationMillis = 160))
        }

    fun pageExit(lowEnd: Boolean = cachedLowEnd == true): ExitTransition =
        if (lowEnd) {
            slideOutHorizontally(
                animationSpec = LitePageSpring,
                targetOffsetX = { fullWidth -> -fullWidth / 5 }
            )
        } else {
            slideOutHorizontally(
                animationSpec = FluidPageSpring,
                targetOffsetX = { fullWidth -> -fullWidth * 28 / 100 }
            ) + scaleOut(
                animationSpec = DepthScaleSpring,
                targetScale = 0.955f
            ) + fadeOut(animationSpec = tween(durationMillis = 190))
        }

    fun pagePopEnter(lowEnd: Boolean = cachedLowEnd == true): EnterTransition =
        if (lowEnd) {
            slideInHorizontally(
                animationSpec = LitePageSpring,
                initialOffsetX = { fullWidth -> -fullWidth / 5 }
            )
        } else {
            slideInHorizontally(
                animationSpec = FluidPageSpring,
                initialOffsetX = { fullWidth -> -fullWidth * 28 / 100 }
            ) + scaleIn(
                animationSpec = DepthScaleSpring,
                initialScale = 0.955f
            ) + fadeIn(animationSpec = tween(durationMillis = 190))
        }

    fun pagePopExit(lowEnd: Boolean = cachedLowEnd == true): ExitTransition =
        if (lowEnd) {
            slideOutHorizontally(
                animationSpec = LitePageSpring,
                targetOffsetX = { fullWidth -> fullWidth }
            )
        } else {
            slideOutHorizontally(
                animationSpec = FluidPageSpring,
                targetOffsetX = { fullWidth -> fullWidth }
            ) + fadeOut(animationSpec = tween(durationMillis = 160))
        }
}

@Composable
fun rememberIsLowEndDevice(): Boolean {
    val context = LocalContext.current
    return remember(context) { VeyraqMotion.isLowEndDevice(context) }
}

/**
 * Applies ColorOS 17 tactile press compression using GPU-composited graphicsLayer
 * so 120Hz and 60Hz devices never trigger layout recomposition on touch.
 */
fun Modifier.colorOsPressScale(
    interactionSource: InteractionSource? = null,
    pressedScale: Float = 0.96f,
    enabled: Boolean = true
): Modifier = composed {
    val context = LocalContext.current
    val lowEnd = remember(context) { VeyraqMotion.isLowEndDevice(context) }
    val effectiveScale = if (lowEnd) 1f - ((1f - pressedScale) * 0.45f) else pressedScale
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) effectiveScale else 1f,
        animationSpec = VeyraqMotion.TactileSpring,
        label = "colorOsPressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
