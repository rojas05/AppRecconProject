package com.rojasdev.apprecconproject.domain.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The last [n] days up to [today], oldest first, in the stored yyyy-MM-dd format. */
fun lastDays(today: Calendar, n: Int = 7): List<String> {
    val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return (n - 1 downTo 0).map { back ->
        iso.format((today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -back) }.time)
    }
}

/** Days elapsed in the Monday-based week, today included: 1 on Monday … 7 on Sunday. */
fun daysIntoWeek(today: Calendar): Int = (today.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1

/** Same format the legacy screens store: "yyyy-MM-dd HH:mm:ss". */
fun nowString(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
