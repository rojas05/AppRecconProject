package com.rojasdev.apprecconproject.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Kilos of one collector over a set of collections. */
data class CollectorKg(val collectorId: Int, val kg: Double)

/** One paid (archived) collection, flattened for the "Pagados" tab. */
data class PaidRow(val collectorId: Int, val name: String, val date: String, val kg: Double, val total: Double)

data class PaidItem(val collectorId: Int, val name: String, val kg: Double, val total: Double)

data class PaidWeek(val start: String, val end: String, val items: List<PaidItem>)

/** Kilos typed on the keypad: accepts "28,5" or "28.5"; zero or garbage is rejected. */
fun parseKg(input: String): Double? = input.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }

/** Keypad key press. Digits, one decimal comma, at most 2 decimals and 6 characters; null key = backspace. */
fun applyKey(current: String, key: Char?): String = when {
    key == null -> current.dropLast(1)
    current.length >= 6 -> current
    key == ',' -> if (',' in current) current else (current.ifEmpty { "0" } + ",")
    ',' in current && current.substringAfter(',').length >= 2 -> current
    current == "0" -> key.toString()
    else -> current + key
}

/** Amount to pay for one collection: kilos times the price per kilo of its configuration. */
fun collectionTotal(kg: Double, pricePerKg: Int): Double = kg * pricePerKg

/** A collector can only be deleted when it has no pending (unpaid) collections. */
fun canDeleteCollector(collectorId: Int, pendingCollectorIds: Collection<Long>): Boolean =
    pendingCollectorIds.none { it.toInt() == collectorId }

/** Kilos per day for [days] ("yyyy-MM-dd", oldest first) from collections dated "yyyy-MM-dd HH:mm:ss". */
fun kgByDay(collections: List<Pair<String, Double>>, days: List<String>): List<Double> =
    days.map { day -> collections.filter { it.first.startsWith(day) }.sumOf { it.second } }

/** Monday of the week containing [date] ("yyyy-MM-dd..."), as "yyyy-MM-dd". */
fun weekStart(date: String): String =
    parseDay(date).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toIso()

/** Sunday closing the week that starts on [start] ("yyyy-MM-dd"), as "yyyy-MM-dd". */
fun weekEnd(start: String): String = parseDay(start).plusDays(6).toIso()

/** Paid collections grouped by Monday-first week (newest first), then summed per collector. */
fun groupPaidByWeek(rows: List<PaidRow>): List<PaidWeek> =
    rows.groupBy { weekStart(it.date) }
        .toSortedMap(reverseOrder())
        .map { (start, inWeek) ->
            PaidWeek(
                start,
                weekEnd(start),
                inWeek.groupBy { it.collectorId }.map { (id, own) ->
                    PaidItem(id, own.first().name, own.sumOf { it.kg }, own.sumOf { it.total })
                }.sortedByDescending { it.total }
            )
        }

/** How a collection date relates to today; the UI turns it into text. */
sealed interface DayKind {
    data object Today : DayKind
    data object Yesterday : DayKind
    data class Weekday(val date: String) : DayKind
}

/** Today / yesterday / any other day ("yyyy-MM-dd..."), as in V13. */
fun dayKind(date: String, today: LocalDate): DayKind {
    val day = parseDay(date)
    return when {
        day == today -> DayKind.Today
        ChronoUnit.DAYS.between(day, today) == 1L -> DayKind.Yesterday
        else -> DayKind.Weekday(date.take(10))
    }
}
