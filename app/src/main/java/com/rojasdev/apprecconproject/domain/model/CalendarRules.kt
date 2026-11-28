package com.rojasdev.apprecconproject.domain.model

import java.time.LocalDate
import java.time.YearMonth

/** One day of the V7 calendar: red dot = collection, yellow dot = jornales. */
data class MarkedDay(val date: String, val day: Int, val hasCollection: Boolean, val hasWork: Boolean)

/** Empty cells before the 1st so the grid is Monday-first (0 when the month starts on Monday). [month] is 1-12. */
fun leadingBlanks(year: Int, month: Int): Int = LocalDate.of(year, month, 1).dayOfWeek.value - 1

/** Every day of the month with its marks, from the "yyyy-MM-dd" dates that have activity. */
fun markedDays(year: Int, month: Int, collectionDates: Set<String>, workDates: Set<String>): List<MarkedDay> {
    return (1..YearMonth.of(year, month).lengthOfMonth()).map { d ->
        val date = LocalDate.of(year, month, d).toIso()
        MarkedDay(date, d, date in collectionDates, date in workDates)
    }
}

/** The seven dates (Monday first, like the grid) of the week that contains [date]; may cross month and year ends. */
fun weekOf(date: LocalDate): List<LocalDate> {
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    return (0L..6L).map { monday.plusDays(it) }
}

/** The same day number as [selected] in [year]/[month], clamped to that month's length (31 → 30, 28 or 29). */
fun dayInMonth(selected: java.time.LocalDate, year: Int, month: Int): java.time.LocalDate {
    val target = java.time.YearMonth.of(year, month)
    return target.atDay(minOf(selected.dayOfMonth, target.lengthOfMonth()))
}
