package com.rojasdev.apprecconproject.data.export

import android.content.Context
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.ReportBucket
import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.domain.model.ReportPeriod
import com.rojasdev.apprecconproject.domain.model.STORED_DATE_TIME
import com.rojasdev.apprecconproject.domain.model.parseDay
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val spanish: Locale = Locale.forLanguageTag("es-CO")

internal fun kgText(value: Double): String = DecimalFormat("#,##0.0", DecimalFormatSymbols(spanish)).format(value)

internal fun moneyText(value: Double): String = "$ " + DecimalFormat("#,##0", DecimalFormatSymbols(spanish)).format(value)

private fun spanishFormat(pattern: String, date: String) =
    DateTimeFormatter.ofPattern(pattern, spanish).format(parseDay(date))

private fun pattern(pattern: String, date: String) =
    spanishFormat(pattern, date).replaceFirstChar { it.titlecase(spanish) }

/** "23 al 29 de noviembre de 2026", "Noviembre de 2026" or "Año 2026". */
internal fun periodLabel(context: Context, period: ReportPeriod): String = when (period.kind) {
    ReportKind.Weekly -> context.getString(
        R.string.report_period_range,
        spanishFormat("d 'de' MMMM", period.start),
        spanishFormat("d 'de' MMMM 'de' yyyy", period.end)
    )
    ReportKind.Monthly -> pattern("MMMM 'de' yyyy", period.start)
    ReportKind.Annual -> context.getString(R.string.report_period_year, period.start.take(4))
}

/** Column titles of the buckets: "Lun", "Sem 2" or "Ene". */
internal fun bucketLabels(context: Context, period: ReportPeriod, buckets: List<ReportBucket>): List<String> =
    buckets.mapIndexed { i, b ->
        when (period.kind) {
            ReportKind.Weekly -> pattern("EEE", b.start).trimEnd('.')
            ReportKind.Monthly -> context.getString(R.string.report_week_short, i + 1)
            ReportKind.Annual -> pattern("MMM", b.start).trimEnd('.')
        }
    }

internal fun feedingText(context: Context, feeding: String): String = when (feeding) {
    "yes" -> context.getString(R.string.report_feeding_yes)
    "no" -> context.getString(R.string.report_feeding_no)
    else -> feeding
}

internal fun kindTitle(context: Context, kind: ReportKind): String = context.getString(
    when (kind) {
        ReportKind.Weekly -> R.string.report_title_weekly
        ReportKind.Monthly -> R.string.report_title_monthly
        ReportKind.Annual -> R.string.report_title_annual
    }
)

internal fun processedText(report: com.rojasdev.apprecconproject.domain.model.Report): String =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, h:mm a", spanish)
        .format(LocalDateTime.parse(report.generatedAt, STORED_DATE_TIME))
