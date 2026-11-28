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

data class LaborPaidWeek(val start: String, val end: String, val items: List<LaborPaidItem>)

/** Paid jornales grouped by Monday-first week (newest first), then summed per worker. */
fun laborPaidWeeks(rows: List<LaborRow>): List<LaborPaidWeek> =
    rows.groupBy { weekStart(it.date) }.toSortedMap(reverseOrder()).map { (start, inWeek) ->
        LaborPaidWeek(
            start,
            weekEnd(start),
            inWeek.groupBy { it.workerId }.map { (id, own) ->
                val t = laborTotals(own)
                LaborPaidItem(id, own.first().workerName, t.days, t.amount)
            }.sortedByDescending { it.total }
        )
    }

/** One worker's pending jornales (newest first) with their totals, as shown by the "Jornales" tab. */
data class LaborWorkerGroup(
    val workerId: Int,
    val name: String,
    val days: Int,
    val total: Double,
    val rows: List<LaborRow>
)

/**
 * Pending jornales grouped per worker (legacy FragmentWork), workers with the most recent jornal first.
 * Legacy listed every worker: the other [workers] (id to name) follow with no jornales, by name.
 */
fun laborWorkerGroups(pending: List<LaborRow>, workers: Map<Int, String> = emptyMap()): List<LaborWorkerGroup> {
    val active = pending.groupBy { it.workerId }.map { (id, own) ->
        val sorted = own.sortedWith(compareByDescending<LaborRow> { it.date }.thenByDescending { it.id })
        val t = laborTotals(sorted)
        LaborWorkerGroup(id, sorted.first().workerName, t.days, t.amount, sorted)
    }.sortedWith(compareByDescending<LaborWorkerGroup> { it.rows.first().date }.thenBy { it.name })
    val activeIds = active.mapTo(HashSet()) { it.workerId }
    val idle = workers.filterKeys { it !in activeIds }
        .map { (id, name) -> LaborWorkerGroup(id, name, 0, 0.0, emptyList()) }
        .sortedBy { it.name }
    return active + idle
}
