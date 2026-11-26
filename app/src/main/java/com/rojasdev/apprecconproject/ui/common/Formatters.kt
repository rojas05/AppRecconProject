package com.rojasdev.apprecconproject.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.DayKind
import com.rojasdev.apprecconproject.domain.model.dayKind
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val spanish: Locale = Locale.forLanguageTag("es-CO")

@StringRes
internal fun greetingRes(hour: Int): Int = when {
    hour < 12 -> R.string.common_greeting_morning
    hour < 19 -> R.string.common_greeting_afternoon
    else -> R.string.common_greeting_night
}

/** "Martes 24 de noviembre"; [pattern] is the SimpleDateFormat pattern from `common_date_pattern`. */
internal fun dateLabel(day: Calendar, pattern: String): String =
    SimpleDateFormat(pattern, spanish).format(day.time).replaceFirstChar { it.titlecase(spanish) }

/** Colombian grouping: 1248 -> "1.248", 12.5 -> "12,5". */
internal fun formatNumber(value: Double): String =
    DecimalFormat("#,##0.#", DecimalFormatSymbols(spanish)).format(value)

/** "$ 873.600" under a million, "$ 1,55 M" above. */
internal fun compactMoney(value: Double): String =
    if (value >= 1_000_000) "$ ${DecimalFormat("0.##", DecimalFormatSymbols(spanish)).format(value / 1_000_000)} M"
    else "$ ${DecimalFormat("#,##0", DecimalFormatSymbols(spanish)).format(value)}"

private fun isoDate(date: String) = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date.take(10))!!

/** "24 de noviembre de 2026" for a "yyyy-MM-dd..." date. */
internal fun longDate(date: String): String =
    SimpleDateFormat("d 'de' MMMM 'de' yyyy", spanish).format(isoDate(date))

/** "24 nov." for a "yyyy-MM-dd..." date. */
internal fun shortDay(date: String): String = SimpleDateFormat("d MMM", spanish).format(isoDate(date))

/** "noviembre de 2026" for a "yyyy-MM-dd..." date. */
internal fun monthYear(date: String): String = SimpleDateFormat("MMMM 'de' yyyy", spanish).format(isoDate(date))

/** The 12 month names, January first ("Enero"…). */
internal fun monthNames(): List<String> =
    java.text.DateFormatSymbols(spanish).months.take(12).map { it.replaceFirstChar { c -> c.titlecase(spanish) } }

/** "Lunes" for a "yyyy-MM-dd..." date. */
internal fun weekdayName(date: String): String =
    SimpleDateFormat("EEEE", spanish).format(isoDate(date)).replaceFirstChar { it.titlecase(spanish) }

/** "4:15 p. m." for a collection date "yyyy-MM-dd HH:mm:ss". */
internal fun timeLabel(date: String): String =
    SimpleDateFormat("h:mm a", spanish).format(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(date)!!)

/** Both ends of "Semana del %1$s al %2$s": "18" + "24 de noviembre", or "28 de noviembre" + "4 de diciembre" across months. */
internal fun weekRange(start: String, end: String, dayMonthPattern: String): Pair<String, String> {
    val to = SimpleDateFormat(dayMonthPattern, spanish).format(isoDate(end))
    val from = if (start.substring(5, 7) == end.substring(5, 7)) SimpleDateFormat("d", spanish).format(isoDate(start))
    else SimpleDateFormat(dayMonthPattern, spanish).format(isoDate(start))
    return from to to
}

@Composable
internal fun dayLabel(date: String, today: Calendar): String = when (val kind = dayKind(date, today)) {
    DayKind.Today -> stringResource(R.string.common_today)
    DayKind.Yesterday -> stringResource(R.string.common_yesterday)
    is DayKind.Weekday -> weekdayName(kind.date)
}

@Composable
internal fun weekLabel(start: String, end: String): String {
    val (from, to) = weekRange(start, end, stringResource(R.string.common_day_month_pattern))
    return stringResource(R.string.common_week_range, from, to)
}
