package com.rojasdev.apprecconproject.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.Report
import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.domain.model.bucketKg
import com.rojasdev.apprecconproject.domain.model.bucketLabor
import com.rojasdev.apprecconproject.domain.model.collectorLines
import com.rojasdev.apprecconproject.domain.model.feedingSubtotals
import com.rojasdev.apprecconproject.domain.model.laborBucketLines
import com.rojasdev.apprecconproject.domain.model.laborLines
import com.rojasdev.apprecconproject.domain.model.parseDay
import com.rojasdev.apprecconproject.domain.model.priceUses
import com.rojasdev.apprecconproject.domain.model.reportBuckets
import com.rojasdev.apprecconproject.domain.model.reportTotals
import java.io.ByteArrayOutputStream
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the workbook needs from Android, so [buildReportSheets] stays a pure function. */
internal class XlsxTexts(
    val str: (Int, Array<out Any>) -> String,
    val periodLabel: String,
    /** Short column titles of the buckets ("Lun", "Sem 2", "Ene"). */
    val shortLabels: List<String>,
    val feeding: (String) -> String
) {
    fun s(id: Int, vararg args: Any): String = str(id, args)
}

private val INK = "0F172A"
private const val GREEN = "065C19"
private const val RED = "A60E18"
private const val ZEBRA = "F7F3EC"
private const val ZEBRA_YELLOW = "FFFBEA"
private const val TOTAL = "FFF4C7"
private const val YELLOW = "FACC15"

private val WORDMARK = XStyle(font = XFont(bold = true, size = 20, color = RED))
private val PERIOD = XStyle(font = XFont(size = 10, color = "475569"), align = XAlign.Right)
private val BODY_FONT = XFont(color = INK)
private val TOTAL_FONT = XFont(bold = true, color = INK)

private fun body(zebra: String?, num: XNum = XNum.General, align: XAlign? = null) =
    XStyle(font = BODY_FONT, fill = zebra, num = num, align = align, border = true)

private fun total(num: XNum = XNum.General, align: XAlign? = null) =
    XStyle(font = TOTAL_FONT, fill = TOTAL, num = num, align = align, border = true)

private fun head(text: String, fill: String, ink: String, right: Boolean) =
    XCell(text, XStyle(font = XFont(bold = true, color = ink), fill = fill, align = if (right) XAlign.Right else XAlign.Left, border = true, wrap = true))

private fun greenHead(text: String, right: Boolean) = head(text, GREEN, "FFFFFF", right)
private fun yellowHead(text: String, right: Boolean) = head(text, YELLOW, "0F1C12", right)

private fun zebra(row: Int, tint: String) = if (row % 2 == 0) null else tint

private val spanish: Locale = Locale.forLanguageTag("es-CO")

/** "Lunes", "Miércoles"… */
private fun dayName(date: String) =
    DateTimeFormatter.ofPattern("EEEE", spanish).format(parseDay(date)).replaceFirstChar { it.titlecase(spanish) }

/** The first two rows of every sheet: logo and wordmark, title (and period/farm on the right), then red and green stripes. */
private fun brandRows(
    t: XlsxTexts,
    cols: Int,
    wordmarkCol: Int,
    wordmarkIndent: Int,
    titleCol: Int,
    title: String,
    right: String?,
    redCols: Int
): List<List<XCell?>> {
    val top = arrayOfNulls<XCell>(cols)
    top[wordmarkCol] = XCell(t.s(R.string.xlsx_brand), WORDMARK.copy(indent = wordmarkIndent))
    top[titleCol] = XCell(title, XStyle.Title)
    if (right != null) top[cols - 1] = XCell(right, PERIOD) // the farm name goes here once it exists
    return listOf(top.toList(), List(cols) { XCell(null, XStyle(fill = if (it < redCols) RED else GREEN)) })
}

private fun bodyHeights(first: Int, last: Int) = (first..last).associateWith { 22.0 }

/** The three sheets of PlantillaExcel: the collectors table, "Jornales" and "Resumen". */
internal fun reportSheets(context: Context, report: Report, stampPng: ByteArray? = stampPng(context)): List<XSheet> {
    val period = report.period
    val texts = XlsxTexts(
        str = { id, args -> context.getString(id, *args) },
        periodLabel = periodLabel(context, period),
        shortLabels = bucketLabels(context, period, reportBuckets(period)),
        feeding = { feedingText(context, it) }
    )
    return buildReportSheets(texts, report, logoPng(context), stampPng)
}

/** The Reccon icon as a PNG, drawn at 4x of its on-screen size so it stays sharp. */
private fun logoPng(context: Context): ByteArray? {
    val drawable = ContextCompat.getDrawable(context, R.drawable.reccon_logo_mark) ?: return null
    val bitmap = Bitmap.createBitmap(LOGO_W * 4, LOGO_H * 4, Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, bitmap.width, bitmap.height)
    drawable.draw(Canvas(bitmap))
    return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
}

/** The Sello v5 stamp at twice its display width in the sheet (109 px), so it stays sharp when zoomed. */
private fun stampPng(context: Context): ByteArray =
    ByteArrayOutputStream().also { ReportStamp.bitmap(context, 218).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

private const val LOGO_W = 40
private const val LOGO_H = 44

internal fun buildReportSheets(t: XlsxTexts, report: Report, logoPng: ByteArray?, stampPng: ByteArray?): List<XSheet> {
    val period = report.period
    val buckets = reportBuckets(period)
    val totals = reportTotals(report)
    val weekly = period.kind == ReportKind.Weekly
    val year = period.start.take(4)
    val monthLabel = t.periodLabel.replaceFirstChar { it.lowercase(spanish) }
    val processed = XCell(t.s(R.string.xlsx_processed, processedText(report)), XStyle.Muted)

    fun images(stampCol: Int, stampRow: Int, stampOffsetX: Int = 0) = listOfNotNull(
        logoPng?.let { XImage(it, 0, 0, LOGO_W, LOGO_H, offsetXPx = 4, offsetYPx = 9) },
        stampPng?.let { XImage(it, stampCol, stampRow, 109, 136, rotationDeg = -6, offsetXPx = stampOffsetX) }
    )

    // Sheet 1: No., Nombre, one column per bucket, Total KG, Precio por KG, Total a pagar, Alimentación.
    val lines = collectorLines(report)
    val cols = 2 + buckets.size + 5
    val labels = if (weekly) buckets.map { dayName(it.start) } else t.shortLabels
    val title = when (period.kind) {
        ReportKind.Weekly -> t.s(R.string.xlsx_title_weekly, t.periodLabel)
        ReportKind.Monthly -> t.s(R.string.xlsx_title_monthly, monthLabel)
        ReportKind.Annual -> t.s(R.string.xlsx_title_annual, year)
    }
    val rows = brandRows(t, cols, 1, 0, 2, title, null, 2).toMutableList()
    val numberHeads = 2 until cols - 1
    rows += (listOf(R.string.report_col_no, R.string.report_col_name).map { t.s(it) } + labels +
        listOf(R.string.report_col_total_kg, R.string.report_col_price_kg, R.string.report_col_to_pay, R.string.report_col_feeding, R.string.report_col_status).map { t.s(it) })
        .mapIndexed { i, h -> greenHead(h, i in numberHeads) }
    fun status(pending: Boolean) = t.s(if (pending) R.string.report_status_pending else R.string.report_status_paid)
    lines.forEachIndexed { i, l ->
        val z = zebra(i, ZEBRA)
        rows += listOf<XCell?>(XCell(i + 1, body(z)), XCell(l.name, body(z))) + l.kgByBucket.map { XCell(it, body(z, XNum.Kg)) } +
            listOf(XCell(l.kg, body(z, XNum.Kg)), XCell(l.price, body(z, XNum.Money)), XCell(l.total, body(z, XNum.Money)), XCell(t.feeding(l.feeding), body(z)), XCell(status(l.pending), body(z)))
    }
    // ponytail: subtotals only when both feedings exist; with one they would repeat TOTAL GENERAL.
    feedingSubtotals(lines).takeIf { it.size > 1 }.orEmpty().forEach { s ->
        rows += listOf<XCell?>(XCell(null, total()), XCell(t.s(R.string.report_subtotal_feeding, t.feeding(s.feeding).uppercase()), total())) +
            s.kgByBucket.map { XCell(it, total(XNum.Kg)) } +
            listOf(XCell(s.kg, total(XNum.Kg)), XCell(s.price, total(XNum.Money)), XCell(s.total, total(XNum.Money)), XCell(null, total()), XCell(null, total()))
    }
    val totalRow = rows.size
    rows += listOf<XCell?>(XCell(null, total()), XCell(t.s(R.string.report_total_general), total())) +
        bucketKg(report).map { XCell(it, total(XNum.Kg)) } +
        listOf(XCell(totals.kg, total(XNum.Kg)), XCell(null, total()), XCell(totals.collectionTotal, total(XNum.Money)), XCell(null, total()), XCell(null, total()))
    rows += listOf(null)
    rows += listOf(processed)
    val main = XSheet(
        name = t.s(
            when (period.kind) {
                ReportKind.Weekly -> R.string.report_sheet_weekly
                ReportKind.Monthly -> R.string.report_sheet_monthly
                ReportKind.Annual -> R.string.report_sheet_annual
            }
        ),
        rows = rows,
        widths = listOf(6.6, 26.0) + buckets.map { if (weekly) 11.0 else 9.0 } + listOf(13.0, 15.0, 17.0, 18.0, 12.0),
        merges = listOf("C1:${columnName(cols - 2)}1"),
        rowHeights = mapOf(0 to 46.0, 1 to 6.0, 2 to 26.0) + bodyHeights(3, totalRow),
        images = images(cols - 2, totalRow + 1)
    )

    // Sheet 2: jornales per bucket.
    val laborCols = 3 + buckets.size + 4
    val laborTitle = when (period.kind) {
        ReportKind.Weekly -> t.s(R.string.xlsx_labor_title_range, t.periodLabel)
        ReportKind.Monthly -> t.s(R.string.xlsx_labor_title_of, monthLabel)
        ReportKind.Annual -> t.s(R.string.xlsx_labor_title_of, year)
    }
    val laborRows = brandRows(t, laborCols, 1, 0, 2, laborTitle, null, 2).toMutableList()
    laborRows += (listOf(R.string.report_col_no, R.string.report_col_worker, R.string.report_col_activity).map { t.s(it) } + t.shortLabels +
        listOf(R.string.xlsx_col_labor_days, R.string.xlsx_col_labor_value, R.string.report_col_to_pay, R.string.report_col_status).map { t.s(it) })
        .mapIndexed { i, h -> yellowHead(h, i >= 3) }
    laborBucketLines(report).forEachIndexed { i, l ->
        val z = zebra(i, ZEBRA_YELLOW)
        laborRows += listOf<XCell?>(XCell(i + 1, body(z)), XCell(l.line.workerName, body(z)), XCell(l.line.activity, body(z))) +
            l.daysByBucket.map { XCell(it.takeIf { d -> d != 0 }, body(z)) } +
            listOf(XCell(l.line.days, body(z)), XCell(l.line.price, body(z, XNum.Money)), XCell(l.line.total, body(z, XNum.Money)), XCell(status(l.line.pending), body(z)))
    }
    val laborTotalRow = laborRows.size
    laborRows += listOf<XCell?>(XCell(null, total()), XCell(t.s(R.string.report_total_general), total()), XCell(null, total())) +
        bucketLabor(report).map { XCell(it.days.takeIf { d -> d != 0 }, total()) } +
        listOf(XCell(totals.laborDays, total()), XCell(null, total()), XCell(totals.laborTotal, total(XNum.Money)), XCell(null, total()))
    laborRows += listOf(null)
    laborRows += listOf(processed)
    val laborSheet = XSheet(
        name = t.s(R.string.report_sheet_labor),
        rows = laborRows,
        widths = listOf(6.6, 21.0, 16.0) + buckets.map { 8.0 } + listOf(13.0, 15.0, 17.0, 12.0),
        merges = listOf("C1:${columnName(laborCols - 2)}1"),
        rowHeights = mapOf(0 to 46.0, 1 to 6.0, 2 to 26.0) + bodyHeights(3, laborTotalRow),
        images = images(laborCols - 1, laborTotalRow + 1)
    )

    // Sheet 3: Concepto | Valor | Detalle.
    val summaryTitle = when (period.kind) {
        ReportKind.Weekly -> R.string.xlsx_summary_title_weekly
        ReportKind.Monthly -> R.string.xlsx_summary_title_monthly
        ReportKind.Annual -> R.string.xlsx_summary_title_annual
    }
    val sum = brandRows(t, 3, 0, 5, 1, t.s(summaryTitle), t.periodLabel, 1).toMutableList()
    sum += listOf(
        greenHead(t.s(R.string.xlsx_col_concept), false),
        greenHead(t.s(R.string.xlsx_col_value), true),
        greenHead(t.s(R.string.xlsx_col_detail), false)
    )
    val collectorsText = if (totals.collectors == 1) t.s(R.string.xlsx_collectors_one) else t.s(R.string.xlsx_collectors_other, totals.collectors)
    val uses = priceUses(report.collections)
    val feedings = listOf("yes", "no").filter { f -> uses.any { it.feeding == f } }
    val activities = laborLines(report.labor).map { it.activity }.distinct().size
    val priceText = feedings.flatMap { f -> uses.filter { it.feeding == f }.map { it.price } }.distinct().joinToString(" / ") { moneyText(it.toDouble()) }
    fun both(whenBoth: Int, single: (String) -> String) = when (feedings.size) {
        2 -> t.s(whenBoth)
        1 -> single(feedings.single())
        else -> null
    }
    // Each row: concept, value (a number with its format, or text), detail.
    val table: List<Triple<String, Pair<Any?, XNum>, String?>> = listOf(
        Triple(
            t.s(R.string.xlsx_sum_kg), totals.kg to XNum.KgUnit,
            if (weekly) t.s(R.string.xlsx_detail_kg_weekly, collectorsText) else collectorsText
        ),
        Triple(t.s(R.string.xlsx_sum_collection), totals.collectionTotal to XNum.Money, both(R.string.xlsx_detail_feeding_both, t.feeding)),
        Triple(
            t.s(R.string.xlsx_sum_days), totals.laborDays to XNum.General,
            if (activities == 1) t.s(R.string.xlsx_activities_one) else t.s(R.string.xlsx_activities_other, activities)
        ),
        Triple(t.s(R.string.xlsx_sum_labor), totals.laborTotal to XNum.Money, t.s(R.string.xlsx_detail_labor_price)),
        Triple(t.s(R.string.xlsx_sum_price), priceText to XNum.General, both(R.string.xlsx_detail_price_both, t.feeding))
    )
    table.forEachIndexed { i, (concept, value, detail) ->
        val z = zebra(i, ZEBRA)
        sum += listOf(XCell(concept, body(z)), XCell(value.first, body(z, value.second, XAlign.Right)), XCell(detail, body(z)))
    }
    val sumTotalRow = sum.size
    sum += listOf(XCell(t.s(R.string.xlsx_sum_total), total()), XCell(totals.grandTotal, total(XNum.Money, XAlign.Right)), XCell(null, total()))
    sum += listOf(null)
    sum += listOf(processed)
    val summary = XSheet(
        name = t.s(R.string.report_sheet_summary),
        rows = sum,
        widths = listOf(24.0, 30.0, 40.0),
        rowHeights = mapOf(0 to 46.0, 1 to 6.0, 2 to 26.0) + bodyHeights(3, sumTotalRow),
        images = images(2, sumTotalRow + 1, stampOffsetX = 160)
    )

    return listOf(main, laborSheet, summary)
}
