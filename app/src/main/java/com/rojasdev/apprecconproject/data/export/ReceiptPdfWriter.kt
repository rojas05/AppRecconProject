package com.rojasdev.apprecconproject.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Picture
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.Receipt
import com.rojasdev.apprecconproject.domain.model.ReceiptDay
import com.rojasdev.apprecconproject.domain.model.ReceiptKind
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RED = Color.parseColor("#A60E18")
private val PAPER = Color.parseColor("#F7F3EC")
private val INK = Color.parseColor("#0F1C12")
private val MUTED = Color.parseColor("#475569")
private val HAIRLINE = Color.parseColor("#E8E2D6")

/** Payment receipt (V9): white card with the logo, person, week, the day-by-day history, totals and the Sello v5 signature; more pages when a long week does not fit. */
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

    private val bottomLimit = height - cardTop - pad
    private val baseFooterHeight = 190f
    private fun footerHeight(r: Receipt) = baseFooterHeight + 30f + r.lines.size * 18f
    private val dayGap = 8f

    private fun dayHeight(d: ReceiptDay) = 24f + d.rows.size * 18f + 22f + dayGap

    /** Splits the days into pages; a trailing empty page holds only the footer when it would not fit after the last day. */
    private fun paginate(r: Receipt): List<List<ReceiptDay>> {
        val pages = mutableListOf(mutableListOf<ReceiptDay>())
        var y = FIRST_PAGE_BODY_TOP
        r.days.forEach { d ->
            if (y + dayHeight(d) > bottomLimit && pages.last().isNotEmpty()) {
                pages += mutableListOf<ReceiptDay>(); y = NEXT_PAGE_BODY_TOP
            }
            pages.last() += d
            y += dayHeight(d)
        }
        if (y + footerHeight(r) > bottomLimit && pages.last().isNotEmpty()) pages += mutableListOf<ReceiptDay>()
        return pages
    }

    fun write(receipt: Receipt, out: OutputStream) {
        val doc = PdfDocument()
        try {
            val pages = paginate(receipt)
            pages.forEachIndexed { i, days ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, i + 1).create())
                val c = page.canvas
                val last = i == pages.lastIndex
                // A recorded dry run measures the content so the white card can be drawn behind it.
                val picture = Picture()
                val measured = draw(picture.beginRecording(width, height), receipt, days, i == 0, last)
                picture.endRecording()
                val end = if (last) measured + pad else height - cardTop
                c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fill(PAPER))
                c.drawRoundRect(cardLeft, cardTop, width - cardLeft, end, 18f, 18f, fill(Color.WHITE))
                c.drawRoundRect(cardLeft + 0.4f, cardTop + 0.4f, width - cardLeft - 0.4f, end - 0.4f, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = HAIRLINE; style = Paint.Style.STROKE; strokeWidth = 0.8f
                })
                draw(c, receipt, days, i == 0, last)
                doc.finishPage(page)
            }
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    private fun dayTitle(date: String): String {
        val d = LocalDate.parse(date.take(10))
        val weekday = DateTimeFormatter.ofPattern("EEEE", Locale.forLanguageTag("es-CO")).format(d).replaceFirstChar { it.titlecase() }
        return context.getString(R.string.receipt_day_label, weekday, shortDayText(date))
    }

    /** "7:45 a. m.", as on screen. */
    private fun timeText(t: java.time.LocalTime) = DateTimeFormatter.ofPattern("h:mm a", Locale.forLanguageTag("es-CO")).format(t)

    private fun jornales(n: Double) = context.resources.getQuantityString(R.plurals.receipt_jornales, n.toInt(), n.toInt())

    /** Draws one page of the card content and returns the y where it ends. */
    private fun draw(c: Canvas, r: Receipt, days: List<ReceiptDay>, first: Boolean, last: Boolean): Float {
        val left = cardLeft + pad
        val right = width - cardLeft - pad
        var y = cardTop + pad
        val collection = r.kind == ReceiptKind.Collection

        if (first) {
            drawLogo(context, c, left, y, 32f, 35f)
            c.drawText("Reccon", left + 42f, y + 20f, paint(RED, 22f, fredoka))
            c.drawText(context.getString(R.string.receipt_title), left + 42f, y + 34f, paint(MUTED, 11f, outfit))
            y += 35f + 24f
        } else {
            c.drawText("Reccon · " + r.person, left, y + 12f, paint(RED, 13f, fredoka))
            y += 30f
        }

        fun pair(label: String, value: String) {
            c.drawText(label, left, y, paint(MUTED, 12f, outfit))
            c.drawText(value, right, y, paint(INK, 12.5f, outfitBold, Paint.Align.RIGHT))
            y += 22f
        }
        if (first) {
            pair(context.getString(if (collection) R.string.receipt_collector else R.string.receipt_worker), r.person)
            pair(context.getString(R.string.receipt_week), weekShortLabel(r.start, r.end) { a, b -> context.getString(R.string.report_period_range, a, b) })
            c.drawText(context.getString(R.string.receipt_history), left, y + 14f, paint(RED, 14f, fredoka))
            y += 24f
        }

        val dash = Paint().apply { color = HAIRLINE; strokeWidth = 1f; style = Paint.Style.STROKE; pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f) }
        days.forEach { day ->
            c.drawLine(left, y, right, y, dash)
            y += 18f
            c.drawText(dayTitle(day.date), left, y, paint(INK, 13f, outfitBold))
            y += 6f
            day.rows.forEach { row ->
                y += 18f
                val text = if (collection) context.getString(
                    R.string.receipt_row_collection, kgText(row.quantity), feedingText(context, row.label), moneyText(row.price.toDouble())
                ) else context.getString(R.string.receipt_row_labor, row.label, jornales(row.quantity), moneyText(row.price.toDouble()))
                val timed = row.time?.let { context.getString(R.string.receipt_row_with_time, timeText(it), text) } ?: text
                c.drawText(timed, left + 8f, y, paint(INK, 11.5f, outfit))
                c.drawText(moneyText(row.total), right, y, paint(INK, 11.5f, sora, Paint.Align.RIGHT))
            }
            y += 20f
            val subtotal = if (collection) context.getString(R.string.receipt_day_subtotal_kg, kgText(day.quantity)) else jornales(day.quantity)
            c.drawText(subtotal, left + 8f, y, paint(RED, 11.5f, outfitBold))
            c.drawText(moneyText(day.total), right, y, paint(RED, 12f, sora, Paint.Align.RIGHT))
            y += 2f + dayGap
        }
        if (!last) return y

        y += 16f
        c.drawText(context.getString(R.string.receipt_summary), left, y, paint(RED, 13f, fredoka))
        r.lines.forEach { line ->
            y += 18f
            val text = if (collection) context.getString(
                R.string.receipt_summary_collection, feedingText(context, line.label), moneyText(line.price.toDouble()), kgText(line.quantity)
            ) else context.getString(R.string.receipt_summary_labor, line.label, moneyText(line.price.toDouble()), jornales(line.quantity))
            c.drawText(text, left + 8f, y, paint(INK, 11.5f, outfit))
            c.drawText(moneyText(line.total), right, y, paint(INK, 11.5f, sora, Paint.Align.RIGHT))
        }
        y += 14f
        c.drawRect(left, y, right, y + 2f, fill(INK))
        y += 24f
        val totalText = if (collection) context.getString(R.string.receipt_total_kg, kgText(r.quantity))
        else context.getString(R.string.receipt_total_days, jornales(r.quantity))
        c.drawText(totalText, left, y, paint(INK, 13f, outfit))
        y += 30f
        c.drawText(context.getString(R.string.receipt_total_earned), left, y, paint(INK, 16f, sora))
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

    private companion object {
        // Header (logo + two info rows + history title) of the first page and the slim header of the next ones, measured from the card top.
        const val FIRST_PAGE_BODY_TOP = 40f + 30f + 59f + 44f + 24f
        const val NEXT_PAGE_BODY_TOP = 40f + 30f + 30f
    }
}
