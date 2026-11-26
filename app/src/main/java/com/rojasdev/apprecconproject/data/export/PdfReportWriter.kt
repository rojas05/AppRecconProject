package com.rojasdev.apprecconproject.data.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.Report
import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.domain.model.bucketKg
import com.rojasdev.apprecconproject.domain.model.bucketMoney
import com.rojasdev.apprecconproject.domain.model.collectorLines
import com.rojasdev.apprecconproject.domain.model.laborLines
import com.rojasdev.apprecconproject.domain.model.priceUses
import com.rojasdev.apprecconproject.domain.model.reportBuckets
import com.rojasdev.apprecconproject.domain.model.reportTotals
import java.io.OutputStream

private val GREEN = Color.parseColor("#065C19")
private val YELLOW = Color.parseColor("#FACC15")
private val PAPER = Color.parseColor("#F7F3EC")
private val INK = Color.parseColor("#0F1C12")
private val MUTED = Color.parseColor("#475569")
private val HAIRLINE = Color.parseColor("#E8E2D6")
private val RED = Color.parseColor("#A60E18")

/** A4 report (PlantillaPDF) drawn with the platform [PdfDocument]: header, totals, bars, tables, stamp. */
class PdfReportWriter(private val context: Context) {

    fun write(report: Report, out: OutputStream) {
        // Two passes: the first only counts pages so every footer can say "Página n de total".
        val pages = PdfDocument().let { dry -> Renderer(context, report, 0, dry).render().also { dry.close() } }
        val doc = PdfDocument()
        try {
            Renderer(context, report, pages, doc).render()
            doc.writeTo(out)
        } finally {
            doc.close()
        }
    }

    private class Column(val title: String, val weight: Float, val right: Boolean = true)

    private class Renderer(val context: Context, val report: Report, val total: Int, val doc: PdfDocument) {
        private val width = 595
        private val height = 842
        private val margin = 40f
        private val bottom = height - 54f

        private fun font(id: Int, fallback: Typeface) = ResourcesCompat.getFont(context, id) ?: fallback
        private val sora = font(R.font.sora_bold, Typeface.DEFAULT_BOLD)
        private val outfit = font(R.font.outfit_regular, Typeface.DEFAULT)
        private val outfitBold = font(R.font.outfit_bold, Typeface.DEFAULT_BOLD)

        private lateinit var page: PdfDocument.Page
        private lateinit var canvas: Canvas
        private var pageNo = 0
        private var y = 0f

        private fun paint(color: Int, size: Float, face: Typeface) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = face
        }

        private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

        /** Draws [text] inside [w], shrinking the size when it does not fit. */
        private fun text(s: String, x: Float, baseline: Float, w: Float, p: Paint, right: Boolean = false) {
            val original = p.textSize
            while (p.measureText(s) > w && p.textSize > 5f) p.textSize -= 0.5f
            canvas.drawText(s, if (right) x + w - p.measureText(s) else x, baseline, p)
            p.textSize = original
        }

        private fun newPage() {
            if (pageNo > 0) closePage()
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, pageNo).create())
            canvas = page.canvas
            val title = kindTitle(context, report.period.kind)
            if (pageNo == 1) {
                canvas.drawRect(0f, 0f, width.toFloat(), 118f, fill(GREEN))
                canvas.drawRect(0f, 118f, width.toFloat(), 122f, fill(YELLOW))
                BitmapFactory.decodeResource(context.resources, R.drawable.reccon_pdf)?.let { logo ->
                    val box = 72f
                    val scale = minOf(box / logo.width, box / logo.height)
                    val w = logo.width * scale
                    val h = logo.height * scale
                    canvas.drawRoundRect(width - margin - box - 8, 22f, width - margin + 8, 22f + box + 16, 14f, 14f, fill(Color.WHITE))
                    canvas.drawBitmap(logo, null, android.graphics.RectF(width - margin - box / 2 - w / 2, 30f + (box - h) / 2, width - margin - box / 2 + w / 2, 30f + (box - h) / 2 + h), null)
                }
                text(context.getString(R.string.report_brand_tag), margin, 36f, 380f, paint(YELLOW, 9f, outfitBold))
                text(title, margin, 70f, 380f, paint(Color.WHITE, 24f, sora))
                text(periodLabel(context, report.period), margin, 96f, 380f, paint(PAPER, 12f, outfit))
                y = 146f
            } else {
                canvas.drawRect(0f, 0f, width.toFloat(), 30f, fill(GREEN))
                text(title + " · " + periodLabel(context, report.period), margin, 20f, width - 2 * margin, paint(Color.WHITE, 10f, outfitBold))
                y = 52f
            }
        }

        private fun closePage() {
            val p = paint(MUTED, 8f, outfit)
            canvas.drawLine(margin, height - 38f, width - margin, height - 38f, Paint().apply { color = HAIRLINE; strokeWidth = 1f })
            text(context.getString(R.string.report_processed_long, processedText(report)), margin, height - 24f, 380f, p)
            val pageText = context.getString(R.string.report_page_of, pageNo, total)
            text(pageText, width - margin - 100f, height - 24f, 100f, p, right = true)
            doc.finishPage(page)
        }

        private fun ensure(h: Float) {
            if (y + h > bottom) newPage()
        }

        private fun section(title: String) {
            ensure(40f)
            text(title, margin, y + 12f, width - 2 * margin, paint(INK, 12f, sora))
            y += 22f
        }

        private fun table(columns: List<Column>, rows: List<List<String>>, totalRow: List<String>?) {
            val inner = width - 2 * margin
            val sum = columns.sumOf { it.weight.toDouble() }.toFloat()
            val xs = columns.runningFold(margin) { acc, c -> acc + inner * c.weight / sum }
            val rowH = 17f
            fun drawRow(cells: List<String>, bg: Int?, p: Paint) {
                bg?.let { canvas.drawRect(margin, y, margin + inner, y + rowH, fill(it)) }
                cells.forEachIndexed { i, s ->
                    val w = xs[i + 1] - xs[i] - 8f
                    text(s, xs[i] + 4f, y + 12f, w, p, columns[i].right)
                }
                y += rowH
            }
            fun header() = drawRow(columns.map { it.title }, GREEN, paint(Color.WHITE, 8f, outfitBold))
            ensure(rowH * 3)
            header()
            rows.forEachIndexed { i, r ->
                if (y + rowH > bottom) {
                    newPage()
                    header()
                }
                drawRow(r, if (i % 2 == 1) PAPER else null, paint(INK, 8f, outfit))
            }
            totalRow?.let {
                ensure(rowH)
                drawRow(it, YELLOW, paint(INK, 8f, outfitBold))
            }
            y += 12f
        }

        private fun bars(labels: List<String>, kg: List<Double>) {
            val chartH = 64f
            ensure(chartH + 28f)
            val inner = width - 2 * margin
            val slot = inner / kg.size
            val max = (kg.maxOrNull() ?: 0.0).takeIf { it > 0 } ?: 1.0
            val barP = fill(GREEN)
            val low = paint(MUTED, 7f, outfit)
            val top = paint(INK, 7f, outfitBold)
            kg.forEachIndexed { i, v ->
                val h = (v / max * chartH).toFloat()
                val x = margin + slot * i + slot * 0.18f
                val w = slot * 0.64f
                canvas.drawRoundRect(x, y + 10f + (chartH - h), x + w, y + 10f + chartH, 3f, 3f, if (v == max && v > 0) fill(RED) else barP)
                if (v > 0) kgText(v).let { t -> text(t, margin + slot * i + (slot - minOf(top.measureText(t), slot)) / 2, y + 8f + (chartH - h), slot, top) }
                text(labels[i], margin + slot * i + 2f, y + chartH + 22f, slot - 4f, low)
            }
            y += chartH + 34f
        }

        private fun stamp() {
            ensure(96f)
            val cx = width - margin - 40f
            val cy = y + 40f
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = RED; style = Paint.Style.STROKE; strokeWidth = 2.5f }
            canvas.save()
            canvas.rotate(-8f, cx, cy)
            canvas.drawCircle(cx, cy, 36f, ring)
            canvas.drawCircle(cx, cy, 31f, ring.apply { strokeWidth = 0.8f })
            val p = paint(RED, 11f, sora).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText("RECCON", cx, cy + 4f, p)
            canvas.drawText(context.getString(R.string.report_signed_by), cx, cy - 12f, paint(RED, 6f, outfitBold).apply { textAlign = Paint.Align.CENTER })
            canvas.restore()
            y += 90f
        }

        /** Lays the whole report out and returns the page count. */
        fun render(): Int {
            val period = report.period
            val totals = reportTotals(report)
            val buckets = reportBuckets(period)
            val labels = bucketLabels(context, period, buckets)
            newPage()

            // Totals cards.
            val cards = listOf(
                R.string.report_summary_kg to kgText(totals.kg) + " kg",
                R.string.report_summary_collection_total to moneyText(totals.collectionTotal),
                R.string.report_summary_collectors to totals.collectors.toString(),
                R.string.report_summary_labor_days to totals.laborDays.toString()
            )
            val gap = 8f
            val cw = (width - 2 * margin - gap * 3) / 4
            cards.forEachIndexed { i, (label, value) ->
                val x = margin + i * (cw + gap)
                canvas.drawRoundRect(x, y, x + cw, y + 46f, 8f, 8f, fill(PAPER))
                text(context.getString(label), x + 8f, y + 16f, cw - 16f, paint(MUTED, 8f, outfit))
                text(value, x + 8f, y + 36f, cw - 16f, paint(INK, 14f, sora))
            }
            y += 62f

            section(
                context.getString(
                    when (period.kind) {
                        ReportKind.Weekly -> R.string.report_kg_by_day
                        ReportKind.Monthly -> R.string.report_kg_by_week
                        ReportKind.Annual -> R.string.report_kg_by_month
                    }
                )
            )
            bars(labels, bucketKg(report))

            // Prices applied (history of prices in the period).
            val prices = priceUses(report.collections)
            if (prices.isNotEmpty()) {
                section(context.getString(R.string.report_prices_used))
                table(
                    listOf(Column(context.getString(R.string.report_col_feeding), 3f, false), Column(context.getString(R.string.report_col_price_kg), 2f), Column(context.getString(R.string.report_col_kg), 2f)),
                    prices.map { listOf(feedingText(context, it.feeding), moneyText(it.price.toDouble()), kgText(it.kg)) },
                    null
                )
            }

            // Collectors table (legacy: per collector and feeding).
            section(context.getString(R.string.report_by_collector))
            val lines = collectorLines(report)
            if (lines.isEmpty()) {
                text(context.getString(R.string.report_no_data), margin, y + 10f, width - 2 * margin, paint(MUTED, 9f, outfit))
                y += 24f
            } else {
                val cols = listOf(Column(context.getString(R.string.report_col_no), 1.2f, false), Column(context.getString(R.string.report_col_name), 5f, false)) +
                    labels.map { Column(it, if (period.kind == ReportKind.Annual) 1.6f else 2f) } +
                    listOf(Column(context.getString(R.string.report_col_total_kg), 2.4f), Column(context.getString(R.string.report_col_price_kg), 2.2f), Column(context.getString(R.string.report_col_to_pay), 3.2f))
                table(
                    cols,
                    lines.mapIndexed { i, l ->
                        listOf((i + 1).toString(), l.name) + l.kgByBucket.map { if (it == 0.0) "-" else kgText(it) } +
                            listOf(kgText(l.kg), moneyText(l.price.toDouble()), moneyText(l.total))
                    },
                    listOf("", context.getString(R.string.report_total_general)) + bucketKg(report).map { kgText(it) } +
                        listOf(kgText(totals.kg), "", moneyText(totals.collectionTotal))
                )
            }

            // Monthly and annual: money per week or month.
            if (period.kind != ReportKind.Weekly) {
                section(context.getString(if (period.kind == ReportKind.Monthly) R.string.report_summary_by_week else R.string.report_summary_by_month))
                val kg = bucketKg(report)
                val money = bucketMoney(report)
                table(
                    listOf(Column(context.getString(R.string.report_by_bucket), 3f, false), Column(context.getString(R.string.report_col_kg), 2f), Column(context.getString(R.string.report_col_to_pay), 3f)),
                    labels.indices.map { listOf(labels[it] + " (" + buckets[it].start.drop(5) + " / " + buckets[it].end.drop(5) + ")", kgText(kg[it]), moneyText(money[it])) },
                    null
                )
            }

            // Jornales.
            section(context.getString(R.string.report_labor_section))
            val labor = laborLines(report.labor)
            if (labor.isEmpty()) {
                text(context.getString(R.string.report_no_data), margin, y + 10f, width - 2 * margin, paint(MUTED, 9f, outfit))
                y += 24f
            } else {
                table(
                    listOf(
                        Column(context.getString(R.string.report_col_activity), 3f, false), Column(context.getString(R.string.report_col_worker), 3f, false),
                        Column(context.getString(R.string.report_col_days), 1.5f), Column(context.getString(R.string.report_col_value), 2f), Column(context.getString(R.string.report_col_total), 2.4f)
                    ),
                    labor.map { listOf(it.activity, it.workerName, it.days.toString(), moneyText(it.price.toDouble()), moneyText(it.total)) },
                    listOf(context.getString(R.string.report_total_general), "", totals.laborDays.toString(), "", moneyText(totals.laborTotal))
                )
            }

            // Grand total and the stamp.
            ensure(60f)
            canvas.drawRoundRect(margin, y, width - margin, y + 36f, 8f, 8f, fill(INK))
            text(context.getString(R.string.report_summary_grand_total), margin + 14f, y + 23f, 200f, paint(PAPER, 10f, outfitBold))
            text(moneyText(totals.grandTotal), width - margin - 220f, y + 24f, 206f, paint(YELLOW, 16f, sora), right = true)
            y += 52f
            stamp()
            closePage()
            return pageNo
        }
    }
}
