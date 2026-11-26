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

/** Milliseconds from [now] to the next local midnight (at least 1). */
fun millisUntilNextDay(now: Calendar): Long {
    val next = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return (next.timeInMillis - now.timeInMillis).coerceAtLeast(1)
}
