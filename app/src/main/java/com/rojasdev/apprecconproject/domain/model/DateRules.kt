package com.rojasdev.apprecconproject.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Stored day format: "yyyy-MM-dd". */
val ISO_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

/** Stored date-time format (collections, jornales, reports): "yyyy-MM-dd HH:mm:ss". */
val STORED_DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)

/** The day of a stored "yyyy-MM-dd..." string (anything after the first 10 characters is ignored). */
fun parseDay(date: String): LocalDate = LocalDate.parse(date.take(10), ISO_DAY)

/** "HH:mm" of a stored date-time, or null when there is no time (date only, or 00:00:00). */
fun timeOfDay(stored: String?): LocalTime? =
    runCatching { LocalDateTime.parse(stored, STORED_DATE_TIME).toLocalTime() }.getOrNull()
        ?.truncatedTo(java.time.temporal.ChronoUnit.MINUTES)
        ?.takeIf { it != LocalTime.MIDNIGHT }

/** The stored "yyyy-MM-dd" text of this day. */
fun LocalDate.toIso(): String = format(ISO_DAY)

/** The last [n] days up to [today], oldest first, in the stored yyyy-MM-dd format. */
fun lastDays(today: LocalDate, n: Int = 7): List<String> =
    (n - 1 downTo 0).map { today.minusDays(it.toLong()).toIso() }

/** Days elapsed in the Monday-based week, today included: 1 on Monday … 7 on Sunday. */
fun daysIntoWeek(today: LocalDate): Int = today.dayOfWeek.value

/** Same format the legacy screens store: "yyyy-MM-dd HH:mm:ss". */
fun nowString(): String = LocalDateTime.now().format(STORED_DATE_TIME)

/** Milliseconds from [now] to the next local midnight in its zone (at least 1); follows DST changes. */
fun millisUntilNextDay(now: ZonedDateTime): Long {
    val next = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    return (next.toInstant().toEpochMilli() - now.toInstant().toEpochMilli()).coerceAtLeast(1)
}
