package com.rojasdev.apprecconproject.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.DayKind
import com.rojasdev.apprecconproject.domain.model.STORED_DATE_TIME
import com.rojasdev.apprecconproject.domain.model.dayKind
import com.rojasdev.apprecconproject.domain.model.parseDay
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val spanish: Locale = Locale.forLanguageTag("es-CO")

private fun spanishFormat(pattern: String, date: LocalDate): String = DateTimeFormatter.ofPattern(pattern, spanish).format(date)

@StringRes
internal fun greetingRes(hour: Int): Int = when {
    hour < 12 -> R.string.common_greeting_morning
    hour < 19 -> R.string.common_greeting_afternoon
    else -> R.string.common_greeting_night
}

/** "Martes 24 de noviembre"; [pattern] is the DateTimeFormatter pattern from `common_date_pattern`. */
internal fun dateLabel(day: LocalDate, pattern: String): String =
    spanishFormat(pattern, day).replaceFirstChar { it.titlecase(spanish) }

/** Colombian grouping: 1248 -> "1.248", 12.5 -> "12,5". */
internal fun formatNumber(value: Double): String =
    DecimalFormat("#,##0.#", DecimalFormatSymbols(spanish)).format(value)

/** "$ 873.600" under a million, "$ 1,55 M" above. */
/** No-break spaces keep "$" and "M" on the same line as the figure. */
internal fun compactMoney(value: Double): String =
    if (value >= 1_000_000) "$ ${DecimalFormat("0.##", DecimalFormatSymbols(spanish)).format(value / 1_000_000)} M"
    else "$ ${DecimalFormat("#,##0", DecimalFormatSymbols(spanish)).format(value)}"

/** "24 de noviembre de 2026" for a "yyyy-MM-dd..." date. */
internal fun longDate(date: String): String =
    spanishFormat("d 'de' MMMM 'de' yyyy", parseDay(date))

/** "24 nov." for a "yyyy-MM-dd..." date. */
internal fun shortDay(date: String): String = spanishFormat("d MMM", parseDay(date))

/** "noviembre de 2026" for a "yyyy-MM-dd..." date. */
internal fun monthYear(date: String): String = spanishFormat("MMMM 'de' yyyy", parseDay(date))

/** The 12 month names, January first ("Enero"…). */
internal fun monthNames(): List<String> =
    Month.entries.map { it.getDisplayName(TextStyle.FULL, spanish).replaceFirstChar { c -> c.titlecase(spanish) } }

/** "Lunes" for a "yyyy-MM-dd..." date. */
internal fun weekdayName(date: String): String =
    spanishFormat("EEEE", parseDay(date)).replaceFirstChar { it.titlecase(spanish) }

/** "4:15 p. m." for a collection date "yyyy-MM-dd HH:mm:ss". */
internal fun timeLabel(date: String): String = timeLabel(LocalDateTime.parse(date, STORED_DATE_TIME).toLocalTime())

/** "7:45 a. m.": the 12-hour clock people read in Colombia. */
internal fun timeLabel(time: java.time.LocalTime): String = DateTimeFormatter.ofPattern("h:mm a", spanish).format(time)

/** Both ends of "Semana del %1$s al %2$s": "18" + "24 de noviembre", or "28 de noviembre" + "4 de diciembre" across months. */
internal fun weekRange(start: String, end: String, dayMonthPattern: String): Pair<String, String> {
    val to = spanishFormat(dayMonthPattern, parseDay(end))
    val from = if (start.substring(5, 7) == end.substring(5, 7)) spanishFormat("d", parseDay(start))
    else spanishFormat(dayMonthPattern, parseDay(start))
    return from to to
}

@Composable
internal fun dayLabel(date: String, today: LocalDate): String = when (val kind = dayKind(date, today)) {
    DayKind.Today -> stringResource(R.string.common_today)
    DayKind.Yesterday -> stringResource(R.string.common_yesterday)
    is DayKind.Weekday -> weekdayName(kind.date)
}

@Composable
internal fun weekLabel(start: String, end: String): String {
    val (from, to) = weekRange(start, end, stringResource(R.string.common_day_month_pattern))
    return stringResource(R.string.common_week_range, from, to)
}
