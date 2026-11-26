package com.rojasdev.apprecconproject.data.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.STORED_DATE_TIME
import com.rojasdev.apprecconproject.domain.model.parseDay
import com.rojasdev.apprecconproject.domain.model.Receipt
import com.rojasdev.apprecconproject.domain.model.ReceiptKind
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RED = Color.parseColor("#A60E18")
private val YELLOW = Color.parseColor("#FACC15")
private val PAPER = Color.parseColor("#F7F3EC")
private val INK = Color.parseColor("#0F1C12")
private val MUTED = Color.parseColor("#475569")
private val HAIRLINE = Color.parseColor("#CFC7B8")

/** One-page payment receipt (V9): logo, person, week, priced lines, total and the Reccon stamp. */
class ReceiptPdfWriter(private val context: Context) {
    private val width = 595
    private val height = 842
    private val margin = 48f

    private fun font(id: Int, fallback: Typeface) = ResourcesCompat.getFont(context, id) ?: fallback
    private val sora = font(R.font.sora_bold, Typeface.DEFAULT_BOLD)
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
            draw(page.canvas, receipt)
            doc.finishPage(page)
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    private fun draw(c: Canvas, r: Receipt) {
        val right = width - margin
        c.drawRect(0f, 0f, width.toFloat(), 110f, fill(RED))
        c.drawRect(0f, 110f, width.toFloat(), 114f, fill(YELLOW))
        BitmapFactory.decodeResource(context.resources, R.drawable.reccon_pdf)?.let { logo ->
            val box = 64f
            val scale = minOf(box / logo.width, box / logo.height)
            val w = logo.width * scale
            val h = logo.height * scale
            c.drawRoundRect(margin, 24f, margin + box + 12, 24f + box + 12, 14f, 14f, fill(Color.WHITE))
            c.drawBitmap(logo, null, RectF(margin + 6 + (box - w) / 2, 30f + (box - h) / 2, margin + 6 + (box + w) / 2, 30f + (box + h) / 2), null)
        }
        c.drawText("Reccon", margin + 92, 62f, paint(Color.WHITE, 28f, fredoka))
        c.drawText(context.getString(R.string.receipt_title), margin + 92, 86f, paint(PAPER, 13f, outfit))

        var y = 160f
        fun pair(label: String, value: String) {
            c.drawText(label, margin, y, paint(MUTED, 12f, outfit))
            c.drawText(value, right, y, paint(INK, 13f, outfitBold, Paint.Align.RIGHT))
            y += 26f
        }
        pair(context.getString(if (r.kind == ReceiptKind.Collection) R.string.receipt_collector else R.string.receipt_worker), r.person)
        val spanish = Locale.forLanguageTag("es-CO")
        pair(context.getString(R.string.receipt_week), context.getString(R.string.report_period_range,
            DateTimeFormatter.ofPattern("d 'de' MMMM", spanish).format(parseDay(r.start)),
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", spanish).format(parseDay(r.end))))

        val dash = Paint().apply { color = HAIRLINE; strokeWidth = 1f; style = Paint.Style.STROKE; pathEffect = android.graphics.DashPathEffect(floatArrayOf(4f, 4f), 0f) }
        r.lines.forEach { line ->
            y += 6f
            c.drawLine(margin, y, right, y, dash)
            y += 24f
            val label = if (r.kind == ReceiptKind.Collection) feedingText(context, line.label) else line.label
            c.drawText(label, margin, y, paint(INK, 14f, outfit))
            c.drawText(moneyText(line.total), right, y, paint(INK, 15f, sora, Paint.Align.RIGHT))
            y += 18f
            val qty = if (r.kind == ReceiptKind.Collection) kgText(line.quantity) + " kg" else context.getString(R.string.receipt_jornal_unit, line.quantity.toInt().toString())
            c.drawText(context.getString(R.string.receipt_line_detail, qty, moneyText(line.price.toDouble())), margin, y, paint(MUTED, 11f, outfit))
            y += 6f
        }

        y += 20f
        c.drawRoundRect(margin, y, right, y + 46f, 10f, 10f, fill(INK))
        c.drawText(context.getString(R.string.receipt_total), margin + 16, y + 29f, paint(PAPER, 12f, outfitBold))
        c.drawText(moneyText(r.total), right - 16, y + 31f, paint(YELLOW, 20f, sora, Paint.Align.RIGHT))
        y += 90f

        c.drawText(context.getString(R.string.receipt_signed), margin, y + 20f, paint(MUTED, 11f, outfitBold))
        c.drawText(context.getString(R.string.report_processed_long, processedLabel(r)), margin, y + 38f, paint(MUTED, 10f, outfit))
        stamp(c, right - 46f, y + 30f)
    }

    private fun processedLabel(r: Receipt): String =
        DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, h:mm a", Locale.forLanguageTag("es-CO"))
            .format(LocalDateTime.parse(r.processedAt, STORED_DATE_TIME))

    private fun stamp(c: Canvas, cx: Float, cy: Float) {
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RED; style = Paint.Style.STROKE; strokeWidth = 2.5f }
        c.save()
        c.rotate(-8f, cx, cy)
        c.drawCircle(cx, cy, 40f, ring)
        c.drawCircle(cx, cy, 34f, ring.apply { strokeWidth = 0.8f })
        c.drawText(context.getString(R.string.report_signed_by), cx, cy - 12f, paint(RED, 6f, outfitBold, Paint.Align.CENTER))
        c.drawText("RECCON", cx, cy + 5f, paint(RED, 12f, sora, Paint.Align.CENTER))
        c.restore()
    }
}
