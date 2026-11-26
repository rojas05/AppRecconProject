package com.rojasdev.apprecconproject.domain.model

import java.util.Calendar

/** One day of the V7 calendar: red dot = collection, yellow dot = jornales. */
data class MarkedDay(val date: String, val day: Int, val hasCollection: Boolean, val hasWork: Boolean)

/** Empty cells before the 1st so the grid is Monday-first (0 when the month starts on Monday). [month] is 1-12. */
fun leadingBlanks(year: Int, month: Int): Int {
    val first = Calendar.getInstance().apply { clear(); set(year, month - 1, 1) }
    return (first.get(Calendar.DAY_OF_WEEK) + 5) % 7
}

/** Every day of the month with its marks, from the "yyyy-MM-dd" dates that have activity. */
fun markedDays(year: Int, month: Int, collectionDates: Set<String>, workDates: Set<String>): List<MarkedDay> {
    val last = Calendar.getInstance().apply { clear(); set(year, month - 1, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
    return (1..last).map { d ->
        val date = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, d)
        MarkedDay(date, d, date in collectionDates, date in workDates)
    }
}
