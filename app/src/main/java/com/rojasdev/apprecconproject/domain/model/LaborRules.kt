package com.rojasdev.apprecconproject.domain.model

/** One jornal joined with its worker and activity price (Room maps the query columns by name). */
data class LaborRow(
    val PK_ID_Trabajo: Int,
    val Fk_recolector: Int,
    val name_recolector: String,
    val actividad: String,
    val cantidad: Int,
    val Precio: Int,
    val Estado: String,
    val Fecha: String,
    val Fk_Configuracion: Int
)

data class LaborTotals(val days: Int, val amount: Double)

/** A worker with unpaid jornales, as listed by "Pagar". */
data class LaborPayRow(val workerId: Int, val name: String, val days: Int, val total: Double)

/** Amount of one jornal: days times the price of its activity. */
fun laborAmount(days: Int, price: Int): Double = days.toDouble() * price

/** Stepper of V6: at least one jornal (legacy), capped at 99. */
fun stepDays(current: Int, delta: Int): Int = (current + delta).coerceIn(1, 99)

fun laborTotals(rows: List<LaborRow>) =
    LaborTotals(rows.sumOf { it.cantidad }, rows.sumOf { laborAmount(it.cantidad, it.Precio) })

/** Jornales grouped by day ("yyyy-MM-dd"), newest day first. */
fun groupByDay(rows: List<LaborRow>): List<Pair<String, List<LaborRow>>> =
    rows.groupBy { it.Fecha.take(10) }.toSortedMap(reverseOrder()).map { it.key to it.value }

/** Unpaid jornales summed per worker (legacy getManAndWorkTotal), sorted by name. */
fun payRows(pending: List<LaborRow>): List<LaborPayRow> =
    pending.groupBy { it.Fk_recolector }.map { (id, own) ->
        val t = laborTotals(own)
        LaborPayRow(id, own.first().name_recolector, t.days, t.amount)
    }.sortedBy { it.name }

data class LaborPaidItem(val workerId: Int, val name: String, val days: Int, val total: Double)

data class LaborPaidWeek(val start: String, val label: String, val items: List<LaborPaidItem>)

/** Paid jornales grouped by Monday-first week (newest first), then summed per worker. */
fun laborPaidWeeks(rows: List<LaborRow>): List<LaborPaidWeek> =
    rows.groupBy { weekStart(it.Fecha) }.toSortedMap(reverseOrder()).map { (start, inWeek) ->
        LaborPaidWeek(
            start,
            weekLabel(start),
            inWeek.groupBy { it.Fk_recolector }.map { (id, own) ->
                val t = laborTotals(own)
                LaborPaidItem(id, own.first().name_recolector, t.days, t.amount)
            }.sortedByDescending { it.total }
        )
    }
