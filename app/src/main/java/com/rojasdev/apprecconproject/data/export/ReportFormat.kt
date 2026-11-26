package com.rojasdev.apprecconproject.data.export

import android.content.Context
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.LaborLine
import com.rojasdev.apprecconproject.domain.model.PriceUse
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

/** Kilos without decimals, for labels where space is short: "8.296". */
internal fun wholeKgText(value: Double): String = DecimalFormat("#,##0", DecimalFormatSymbols(spanish)).format(Math.round(value))

internal fun moneyText(value: Double): String = "$ " + DecimalFormat("#,##0", DecimalFormatSymbols(spanish)).format(value)

private fun spanishFormat(pattern: String, date: String) =
    DateTimeFormatter.ofPattern(pattern, spanish).format(parseDay(date))

private fun pattern(pattern: String, date: String) =
    spanishFormat(pattern, date).replaceFirstChar { it.titlecase(spanish) }

/** "23 al 29 de noviembre de 2026", "Noviembre de 2026" or "Año 2026". */
internal fun periodLabel(context: Context, period: ReportPeriod): String = when (period.kind) {
    ReportKind.Weekly -> weekPeriodText(period.start, period.end) { a, b -> context.getString(R.string.report_period_range, a, b) }
    ReportKind.Monthly -> pattern("MMMM 'de' yyyy", period.start)
    ReportKind.Annual -> context.getString(R.string.report_period_year, period.start.take(4))
}

/** "23 al 29 de noviembre de 2026": the month and year are written once when both days share them. */
internal fun weekPeriodText(start: String, end: String, range: (String, String) -> String): String {
    val from = parseDay(start)
    val to = parseDay(end)
    val first = when {
        from.year != to.year -> "d 'de' MMMM 'de' yyyy"
        from.month != to.month -> "d 'de' MMMM"
        else -> "d"
    }
    return range(spanishFormat(first, start), spanishFormat("d 'de' MMMM 'de' yyyy", end))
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

/** "2 nov.": day and abbreviated month, always with a single closing dot. */
internal fun shortDayText(date: String): String = spanishFormat("d MMM", date).trimEnd('.') + "."

/** "Noviembre": the full month name of [date]. */
internal fun monthName(date: String): String = pattern("MMMM", date)

/** "18 al 24 de nov." (or "28 de oct. al 3 de nov." across months); [range] joins the two halves. */
/** Day numbers of a week under a monthly bar: "1 al 8" (just "30" for a one-day week). */
internal fun barDayRange(start: String, end: String, range: (String, String) -> String): String {
    val from = parseDay(start).dayOfMonth.toString()
    val to = parseDay(end).dayOfMonth.toString()
    return if (start == end) from else range(from, to)
}

internal fun weekShortLabel(start: String, end: String, range: (String, String) -> String): String {
    val month = { d: String -> spanishFormat("MMM", d).trimEnd('.') + "." }
    val from = parseDay(start)
    val to = parseDay(end)
    val last = "${to.dayOfMonth} de ${month(end)}"
    if (from == to) return last
    return if (from.month == to.month) range(from.dayOfMonth.toString(), last) else range("${from.dayOfMonth} de ${month(start)}", last)
}

/** The prices of one feeding in order of use: "$ 650 hasta el 2 nov. · $ 700 desde el 3 nov." (just "$ 900" when it never changed). */
internal fun priceRangeText(uses: List<PriceUse>, until: (String) -> String, since: (String) -> String): String {
    val ordered = uses.sortedBy { it.from }
    if (ordered.size == 1) return moneyText(ordered[0].price.toDouble())
    return ordered.mapIndexed { i, u ->
        moneyText(u.price.toDouble()) + " " + if (i == 0) until(shortDayText(u.to)) else since(shortDayText(u.from))
    }.joinToString(" · ")
}

/** "Desyerbe $ 50.000 · Fumigación $ 55.000": the day-labour rate of each activity. */
internal fun laborRatesText(lines: List<LaborLine>): String =
    lines.map { it.activity to it.price }.distinct()
        .joinToString(" · ") { (activity, price) -> activity + " " + moneyText(price.toDouble()) }

/** "24 de noviembre de 2026": the day a receipt was produced, without the time. */
internal fun processedDateText(processedAt: String): String =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", spanish).format(LocalDateTime.parse(processedAt, STORED_DATE_TIME))

internal fun processedText(report: com.rojasdev.apprecconproject.domain.model.Report): String =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, h:mm a", spanish)
        .format(LocalDateTime.parse(report.generatedAt, STORED_DATE_TIME))
