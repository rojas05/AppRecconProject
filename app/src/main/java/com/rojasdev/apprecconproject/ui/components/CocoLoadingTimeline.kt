package com.rojasdev.apprecconproject.ui.components

import androidx.compose.animation.core.CubicBezierEasing

/** Pure timeline of the "carga_coco" loading animation (docs/producto/assets/animations/carga_coco.md), in a 120x120 canvas. */
object CocoLoadingTimeline {
    const val LOOP = 2.0f
    /** Frame shown when animations are off: the three cherries piled up. */
    const val STILL_T = 1.55f

    data class Cherry(val x: Float, val y: Float, val rotation: Float)
    data class Squash(val scaleX: Float, val scaleY: Float)

    private const val FALL = 0.38f
    private const val FROM_Y = -16f
    private const val SINK_START = 1.65f
    private const val SINK_END = 1.9f
    private const val SINK_BY = 18f
    private val xs = floatArrayOf(52f, 66f, 59f)
    private val restY = floatArrayOf(70f, 70f, 63f)
    private val rot0 = floatArrayOf(-15f, 10f, -5f)
    private val easeInQuad = CubicBezierEasing(0.55f, 0.085f, 0.68f, 0.53f)
    private val fastOutSlowIn = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f)

    private val squashTimes = floatArrayOf(0f, 0.38f, 0.44f, 0.62f, 0.88f, 0.94f, 1.12f, 1.38f, 1.44f, 1.62f, 1.88f, 2f)
    private val squashX = floatArrayOf(1f, 1f, 1.06f, 0.98f, 1f, 1.06f, 0.98f, 1f, 1.06f, 0.98f, 1f, 1f)
    private val squashY = floatArrayOf(1f, 1f, 0.88f, 1.03f, 1f, 0.88f, 1.03f, 1f, 0.88f, 1.03f, 1f, 1f)

    /** Cherry [index] (0..2) at time [t] seconds, or null before it starts falling. */
    fun cherry(index: Int, t: Float): Cherry? {
        val start = index * 0.5f
        if (t < start) return null
        val p = ((t - start) / FALL).coerceIn(0f, 1f)
        var y = FROM_Y + (restY[index] - FROM_Y) * easeInQuad.transform(p)
        y += SINK_BY * fastOutSlowIn.transform(((t - SINK_START) / (SINK_END - SINK_START)).coerceIn(0f, 1f))
        return Cherry(xs[index], y, rot0[index] + 30f * p)
    }

    /** Squash of the coco (opening and front together) at time [t]. */
    fun squash(t: Float): Squash {
        val c = t.coerceIn(0f, LOOP)
        val i = (1 until squashTimes.size).first { c <= squashTimes[it] }
        val span = squashTimes[i] - squashTimes[i - 1]
        val e = fastOutSlowIn.transform(((c - squashTimes[i - 1]) / span).coerceIn(0f, 1f))
        return Squash(
            squashX[i - 1] + (squashX[i] - squashX[i - 1]) * e,
            squashY[i - 1] + (squashY[i] - squashY[i - 1]) * e
        )
    }
}
