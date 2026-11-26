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
