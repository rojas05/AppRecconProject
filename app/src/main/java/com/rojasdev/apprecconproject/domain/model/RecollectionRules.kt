package com.rojasdev.apprecconproject.domain.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val spanish: Locale = Locale.forLanguageTag("es-CO")

/** Kilos of one collector over a set of collections (Room maps the query columns by name). */
data class CollectorKg(val collectorId: Int, val kg: Double)

/** One paid (archived) collection, flattened for the "Pagados" tab. */
data class PaidRow(val collectorId: Int, val name: String, val date: String, val kg: Double, val total: Double)

data class PaidItem(val collectorId: Int, val name: String, val kg: Double, val total: Double)

data class PaidWeek(val start: String, val label: String, val items: List<PaidItem>)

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

/** "$ 873.600" under a million, "$ 1,55 M" above. */
fun compactMoney(value: Double): String =
    if (value >= 1_000_000) "$ ${DecimalFormat("0.##", DecimalFormatSymbols(spanish)).format(value / 1_000_000)} M"
    else "$ ${DecimalFormat("#,##0", DecimalFormatSymbols(spanish)).format(value)}"

private fun iso(pattern: String) = SimpleDateFormat(pattern, Locale.US)

/** Monday of the week containing [date] ("yyyy-MM-dd..."), as "yyyy-MM-dd". */
fun weekStart(date: String): String {
    val cal = Calendar.getInstance().apply { time = iso("yyyy-MM-dd").parse(date.take(10))!! }
    cal.add(Calendar.DAY_OF_YEAR, -((cal.get(Calendar.DAY_OF_WEEK) + 5) % 7))
    return iso("yyyy-MM-dd").format(cal.time)
}

/** "Semana del 18 al 24 de noviembre" (or across months: "del 28 de noviembre al 4 de diciembre"). */
fun weekLabel(start: String): String {
    val from = Calendar.getInstance().apply { time = iso("yyyy-MM-dd").parse(start)!! }
    val to = (from.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
    val day = SimpleDateFormat("d", spanish)
    val dayMonth = SimpleDateFormat("d 'de' MMMM", spanish)
    return if (from.get(Calendar.MONTH) == to.get(Calendar.MONTH))
        "Semana del ${day.format(from.time)} al ${dayMonth.format(to.time)}"
    else "Semana del ${dayMonth.format(from.time)} al ${dayMonth.format(to.time)}"
}

/** Paid collections grouped by Monday-first week (newest first), then summed per collector. */
fun groupPaidByWeek(rows: List<PaidRow>): List<PaidWeek> =
    rows.groupBy { weekStart(it.date) }
        .toSortedMap(reverseOrder())
        .map { (start, inWeek) ->
            PaidWeek(
                start,
                weekLabel(start),
                inWeek.groupBy { it.collectorId }.map { (id, own) ->
                    PaidItem(id, own.first().name, own.sumOf { it.kg }, own.sumOf { it.total })
                }.sortedByDescending { it.total }
            )
        }

/** "Hoy" / "Ayer" / weekday name for a collection date, as in V13. */
fun dayLabel(date: String, today: Calendar): String {
    val day = Calendar.getInstance().apply { time = iso("yyyy-MM-dd").parse(date.take(10))!! }
    val diff = ((today.timeInMillis - day.timeInMillis) / 86_400_000L).toInt()
    val sameDay = iso("yyyy-MM-dd").format(today.time) == date.take(10)
    return when {
        sameDay -> "Hoy"
        diff in 0..1 -> "Ayer"
        else -> SimpleDateFormat("EEEE", spanish).format(day.time).replaceFirstChar { it.titlecase(spanish) }
    }
}

/** "4:15 p. m." for a collection date "yyyy-MM-dd HH:mm:ss". */
fun timeLabel(date: String): String =
    SimpleDateFormat("h:mm a", spanish).format(iso("yyyy-MM-dd HH:mm:ss").parse(date)!!)
