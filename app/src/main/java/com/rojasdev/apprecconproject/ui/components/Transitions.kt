package com.rojasdev.apprecconproject.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.rojasdev.apprecconproject.ui.theme.LocalReducedMotion
import com.rojasdev.apprecconproject.ui.theme.Motion
import com.rojasdev.apprecconproject.ui.theme.motionSpec

/** Fade through: the old content leaves quickly, the new one fades in after it. */
fun fadeThrough(reduced: Boolean): ContentTransform =
    (fadeIn(motionSpec(reduced, Motion.FadeIn, Motion.EmphasizedDecelerate, Motion.FadeOut)) togetherWith
        fadeOut(motionSpec(reduced, Motion.FadeOut, Motion.EmphasizedAccelerate)))

/** Switches between tabs (or any small state) with a [fadeThrough]. */
@Composable
fun <T> FadeThroughContent(targetState: T, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    val reduced = LocalReducedMotion.current
    AnimatedContent(targetState, modifier = modifier, transitionSpec = { fadeThrough(reduced) }, label = "fadeThrough") { content(it) }
}

private enum class Phase { Loading, Empty, Content }

/** Loading ↔ empty ↔ content of a list, crossfaded instead of popping. */
@Composable
fun LoadingEmptyContent(
    loading: Boolean,
    empty: Boolean,
    emptyContent: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val phase = when {
        loading -> Phase.Loading
        empty -> Phase.Empty
        else -> Phase.Content
    }
    // Full size so the loading coco and the empty state sit in the middle of the screen, not at its top.
    FadeThroughContent(phase, Modifier.fillMaxSize()) {
        when (it) {
            Phase.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingState() }
            Phase.Empty -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { emptyContent() }
            Phase.Content -> content()
        }
    }
}

/** FAB appearing: scale from 0.8 + fade. */
@Composable
fun fabEnter(): EnterTransition {
    val reduced = LocalReducedMotion.current
    return fadeIn(motionSpec(reduced, Motion.ShortMedium)) + scaleIn(motionSpec(reduced, Motion.ShortMedium), initialScale = 0.8f)
}

@Composable
fun fabExit(): ExitTransition {
    val reduced = LocalReducedMotion.current
    return fadeOut(motionSpec(reduced, Motion.Short, Motion.EmphasizedAccelerate)) + scaleOut(motionSpec(reduced, Motion.Short, Motion.EmphasizedAccelerate), targetScale = 0.8f)
}
