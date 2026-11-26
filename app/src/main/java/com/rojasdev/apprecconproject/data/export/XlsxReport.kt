package com.rojasdev.apprecconproject.data.export

import android.content.Context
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

/** The three sheets of PlantillaExcel: the collectors table (legacy columns), "Jornales" and "Resumen". */
internal fun reportSheets(context: Context, report: Report): List<XSheet> {
    fun s(id: Int, vararg args: Any): String = context.getString(id, *args)
    val period = report.period
    val buckets = reportBuckets(period)
    val labels = bucketLabels(context, period, buckets)
    val totals = reportTotals(report)
    val processed = s(R.string.report_processed, processedText(report))

    // Sheet 1: title, No., Nombre, one column per bucket, Total KG, Precio por KG, Total a pagar, Alimentación.
    val lines = collectorLines(report)
    val lastCol = 2 + buckets.size + 3
    val head = listOf(s(R.string.report_col_no), s(R.string.report_col_name)) + labels +
        listOf(s(R.string.report_col_total_kg), s(R.string.report_col_price_kg), s(R.string.report_col_to_pay), s(R.string.report_col_feeding))
    val rows = mutableListOf<List<XCell?>>()
    rows += listOf(XCell(s(R.string.report_xlsx_title, kindTitle(context, period.kind).uppercase(), period.start, period.end), XStyle.Title))
    rows += listOf(null)
    rows += head.map { XCell(it, XStyle.Header) }
    lines.forEachIndexed { i, l ->
        rows += listOf<XCell?>(XCell(i + 1), XCell(l.name)) + l.kgByBucket.map { XCell(it, XStyle.Kg) } +
            listOf(XCell(l.kg, XStyle.Kg), XCell(l.price, XStyle.Money), XCell(l.total, XStyle.Money), XCell(feedingText(context, l.feeding)))
    }
    rows += listOf<XCell?>(XCell(null, XStyle.TotalLabel), XCell(s(R.string.report_total_general), XStyle.TotalLabel)) +
        bucketKg(report).map { XCell(it, XStyle.TotalKg) } +
        listOf(XCell(totals.kg, XStyle.TotalKg), XCell(null, XStyle.TotalLabel), XCell(totals.collectionTotal, XStyle.TotalMoney), XCell(null, XStyle.TotalLabel))
    rows += listOf(null)
    rows += listOf(XCell(processed, XStyle.Muted))
    val main = XSheet(
        name = s(
            when (period.kind) {
                ReportKind.Weekly -> R.string.report_sheet_weekly
                ReportKind.Monthly -> R.string.report_sheet_monthly
                ReportKind.Annual -> R.string.report_sheet_annual
            }
        ),
        rows = rows,
        widths = listOf(6.0, 28.0) + buckets.map { 9.0 } + listOf(11.0, 14.0, 16.0, 18.0),
        merges = listOf("A1:${columnName(lastCol)}1")
    )

    // Sheet 2: jornales.
    val labor = laborLines(report.labor)
    val laborRows = mutableListOf<List<XCell?>>()
    laborRows += listOf(XCell(s(R.string.report_sheet_labor), XStyle.Title))
    laborRows += listOf(null)
    laborRows += listOf(R.string.report_col_activity, R.string.report_col_worker, R.string.report_col_days, R.string.report_col_value, R.string.report_col_total)
        .map { XCell(s(it), XStyle.Header) }
    labor.forEach { laborRows += listOf(XCell(it.activity), XCell(it.workerName), XCell(it.days), XCell(it.price, XStyle.Money), XCell(it.total, XStyle.Money)) }
    laborRows += listOf(XCell(s(R.string.report_total_general), XStyle.TotalLabel), XCell(null, XStyle.TotalLabel), XCell(totals.laborDays, XStyle.TotalLabel), XCell(null, XStyle.TotalLabel), XCell(totals.laborTotal, XStyle.TotalMoney))
    laborRows += listOf(null)
    laborRows += listOf(XCell(processed, XStyle.Muted))
    val laborSheet = XSheet(s(R.string.report_sheet_labor), laborRows, listOf(24.0, 28.0, 10.0, 14.0, 16.0), listOf("A1:E1"))

    // Sheet 3: summary.
    val sum = mutableListOf<List<XCell?>>()
    sum += listOf(XCell(s(R.string.report_sheet_summary), XStyle.Title))
    sum += listOf(XCell(periodLabel(context, period), XStyle.Muted))
    sum += listOf(null)
    sum += listOf(XCell(s(R.string.report_summary_collectors), XStyle.Bold), XCell(totals.collectors))
    sum += listOf(XCell(s(R.string.report_summary_kg), XStyle.Bold), XCell(totals.kg, XStyle.Kg))
    sum += listOf(XCell(s(R.string.report_summary_collection_total), XStyle.Bold), XCell(totals.collectionTotal, XStyle.Money))
    sum += listOf(XCell(s(R.string.report_summary_labor_days), XStyle.Bold), XCell(totals.laborDays))
    sum += listOf(XCell(s(R.string.report_summary_labor_total), XStyle.Bold), XCell(totals.laborTotal, XStyle.Money))
    sum += listOf(XCell(s(R.string.report_summary_grand_total), XStyle.TotalLabel), XCell(totals.grandTotal, XStyle.TotalMoney))
    sum += listOf(null)
    sum += listOf(XCell(s(R.string.report_prices_used), XStyle.Header), XCell(s(R.string.report_col_price_kg), XStyle.Header), XCell(s(R.string.report_col_kg), XStyle.Header))
    priceUses(report.collections).forEach { sum += listOf(XCell(feedingText(context, it.feeding)), XCell(it.price, XStyle.Money), XCell(it.kg, XStyle.Kg)) }
    sum += listOf(null)
    sum += listOf(XCell(s(R.string.report_by_bucket), XStyle.Header), XCell(s(R.string.report_col_kg), XStyle.Header), XCell(s(R.string.report_col_to_pay), XStyle.Header))
    val kg = bucketKg(report)
    val money = bucketMoney(report)
    labels.forEachIndexed { i, l -> sum += listOf(XCell(l), XCell(kg[i], XStyle.Kg), XCell(money[i], XStyle.Money)) }
    sum += listOf(null)
    sum += listOf(XCell(processed, XStyle.Muted))
    val summary = XSheet(s(R.string.report_sheet_summary), sum, listOf(34.0, 16.0, 16.0), listOf("A1:C1"))

    return listOf(main, laborSheet, summary)
}
