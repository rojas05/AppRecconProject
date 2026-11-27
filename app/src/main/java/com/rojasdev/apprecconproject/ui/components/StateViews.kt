package com.rojasdev.apprecconproject.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.Surface
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.theme.LocalReducedMotion
import com.rojasdev.apprecconproject.ui.theme.Motion
import com.rojasdev.apprecconproject.ui.theme.Outfit
import com.rojasdev.apprecconproject.ui.theme.entrance
import com.rojasdev.apprecconproject.ui.theme.Sora

/** Loading: the coco filling with cherries, plus an optional line of text. */
@Composable
fun LoadingState(modifier: Modifier = Modifier, text: String? = null) {
    Column(
        modifier = modifier.fillMaxWidth().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CocoLoading(size = 96.dp)
        if (text != null) StateText(text, MaterialTheme.colorScheme.onSurfaceVariant, bold = false)
    }
}

/**
 * Empty list: one of the board illustrations, a title, an optional one-line message and the way out.
 * Give [actionLabel] + [onAction] whenever the user can fix the emptiness (add the first collector, register a jornal):
 * it draws the main filled button in [accent]. Pass Modifier.fillMaxSize() (or fillParentMaxSize() inside a
 * LazyColumn) so the state sits in the middle of the screen.
 */
@Composable
fun EmptyState(
    @DrawableRes illustration: Int,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    @DrawableRes badge: Int? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    @DrawableRes actionIcon: Int? = R.drawable.ic_plus,
    accent: Color = MaterialTheme.colorScheme.primary,
    onAccent: Color = Color.White,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp)
            .entrance(scaleFrom = 0.92f, offsetY = 0.dp, durationMs = Motion.MediumLong),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
    ) {
        val float = if (illustration == R.drawable.ill_robot) robotFloat() else 0f
        Image(
            painterResource(illustration),
            contentDescription = null,
            modifier = Modifier.size(width = 180.dp, height = 162.dp).graphicsLayer { translationY = float * density }
        )
        if (badge != null) Icon(painterResource(badge), contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(24.dp))
        StateText(title, MaterialTheme.colorScheme.onBackground, bold = true)
        if (message != null) StateText(message, MaterialTheme.colorScheme.onSurfaceVariant, bold = false)
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                modifier = Modifier.padding(top = 12.dp).heightIn(min = 52.dp)
            ) {
                if (actionIcon != null) {
                    Icon(painterResource(actionIcon), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(actionLabel, fontFamily = Outfit, fontWeight = FontWeight.Bold)
            }
        }
        if (action != null) action()
    }
}

/**
 * The coco filling with cherries over the screen while real work runs (writing a report, a backup):
 * reads are instant, so this is where people actually see the loading animation.
 */
@Composable
fun LoadingOverlay(visible: Boolean, text: String) {
    if (!visible) return
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.entrance(scaleFrom = 0.9f, offsetY = 0.dp)) {
            Column(Modifier.padding(horizontal = 36.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CocoLoading(size = 120.dp)
                Spacer(Modifier.height(10.dp))
                StateText(text, MaterialTheme.colorScheme.onSurface, bold = true)
            }
        }
    }
}

/** Something failed or was not found: the robot, the message and an optional retry. */
@Composable
fun ErrorState(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    EmptyState(
        illustration = R.drawable.ill_robot,
        title = message,
        modifier = modifier,
        badge = R.drawable.ic_alert,
        action = onRetry?.let { retry ->
            { OutlinedButton(onClick = retry) { Text(stringResource(R.string.state_retry)) } }
        }
    )
}

/** Idle float of the robot, in dp: ±3 over 2.4 s; still when animations are off. */
@Composable
private fun robotFloat(): Float {
    if (LocalReducedMotion.current) return 0f
    val transition = rememberInfiniteTransition(label = "robot")
    val offset by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1200, easing = Motion.Standard), RepeatMode.Reverse),
        label = "float"
    )
    return offset
}

@Composable
private fun StateText(text: String, color: Color, bold: Boolean) {
    Text(
        text,
        fontFamily = if (bold) Sora else Outfit,
        style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
        color = color,
        textAlign = TextAlign.Center
    )
}

private val cocoOpening = PathParser().parsePathString("M26 62C26 50 94 50 94 62C94 74 26 74 26 62Z").toPath()
private val cocoFront = PathParser().parsePathString("M26 62Q60 76 94 62L86 100Q85 108 76 108L44 108Q35 108 34 100Z").toPath()
private val sideStrapLeft = PathParser().parsePathString("M40 67L40 90").toPath()
private val sideStrapRight = PathParser().parsePathString("M80 67L80 90").toPath()
private val waistStrap = PathParser().parsePathString("M30 88Q60 98 90 88").toPath()
private val cherryStem = PathParser().parsePathString("M0 -6L0 -14").toPath()
private val cherryLeaf = PathParser().parsePathString("M0 -12C3 -18 10 -18 12 -15C9 -10 3 -10 0 -12Z").toPath()

/** The "carga_coco" animation (2.0 s loop) drawn with Canvas; still frame when system animations are off. */
@Composable
fun CocoLoading(size: Dp = 96.dp, modifier: Modifier = Modifier) {
    val t = if (!LocalReducedMotion.current) {
        val transition = rememberInfiniteTransition(label = "coco")
        val running by transition.animateFloat(
            initialValue = 0f,
            targetValue = CocoLoadingTimeline.LOOP,
            animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
            label = "t"
        )
        running
    } else CocoLoadingTimeline.STILL_T
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val palette = if (dark) CocoPalette.Dark else CocoPalette.Light
    Canvas(modifier.size(size)) { drawCoco(t, palette) }
}

private class CocoPalette(val body: Color, val opening: Color, val cherry: Color, val leaf: Color, val shadow: Color) {
    companion object {
        val Light = CocoPalette(Color(0xFFFACC15), Color(0xFFE0AE0A), Color(0xFFA60E18), Color(0xFF065C19), Color(0xFFE8E2D6))
        val Dark = CocoPalette(Color(0xFFF5D75E), Color(0xFFC9A62E), Color(0xFFFF8980), Color(0xFF8AD986), Color(0xFF18261C))
    }
}

private val strap = Color(0xFFB8692E)

private fun DrawScope.drawCoco(t: Float, p: CocoPalette) {
    val squash = CocoLoadingTimeline.squash(t)
    scale(size.width / 120f, pivot = Offset.Zero) {
        withTransform({ scale(1f + (squash.scaleX - 1f) * 0.6f, 1f, pivot = Offset(60f, 112f)) }) {
            drawOval(p.shadow, Offset(60f - 34f, 112f - 4f), androidx.compose.ui.geometry.Size(68f, 8f))
        }
        withTransform({ scale(squash.scaleX, squash.scaleY, pivot = Offset(60f, 108f)) }) { drawPath(cocoOpening, p.opening) }
        for (i in 0..2) {
            val c = CocoLoadingTimeline.cherry(i, t) ?: continue
            withTransform({ translate(c.x, c.y); rotate(c.rotation, Offset.Zero) }) {
                drawCircle(p.cherry, 8f, Offset.Zero)
                drawPath(cherryStem, p.leaf, style = Stroke(2.2f, cap = StrokeCap.Round))
                drawPath(cherryLeaf, p.leaf)
                drawCircle(Color.White.copy(alpha = 0.3f), 2f, Offset(-3f, -3f))
            }
        }
        withTransform({ scale(squash.scaleX, squash.scaleY, pivot = Offset(60f, 108f)) }) {
            drawPath(cocoFront, p.body)
            drawPath(sideStrapLeft, strap, style = Stroke(4.5f, cap = StrokeCap.Round))
            drawPath(sideStrapRight, strap, style = Stroke(4.5f, cap = StrokeCap.Round))
            drawPath(waistStrap, strap, style = Stroke(7f, cap = StrokeCap.Round))
            for (x in floatArrayOf(40f, 80f)) {
                drawCircle(p.opening, 3.2f, Offset(x, 66f))
                drawCircle(strap, 3.2f, Offset(x, 66f), style = Stroke(1.8f))
            }
        }
    }
}
