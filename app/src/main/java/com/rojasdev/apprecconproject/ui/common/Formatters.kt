package com.rojasdev.apprecconproject.ui.common

import androidx.annotation.StringRes
import com.rojasdev.apprecconproject.R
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
