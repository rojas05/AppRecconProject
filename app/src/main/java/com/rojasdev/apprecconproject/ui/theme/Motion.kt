package com.rojasdev.apprecconproject.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

/** Material 3 motion tokens (durations in ms) used by every animation of the app. */
object Motion {
    const val Short = 150
    const val ShortMedium = 200
    const val Medium = 300
    const val MediumLong = 350
    const val Long = 450

    /** Shared-axis fade: the outgoing screen leaves first, the incoming one fades in after it. */
    const val FadeOut = 90
    const val FadeIn = Medium - FadeOut

    val Standard: Easing = FastOutSlowInEasing
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    private const val STAGGER_STEP = 50
    private const val STAGGER_MAX_STEPS = 6

    /** Delay of the [index]-th element of a staggered entrance; capped so long lists do not wait. */
    fun staggerDelay(index: Int): Int = index.coerceIn(0, STAGGER_MAX_STEPS) * STAGGER_STEP

    /** True when the system animator duration scale is 0 (Settings > Remove animations). */
    fun isReduced(animatorDurationScale: Float): Boolean = animatorDurationScale <= 0f
}

/** [tween] with the app easings, or [snap] when [reduced] motion is on. */
fun <T> motionSpec(
    reduced: Boolean,
    durationMs: Int = Motion.Medium,
    easing: Easing = Motion.EmphasizedDecelerate,
    delayMs: Int = 0
): FiniteAnimationSpec<T> = if (reduced) snap() else tween(durationMs, delayMs, easing)

fun Context.isReducedMotion(): Boolean =
    Motion.isReduced(Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f))

/** Provided by [RecconTheme]; read it instead of querying the system again. */
val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { context.isReducedMotion() }
}

/** Subtle 0.98 scale while the element is pressed; pass the same [interactionSource] to the clickable. */
@Composable
fun Modifier.pressScale(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = motionSpec(LocalReducedMotion.current, Motion.Short, Motion.Standard),
        label = "pressScale"
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Cards and sheets whose content changes height grow and shrink smoothly. */
@Composable
fun Modifier.smoothSize(): Modifier =
    animateContentSize(motionSpec(LocalReducedMotion.current, Motion.Medium, Motion.Standard))

/**
 * Fade + small rise + optional scale-up, played once when the element first composes, after [delayMs]
 * (use [Motion.staggerDelay]). With [enabled] false (or reduced motion) it is shown at once.
 */
@Composable
fun Modifier.entrance(
    delayMs: Int = 0,
    scaleFrom: Float = 1f,
    offsetY: Dp = 12.dp,
    durationMs: Int = Motion.Medium,
    enabled: Boolean = true
): Modifier {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(if (enabled && !reduced) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) progress.animateTo(1f, tween(durationMs, delayMs, Motion.EmphasizedDecelerate))
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * offsetY.toPx()
        val scale = scaleFrom + (1f - scaleFrom) * p
        scaleX = scale
        scaleY = scale
    }
}

/** A changing figure counts to its new value instead of jumping; the first value is shown as is. */
@Composable
fun animatedAmount(value: Double): Double {
    val animated by animateFloatAsState(
        value.toFloat(),
        motionSpec(LocalReducedMotion.current, Motion.Medium, Motion.Standard),
        label = "amount"
    )
    // Floats lose digits on big amounts: at rest show the exact value.
    return if (animated == value.toFloat()) value else animated.toDouble()
}

/** A bar height that grows from 0 the first time it is composed and animates later changes. */
@Composable
fun animateGrowIn(target: Float): Float {
    var shown by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(target) { shown = target }
    val animated by animateFloatAsState(
        shown,
        motionSpec(LocalReducedMotion.current, Motion.Long, Motion.EmphasizedDecelerate),
        label = "grow"
    )
    return animated
}
