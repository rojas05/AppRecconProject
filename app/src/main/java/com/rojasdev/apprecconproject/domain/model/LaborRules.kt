package com.rojasdev.apprecconproject.domain.model

/** One jornal joined with its worker and activity price. */
data class LaborRow(
    val id: Int,
    val workerId: Int,
    val workerName: String,
    val activity: String,
    val days: Int,
    val price: Int,
    val status: String,
    val date: String,
    val priceId: Int
)

data class LaborTotals(val days: Int, val amount: Double)

/** A worker with unpaid jornales, as listed by "Pagar". */
data class LaborPayRow(val workerId: Int, val name: String, val days: Int, val total: Double)

/** Amount of one jornal: days times the price of its activity. */
fun laborAmount(days: Int, price: Int): Double = days.toDouble() * price

/** Stepper of V6: at least one jornal (legacy), capped at 99. */
fun stepDays(current: Int, delta: Int): Int = (current + delta).coerceIn(1, 99)

fun laborTotals(rows: List<LaborRow>) =
    LaborTotals(rows.sumOf { it.days }, rows.sumOf { laborAmount(it.days, it.price) })

/** Jornales grouped by day ("yyyy-MM-dd"), newest day first. */
fun groupByDay(rows: List<LaborRow>): List<Pair<String, List<LaborRow>>> =
    rows.groupBy { it.date.take(10) }.toSortedMap(reverseOrder()).map { it.key to it.value }

/** Unpaid jornales summed per worker (legacy getManAndWorkTotal), sorted by name. */
fun payRows(pending: List<LaborRow>): List<LaborPayRow> =
    pending.groupBy { it.workerId }.map { (id, own) ->
        val t = laborTotals(own)
        LaborPayRow(id, own.first().workerName, t.days, t.amount)
    }.sortedBy { it.name }

data class LaborPaidItem(val workerId: Int, val name: String, val days: Int, val total: Double)

data class LaborPaidWeek(val start: String, val label: String, val items: List<LaborPaidItem>)

/** Paid jornales grouped by Monday-first week (newest first), then summed per worker. */
fun laborPaidWeeks(rows: List<LaborRow>): List<LaborPaidWeek> =
    rows.groupBy { weekStart(it.date) }.toSortedMap(reverseOrder()).map { (start, inWeek) ->
        LaborPaidWeek(
            start,
            weekLabel(start),
            inWeek.groupBy { it.workerId }.map { (id, own) ->
                val t = laborTotals(own)
                LaborPaidItem(id, own.first().workerName, t.days, t.amount)
            }.sortedByDescending { it.total }
        )
    }
