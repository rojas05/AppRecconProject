package com.rojasdev.apprecconproject.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.rojasdev.apprecconproject.R

private val STAMP_PAPER = Color.parseColor("#E3D3B4")
private val STAMP_RED = Color.parseColor("#A60E18")
private val STAMP_GREEN = Color.parseColor("#065C19")
private val STAMP_INK = Color.parseColor("#0F1C12")

/** "Sello v5" (Sellos.html): the jute postage-stamp signature drawn on a 320 x 400 board scaled to the requested width. */
object ReportStamp {
    /** Height of the stamp for a given width. */
    fun heightFor(width: Float): Float = width * 400f / 320f

    /** Draws the stamp with its top-left corner at ([left], [top]) and [width] units wide. */
    fun draw(canvas: Canvas, context: Context, left: Float, top: Float, width: Float) {
        fun font(id: Int) = ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT_BOLD
        fun fill(color: Int, alpha: Int = 255) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; this.alpha = alpha }
        fun line(width: Float, alpha: Int = 255) = fill(STAMP_INK, alpha).apply { style = Paint.Style.STROKE; strokeWidth = width }
        fun text(color: Int, size: Float, face: Typeface, spacing: Float = 0f) = fill(color).apply {
            textSize = size; typeface = face; textAlign = Paint.Align.CENTER; letterSpacing = spacing
        }

        canvas.save()
        canvas.translate(left, top)
        val k = width / 320f
        canvas.scale(k, k)
        canvas.drawRect(0f, 0f, 320f, 400f, fill(STAMP_PAPER))

        // Jute weave, "cover" scaled and clipped to the inner board.
        ContextCompat.getDrawable(context, R.drawable.texture_contours)?.let { weave ->
            val scale = maxOf(292f / weave.intrinsicWidth, 372f / weave.intrinsicHeight)
            val w = weave.intrinsicWidth * scale
            val h = weave.intrinsicHeight * scale
            canvas.save()
            canvas.clipRect(14f, 14f, 306f, 386f)
            weave.setBounds((160f - w / 2).toInt(), (200f - h / 2).toInt(), (160f + w / 2).toInt(), (200f + h / 2).toInt())
            weave.draw(canvas)
            canvas.restore()
        }

        // Perforated edge.
        val hole = fill(Color.WHITE)
        for (i in 0 until 16) {
            val p = 10f + 20f * i
            canvas.drawCircle(p, 0f, 7f, hole); canvas.drawCircle(p, 400f, 7f, hole)
        }
        for (i in 0 until 20) {
            val p = 10f + 20f * i
            canvas.drawCircle(0f, p, 7f, hole); canvas.drawCircle(320f, p, 7f, hole)
        }

        canvas.drawRoundRect(30f, 30f, 290f, 370f, 4f, 4f, line(2.5f))
        canvas.drawRoundRect(36f, 36f, 284f, 364f, 2f, 2f, line(1f, 140))
        canvas.drawRect(36f, 48f, 284f, 56f, fill(STAMP_RED))
        canvas.drawRect(36f, 60f, 284f, 64f, fill(STAMP_GREEN))
        canvas.drawRect(36f, 336f, 284f, 340f, fill(STAMP_GREEN))
        canvas.drawRect(36f, 344f, 284f, 352f, fill(STAMP_RED))

        val fredoka = font(R.font.fredoka_bold)
        canvas.drawText("Reccon", 160f, 254f, text(STAMP_RED, 50f, fredoka))
        canvas.drawText(context.getString(R.string.report_brand_tag), 160f, 281f, text(STAMP_INK, 11f, font(R.font.outfit_bold), 1.9f / 11f))
        canvas.drawText(context.getString(R.string.stamp_motto), 160f, 320f, text(STAMP_GREEN, 17f, fredoka))
        canvas.drawText(context.getString(R.string.stamp_weight), 46f, 92f, text(STAMP_RED, 17f, fredoka).apply { textAlign = Paint.Align.LEFT })

        ContextCompat.getDrawable(context, R.drawable.reccon_logo_mark)?.let {
            it.setBounds(106, 96, 214, 214)
            it.draw(canvas)
        }
        canvas.restore()
    }

    /** The stamp as a bitmap [widthPx] wide (for the Excel workbook). */
    fun bitmap(context: Context, widthPx: Int = 640): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightFor(widthPx.toFloat()).toInt(), Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap), context, 0f, 0f, widthPx.toFloat())
        return bitmap
    }
}

/** Draws the vector brand mark fitted inside [w]×[h] at ([left], [top]); vector, so the PDF stays light. */
internal fun drawLogo(context: Context, canvas: Canvas, left: Float, top: Float, w: Float, h: Float) {
    val logo = ContextCompat.getDrawable(context, R.drawable.reccon_logo_mark) ?: return
    val scale = minOf(w / logo.intrinsicWidth, h / logo.intrinsicHeight)
    canvas.save()
    canvas.translate(left, top)
    canvas.scale(scale, scale)
    logo.setBounds(0, 0, logo.intrinsicWidth, logo.intrinsicHeight)
    logo.draw(canvas)
    canvas.restore()
}
