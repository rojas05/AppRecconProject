package com.rojasdev.apprecconproject.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.Report
import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.domain.model.bucketKg
import com.rojasdev.apprecconproject.domain.model.bucketLabor
import com.rojasdev.apprecconproject.domain.model.bucketMoney
import com.rojasdev.apprecconproject.domain.model.CollectorLine
import com.rojasdev.apprecconproject.domain.model.collectorLines
import com.rojasdev.apprecconproject.domain.model.feedingSubtotals
import com.rojasdev.apprecconproject.domain.model.laborLines
import com.rojasdev.apprecconproject.domain.model.priceUses
import com.rojasdev.apprecconproject.domain.model.reportBuckets
import com.rojasdev.apprecconproject.domain.model.reportTotals
import java.io.OutputStream

private val GREEN = Color.parseColor("#065C19")
private val GREEN_SOFT = Color.parseColor("#E3F2E1")
private val YELLOW = Color.parseColor("#FACC15")
private val YELLOW_SOFT = Color.parseColor("#FFFBEA")
private val GOLD = Color.parseColor("#735C00")
private val PAPER = Color.parseColor("#F7F3EC")
private val INK = Color.parseColor("#0F1C12")
private val MUTED = Color.parseColor("#475569")
private val HAIRLINE = Color.parseColor("#E8E2D6")
private val BASELINE = Color.parseColor("#CFC7B8")
private val RED = Color.parseColor("#A60E18")

/** Last y a table or block may reach: the signed footer with the stamp needs the rest of the last page. */
private const val CONTENT_BOTTOM = 696f

/** A4 report (PlantillaPDF) drawn with the platform [PdfDocument]: header, cards, bars, tables, signed footer. */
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

    private class Column(val title: String, val weight: Float, val right: Boolean = true, val bold: Boolean = false)

    private class Renderer(val context: Context, val report: Report, val total: Int, val doc: PdfDocument) {
        private val width = 595
        private val height = 842
        private val margin = 40f
        private val inner = width - 2 * margin

        private fun font(id: Int, fallback: Typeface) = ResourcesCompat.getFont(context, id) ?: fallback
        private val sora = font(R.font.sora_bold, Typeface.DEFAULT_BOLD)
        private val fredoka = font(R.font.fredoka_bold, Typeface.DEFAULT_BOLD)
        private val outfit = font(R.font.outfit_regular, Typeface.DEFAULT)
        private val outfitBold = font(R.font.outfit_bold, Typeface.DEFAULT_BOLD)

        private lateinit var page: PdfDocument.Page
        private lateinit var canvas: Canvas
        private var pageNo = 0
        private var y = 0f

        private fun paint(color: Int, size: Float, face: Typeface) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = face
        }

        private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

        private fun stroke(color: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; style = Paint.Style.STROKE; strokeWidth = w
        }

        /** Draws [s] inside [w], shrinking the size when it does not fit. */
        private fun text(s: String, x: Float, baseline: Float, w: Float, p: Paint, right: Boolean = false, center: Boolean = false) {
            val original = p.textSize
            while (p.measureText(s) > w && p.textSize > 5f) p.textSize -= 0.5f
            val at = when {
                right -> x + w - p.measureText(s)
                center -> x + (w - p.measureText(s)) / 2
                else -> x
            }
            canvas.drawText(s, at, baseline, p)
            p.textSize = original
        }

        /** A wrapped paragraph; [draw] places it with its top-left corner at ([x], [top]). */
        private inner class Paragraph(s: String, w: Float, p: TextPaint, spacing: Float) {
            // "$ 50.000" never breaks after the sign.
            private val text = s.replace("$ ", "$ ")
            private val layout = StaticLayout.Builder.obtain(text, 0, text.length, p, w.toInt()).setLineSpacing(0f, spacing).build()
            val height: Float get() = layout.height.toFloat()
            fun draw(x: Float, top: Float) {
                canvas.save()
                canvas.translate(x, top)
                layout.draw(canvas)
                canvas.restore()
            }
        }

        private fun stripes(top: Float, red: Float, green: Float, gap: Float): Float {
            canvas.drawRect(margin, top, width - margin, top + red, fill(RED))
            canvas.drawRect(margin, top + red + gap, width - margin, top + red + gap + green, fill(GREEN))
            return top + red + gap + green
        }

        private fun newPage() {
            if (pageNo > 0) closePage(false)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, pageNo).create())
            canvas = page.canvas
            val title = kindTitle(context, report.period.kind)
            val period = periodLabel(context, report.period)
            if (pageNo == 1) {
                val top = 36f
                drawLogo(context, canvas, margin, top, 38f, 41f)
                text("Reccon", margin + 48f, top + 24f, 200f, paint(RED, 24f, fredoka))
                text(context.getString(R.string.report_brand_tag), margin + 48f, top + 38f, 220f, paint(MUTED, 8.5f, outfit).apply { letterSpacing = 0.14f })
                text(title, margin + 260f, top + 17f, inner - 260f, paint(INK, 13.5f, sora), right = true)
                text(period, margin + 260f, top + 33f, inner - 260f, paint(MUTED, 9.75f, outfit), right = true)
                y = stripes(top + 53f, 4.5f, 2.25f, 2.25f) + 18f
            } else {
                text("Reccon", margin, 40f, 120f, paint(RED, 14f, fredoka))
                text("$title · $period", margin + 120f, 40f, inner - 120f, paint(MUTED, 9f, outfit), right = true)
                y = stripes(48f, 3f, 1.5f, 1.5f) + 18f
            }
        }

        private fun closePage(last: Boolean) {
            val p = paint(MUTED, 8.25f, outfit)
            val footer = context.getString(R.string.report_footer_processed, processedText(report), pageNo, total)
            if (!last) {
                canvas.drawLine(margin, height - 38f, width - margin, height - 38f, stroke(HAIRLINE, 1f))
                text(footer, margin, height - 24f, inner, p)
            } else {
                val stampW = 72f
                val stampTop = height - 40f - ReportStamp.heightFor(stampW)
                canvas.drawLine(margin, stampTop - 8f, width - margin, stampTop - 8f, stroke(HAIRLINE, 1f))
                text(footer, margin, height - 42f, 330f, p)
                val signedX = width - margin - stampW - 10f
                context.getString(R.string.report_footer_signed).split("\n").forEachIndexed { i, line ->
                    text(line, signedX - 80f, height - 54f + i * 11f, 80f, p, right = true)
                }
                ReportStamp.draw(canvas, context, width - margin - stampW, stampTop, stampW)
            }
            doc.finishPage(page)
        }

        private fun ensure(h: Float) {
            if (y + h > CONTENT_BOTTOM) newPage()
        }

        private fun section(title: String, color: Int) {
            ensure(46f)
            text(title, margin, y + 10.5f, inner, paint(color, 10.5f, sora))
            y += 20f
        }

        private fun noData() {
            text(context.getString(R.string.report_no_data), margin, y + 10f, inner, paint(MUTED, 9f, outfit))
            y += 24f
        }

        private fun table(
            columns: List<Column>,
            rows: List<List<String>>,
            totalRow: List<String>?,
            headerBg: Int,
            headerFg: Int = Color.WHITE,
            zebra: Int = PAPER,
            subtotals: List<List<String>> = emptyList()
        ) {
            val sum = columns.sumOf { it.weight.toDouble() }.toFloat()
            val xs = columns.runningFold(margin) { acc, c -> acc + inner * c.weight / sum }
            val rowH = 17f
            fun drawRow(cells: List<String>, bg: Int?, color: Int, face: (Column) -> Typeface, size: Float) {
                bg?.let { canvas.drawRect(margin, y, margin + inner, y + rowH, fill(it)) }
                cells.forEachIndexed { i, s ->
                    text(s, xs[i] + 4f, y + 11.5f, xs[i + 1] - xs[i] - 8f, paint(color, size, face(columns[i])), columns[i].right)
                }
                y += rowH
            }
            fun header() = drawRow(columns.map { it.title }, headerBg, headerFg, { outfitBold }, 8.25f)
            ensure(rowH * 3)
            header()
            rows.forEachIndexed { i, r ->
                if (y + rowH > CONTENT_BOTTOM) {
                    newPage()
                    header()
                }
                drawRow(r, if (i % 2 == 1) zebra else null, INK, { if (it.bold) outfitBold else outfit }, 8.5f)
            }
            ensure(rowH * (subtotals.size + 1))
            subtotals.forEach { drawRow(it, null, GREEN, { outfitBold }, 8.5f) }
            totalRow?.let {
                ensure(rowH)
                canvas.drawRect(margin, y, margin + inner, y + 1.5f, fill(GREEN))
                drawRow(it, GREEN_SOFT, INK, { outfitBold }, 8.5f)
            }
            y += 14f
        }

        private fun card(x: Float, w: Float, label: String, value: String, color: Int) {
            canvas.drawRoundRect(x, y, x + w, y + 40f, 9f, 9f, fill(Color.WHITE))
            canvas.drawRoundRect(x + 0.4f, y + 0.4f, x + w - 0.4f, y + 39.6f, 9f, 9f, stroke(HAIRLINE, 0.75f))
            text(label, x + 9f, y + 15f, w - 18f, paint(MUTED, 8.25f, outfit))
            text(value, x + 9f, y + 32f, w - 18f, paint(color, 14.25f, sora))
        }

        /** Bars of [kg] on a grey hairline: only the tallest is labelled when [topOnly], else every bar. Returns the chart height. */
        private fun bars(title: String, labels: List<String>, kg: List<Double>, w: Float, topOnly: Boolean): Float {
            val chartH = 68f
            text(title, margin, y + 10f, w, paint(INK, 9.75f, sora))
            val base = y + 18f + 14f + chartH
            val slot = w / kg.size
            val max = (kg.maxOrNull() ?: 0.0).takeIf { it > 0 } ?: 1.0
            val top = paint(INK, 7f, outfitBold)
            val low = paint(MUTED, 7f, outfit)
            kg.forEachIndexed { i, v ->
                val h = (v / max * chartH).toFloat()
                val x = margin + slot * i
                if (v > 0) {
                    canvas.drawRoundRect(x + slot * 0.19f, base - h, x + slot * 0.81f, base, 2f, 2f, fill(RED))
                    if (!topOnly || v == max) text(if (slot < 30f) wholeKgText(v) else kgText(v), x, base - h - 3f, slot, top, center = true)
                }
                text(labels[i], x, base + 10f, slot, low, center = true)
            }
            canvas.drawLine(margin, base, margin + w, base, stroke(BASELINE, 0.75f))
            return base + 14f - y
        }

        private fun statusText(pending: Boolean) =
            context.getString(if (pending) R.string.report_status_pending else R.string.report_status_paid)

        /** Name with its feeding, so a collector working with and without feeding never shows two identical rows. */
        private fun lineName(l: CollectorLine) = l.name + " · " + feedingShort(l.feeding)

        private fun feedingShort(feeding: String) =
            context.getString(if (feeding == "yes") R.string.report_feeding_short_yes else R.string.report_feeding_short_no)

        private fun subtotalLabel(feeding: String) =
            context.getString(R.string.report_subtotal_feeding, feedingShort(feeding).uppercase())

        /** Jornales per worker with their Estado (all three reports). */
        private fun laborTable(title: Int) {
            section(context.getString(title), GOLD)
            val laborSummary = laborLines(report.labor)
            if (laborSummary.isEmpty()) return noData()
            val totals = reportTotals(report)
            table(
                listOf(
                    Column(context.getString(R.string.report_col_worker), 3f, false), Column(context.getString(R.string.report_col_activity), 3f, false),
                    Column(context.getString(R.string.report_col_days), 1.5f), Column(context.getString(R.string.report_col_value), 2f),
                    Column(context.getString(R.string.report_col_total), 2.4f, bold = true), Column(context.getString(R.string.report_col_status), 2f, false)
                ),
                laborSummary.map { listOf(it.workerName, it.activity, it.days.toString(), moneyText(it.price.toDouble()), moneyText(it.total), statusText(it.pending)) },
                listOf(context.getString(R.string.report_total_general), "", totals.laborDays.toString(), "", moneyText(totals.laborTotal), ""),
                YELLOW,
                INK,
                YELLOW_SOFT
            )
        }

        /** Lays the whole report out and returns the page count. */
        fun render(): Int {
            val period = report.period
            val kind = period.kind
            val totals = reportTotals(report)
            val buckets = reportBuckets(period)
            val labels = bucketLabels(context, period, buckets)
            val kg = bucketKg(report)
            val lines = collectorLines(report)
            // ponytail: subtotals only when both feedings exist; with one they would repeat TOTAL GENERAL.
            val subtotals = feedingSubtotals(lines).takeIf { it.size > 1 }.orEmpty()
            val prices = priceUses(report.collections)
            val laborSummary = laborLines(report.labor)
            val range = { a: String, b: String -> context.getString(R.string.report_period_range, a, b) }
            newPage()

            // Summary cards.
            val weekly = kind == ReportKind.Weekly
            val cards = if (weekly) listOf(
                Triple(R.string.report_summary_kg, kgText(totals.kg) + " kg", RED),
                Triple(R.string.report_summary_collection_total, moneyText(totals.collectionTotal), INK),
                Triple(R.string.report_summary_collectors, totals.collectors.toString(), INK),
                Triple(R.string.report_summary_labor_days, totals.laborDays.toString(), GOLD)
            ) else listOf(
                Triple(R.string.report_summary_kg, kgText(totals.kg) + " kg", RED),
                Triple(R.string.report_pdf_card_collection, moneyText(totals.collectionTotal), INK),
                Triple(R.string.report_pdf_card_labor, context.getString(R.string.report_pdf_jornales_value, totals.laborDays, moneyText(totals.laborTotal)), GOLD),
                Triple(R.string.report_pdf_card_total_paid, moneyText(totals.paidTotal), GREEN)
            )
            val gap = 7.5f
            val cw = (inner - gap * 3) / 4
            cards.forEachIndexed { i, (label, value, color) -> card(margin + i * (cw + gap), cw, context.getString(label), value, color) }
            y += 40f + 16f

            // Bars next to the price note (weekly) or the price box (monthly and annual).
            ensure(118f)
            val chartW = if (kind == ReportKind.Annual) 290f else 225f
            val chartTitle = context.getString(
                when (kind) {
                    ReportKind.Weekly -> R.string.report_kg_by_day
                    ReportKind.Monthly -> R.string.report_kg_by_week
                    ReportKind.Annual -> R.string.report_kg_by_month
                }
            )
            val barLabels = if (kind == ReportKind.Monthly) buckets.map { barDayRange(it.start, it.end, range) } else labels
            val chartH = bars(chartTitle, barLabels, kg, chartW, topOnly = weekly)
            var sideH = 0f
            val sideX = margin + chartW + 20f
            val sideW = margin + inner - sideX
            val byFeeding = prices.groupBy { it.feeding }
            val feedings = listOf("yes", "no").filter { it in byFeeding }
            if (weekly) {
                if (feedings.isNotEmpty()) {
                    val items = feedings.joinToString(context.getString(R.string.report_pdf_price_and)) { f ->
                        context.getString(
                            R.string.report_pdf_price_item,
                            byFeeding.getValue(f).sortedBy { it.from }.joinToString(" / ") { moneyText(it.price.toDouble()) },
                            feedingText(context, f).lowercase()
                        )
                    }
                    val note = Paragraph(context.getString(R.string.report_pdf_price_sentence, items), sideW, paint(MUTED, 9f, outfit), 1.3f)
                    note.draw(sideX, y + chartH - 8f - note.height)
                }
            } else {
                val until = { d: String -> context.getString(R.string.report_pdf_price_until, d) }
                val since = { d: String -> context.getString(R.string.report_pdf_price_since, d) }
                val rows = feedings.map { f ->
                    Paragraph(feedingText(context, f) + ": " + priceRangeText(byFeeding.getValue(f), until, since), sideW - 20f, paint(INK, 9f, outfit), 1.3f)
                } + listOfNotNull(
                    laborSummary.takeIf { it.isNotEmpty() }?.let {
                        Paragraph(context.getString(R.string.report_pdf_labor_rates, laborRatesText(it)), sideW - 20f, paint(GOLD, 9f, outfit), 1.3f)
                    }
                )
                val boxTitle = context.getString(if (kind == ReportKind.Monthly) R.string.report_pdf_prices_month else R.string.report_pdf_prices_year)
                if (rows.isNotEmpty()) {
                    val boxH = 10f + 16f + rows.sumOf { it.height.toDouble() }.toFloat() + 3f * rows.size + 6f
                    canvas.drawRoundRect(sideX + 0.4f, y + 4f, sideX + sideW - 0.4f, y + 4f + boxH, 9f, 9f, stroke(HAIRLINE, 0.75f))
                    text(boxTitle, sideX + 10f, y + 4f + 17f, sideW - 20f, paint(INK, 9.75f, sora))
                    var at = y + 4f + 24f
                    rows.forEach { it.draw(sideX + 10f, at); at += it.height + 3f }
                    sideH = 4f + boxH
                }
            }
            y += maxOf(chartH, sideH) + 14f

            val perCollectorTitle = context.getString(R.string.report_by_collector)
            if (weekly) {
                section(perCollectorTitle, GREEN)
                if (lines.isEmpty()) noData() else {
                    val cols = listOf(Column(context.getString(R.string.report_col_no), 1f, false), Column(context.getString(R.string.report_pdf_col_collector), 6.4f, false)) +
                        labels.map { Column(it, 1.6f) } +
                        listOf(
                            Column(context.getString(R.string.report_pdf_col_total_kg), 2.3f, bold = true),
                            Column(context.getString(R.string.report_pdf_col_price_kg), 2.2f),
                            Column(context.getString(R.string.report_col_to_pay), 3f, bold = true),
                            Column(context.getString(R.string.report_col_status), 2.4f, false)
                        )
                    table(
                        cols,
                        lines.mapIndexed { i, l ->
                            listOf((i + 1).toString(), lineName(l)) + l.kgByBucket.map { if (it == 0.0) "-" else kgText(it) } +
                                listOf(kgText(l.kg), moneyText(l.price.toDouble()), moneyText(l.total), statusText(l.pending))
                        },
                        listOf("", context.getString(R.string.report_total_general)) + kg.map { kgText(it) } +
                            listOf(kgText(totals.kg), "", moneyText(totals.collectionTotal), ""),
                        GREEN,
                        subtotals = subtotals.map { s ->
                            listOf("", subtotalLabel(s.feeding)) + s.kgByBucket.map { if (it == 0.0) "-" else kgText(it) } +
                                listOf(kgText(s.kg), moneyText(s.price.toDouble()), moneyText(s.total), "")
                        }
                    )
                }
            } else {
                // Monthly and annual: one summary row per week or month, then the compact collectors table.
                val labor = bucketLabor(report)
                val money = bucketMoney(report)
                val monthly = kind == ReportKind.Monthly
                section(context.getString(if (monthly) R.string.report_summary_by_week else R.string.report_summary_by_month), GREEN)
                table(
                    listOf(
                        Column(context.getString(if (monthly) R.string.report_pdf_col_week else R.string.report_pdf_col_month), 3.4f, false),
                        Column(context.getString(R.string.report_col_kg), 1.8f),
                        Column(context.getString(R.string.report_pdf_col_collection_pay), 2.4f),
                        Column(context.getString(R.string.report_col_days), 1.5f),
                        Column(context.getString(R.string.report_pdf_col_labor_pay), 2.4f),
                        Column(context.getString(R.string.report_pdf_col_paid_total), 2.4f, bold = true)
                    ),
                    buckets.indices.map { i ->
                        val name = if (monthly) weekShortLabel(buckets[i].start, buckets[i].end, range) else monthName(buckets[i].start)
                        listOf(name, kgText(kg[i]), moneyText(money[i]), labor[i].days.toString(), moneyText(labor[i].amount), moneyText(money[i] + labor[i].amount))
                    },
                    listOf(
                        context.getString(if (monthly) R.string.report_pdf_total_month else R.string.report_pdf_total_year),
                        kgText(totals.kg), moneyText(totals.collectionTotal), totals.laborDays.toString(), moneyText(totals.laborTotal), moneyText(totals.grandTotal)
                    ),
                    GREEN
                )
                section(context.getString(if (monthly) R.string.report_pdf_collectors_month else R.string.report_pdf_collectors_year), RED)
                if (lines.isEmpty()) noData() else {
                    val repeated = lines.groupingBy { it.collectorId }.eachCount()
                    table(
                        listOf(
                            Column(context.getString(R.string.report_col_no), 1f, false),
                            Column(context.getString(R.string.report_pdf_col_collector), 5f, false),
                            Column(context.getString(R.string.report_col_kg), 1.8f),
                            Column(context.getString(R.string.report_pdf_col_price_kg), 2f),
                            Column(context.getString(R.string.report_pdf_col_paid), 2.4f, bold = true),
                            Column(context.getString(R.string.report_col_status), 2.2f, false)
                        ),
                        lines.mapIndexed { i, l ->
                            val name = if ((repeated[l.collectorId] ?: 0) > 1) lineName(l) else l.name
                            listOf((i + 1).toString(), name, kgText(l.kg), moneyText(l.price.toDouble()), moneyText(l.total), statusText(l.pending))
                        },
                        listOf("", context.getString(R.string.report_total_general), kgText(totals.kg), "", moneyText(totals.collectionTotal), ""),
                        RED,
                        subtotals = subtotals.map { s -> listOf("", subtotalLabel(s.feeding), kgText(s.kg), moneyText(s.price.toDouble()), moneyText(s.total), "") }
                    )
                }
            }

            laborTable(
                when (kind) {
                    ReportKind.Weekly -> R.string.report_pdf_labor_week
                    ReportKind.Monthly -> R.string.report_pdf_labor_month
                    ReportKind.Annual -> R.string.report_pdf_labor_year
                }
            )

            // The signed footer (with the stamp) lives on the last page.
            if (y > CONTENT_BOTTOM) newPage()
            closePage(true)
            return pageNo
        }
    }
}
