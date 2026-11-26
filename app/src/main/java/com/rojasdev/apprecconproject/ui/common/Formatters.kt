package com.rojasdev.apprecconproject.ui.common

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val spanish: Locale = Locale.forLanguageTag("es-CO")

internal fun greeting(hour: Int): String = when {
    hour < 12 -> "Buenos días"
    hour < 19 -> "Buenas tardes"
    else -> "Buenas noches"
}

/** "Martes 24 de noviembre". */
internal fun dateLabel(day: Calendar): String =
    SimpleDateFormat("EEEE d 'de' MMMM", spanish).format(day.time).replaceFirstChar { it.titlecase(spanish) }

/** Colombian grouping: 1248 -> "1.248", 12.5 -> "12,5". */
internal fun formatNumber(value: Double): String =
    DecimalFormat("#,##0.#", DecimalFormatSymbols(spanish)).format(value)
