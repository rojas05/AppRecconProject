package com.rojasdev.apprecconproject.data.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Picture
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.Receipt
import com.rojasdev.apprecconproject.domain.model.ReceiptKind
import java.io.OutputStream

private val RED = Color.parseColor("#A60E18")
private val PAPER = Color.parseColor("#F7F3EC")
private val INK = Color.parseColor("#0F1C12")
private val MUTED = Color.parseColor("#475569")
private val HAIRLINE = Color.parseColor("#E8E2D6")

/** One-page payment receipt (V9): white card with the logo, person, week, priced lines, total and the Sello v5 signature. */
class ReceiptPdfWriter(private val context: Context) {
    private val width = 595
    private val height = 842
    private val cardLeft = 40f
    private val cardTop = 40f
    private val pad = 30f

    private fun font(id: Int, fallback: Typeface) = ResourcesCompat.getFont(context, id) ?: fallback
    private val sora = font(R.font.sora_bold, Typeface.DEFAULT_BOLD)
    private val soraExtra = font(R.font.sora_extrabold, Typeface.DEFAULT_BOLD)
    private val fredoka = font(R.font.fredoka_bold, Typeface.DEFAULT_BOLD)
    private val outfit = font(R.font.outfit_regular, Typeface.DEFAULT)
    private val outfitBold = font(R.font.outfit_bold, Typeface.DEFAULT_BOLD)

    private fun paint(color: Int, size: Float, face: Typeface, align: Paint.Align = Paint.Align.LEFT) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = size; typeface = face; textAlign = align }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    fun write(receipt: Receipt, out: OutputStream) {
        val doc = PdfDocument()
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
            val c = page.canvas
            // A recorded dry run measures the content so the white card can be drawn behind it.
            val picture = Picture()
            val end = draw(picture.beginRecording(width, height), receipt)
            picture.endRecording()
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill(PAPER))
            c.drawRoundRect(cardLeft, cardTop, width - cardLeft, end + pad, 18f, 18f, fill(Color.WHITE))
            c.drawRoundRect(cardLeft + 0.4f, cardTop + 0.4f, width - cardLeft - 0.4f, end + pad - 0.4f, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = HAIRLINE; style = Paint.Style.STROKE; strokeWidth = 0.8f
            })
            draw(c, receipt)
            doc.finishPage(page)
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    /** Draws the card content and returns the y where it ends. */
    private fun draw(c: Canvas, r: Receipt): Float {
        val left = cardLeft + pad
        val right = width - cardLeft - pad
        var y = cardTop + pad

        BitmapFactory.decodeResource(context.resources, R.drawable.reccon_pdf)?.let { logo ->
            val scale = minOf(32f / logo.width, 35f / logo.height)
            c.drawBitmap(logo, null, RectF(left, y, left + logo.width * scale, y + logo.height * scale), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        c.drawText("Reccon", left + 42f, y + 20f, paint(RED, 22f, fredoka))
        c.drawText(context.getString(R.string.receipt_title), left + 42f, y + 34f, paint(MUTED, 11f, outfit))
        y += 35f + 24f

        fun pair(label: String, value: String) {
            c.drawText(label, left, y, paint(MUTED, 12f, outfit))
            c.drawText(value, right, y, paint(INK, 12.5f, outfitBold, Paint.Align.RIGHT))
            y += 22f
        }
        pair(context.getString(if (r.kind == ReceiptKind.Collection) R.string.receipt_collector else R.string.receipt_worker), r.person)
        pair(context.getString(R.string.receipt_week), weekShortLabel(r.start, r.end) { a, b -> context.getString(R.string.report_period_range, a, b) })

        val dash = Paint().apply { color = HAIRLINE; strokeWidth = 1f; style = Paint.Style.STROKE; pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f) }
        r.lines.forEach { line ->
            y -= 6f
            c.drawLine(left, y, right, y, dash)
            y += 24f
            val label = if (r.kind == ReceiptKind.Collection) feedingText(context, line.label) else line.label
            c.drawText(label, left, y, paint(INK, 13.5f, outfit))
            c.drawText(moneyText(line.total), right, y, paint(INK, 14f, sora, Paint.Align.RIGHT))
            y += 16f
            val qty = if (r.kind == ReceiptKind.Collection) kgText(line.quantity) + " kg" else context.getString(R.string.receipt_jornal_unit, line.quantity.toInt().toString())
            c.drawText(context.getString(R.string.receipt_line_times, qty, moneyText(line.price.toDouble())), left, y, paint(MUTED, 10.5f, outfit))
            y += 12f
        }

        y += 8f
        c.drawRect(left, y, right, y + 2f, fill(INK))
        y += 30f
        c.drawText(context.getString(R.string.receipt_total), left, y, paint(INK, 16f, sora))
        c.drawText(moneyText(r.total), right, y, paint(INK, 28f, soraExtra, Paint.Align.RIGHT))
        y += 28f

        c.drawText(context.getString(R.string.receipt_signed), left, y + 40f, paint(MUTED, 11f, outfit))
        c.drawText(processedDateText(r.processedAt), left, y + 56f, paint(MUTED, 11f, outfit))
        val stampW = 64f
        val stampH = ReportStamp.heightFor(stampW)
        val stampLeft = right - stampW - 6f
        c.save()
        c.rotate(-8f, stampLeft + stampW / 2, y + stampH / 2)
        ReportStamp.draw(c, context, stampLeft, y, stampW)
        c.restore()
        return y + stampH
    }
}
