package com.rojasdev.apprecconproject.domain.model

enum class ReceiptKind { Collection, Labor }

/** One priced line: [label] is the feeding ("yes"/"no") for a collection or the activity for jornales; [quantity] is kg or jornales. */
data class ReceiptLine(val label: String, val quantity: Double, val price: Int, val total: Double)

/** One record of a day: [label] as in [ReceiptLine], [quantity] kg or jornales, [price] per unit, [total] its value, [time] when stored. */
data class ReceiptRow(val label: String, val quantity: Double, val price: Int, val total: Double, val time: java.time.LocalTime? = null)

/** What a person did on one [date] ("yyyy-MM-dd") of the paid week, with the day's subtotals. */
data class ReceiptDay(val date: String, val rows: List<ReceiptRow>) {
    val quantity: Double get() = rows.sumOf { it.quantity }
    val total: Double get() = rows.sumOf { it.total }
}

/** Payment of one person for one Monday-first week (V9). */
data class Receipt(
    val kind: ReceiptKind,
    val person: String,
    val start: String,
    val end: String,
    val lines: List<ReceiptLine>,
    /** "yyyy-MM-dd HH:mm:ss": when the receipt was produced (no payment date is stored). */
    val processedAt: String,
    /** The full history of the week, one entry per day with records, ascending. */
    val days: List<ReceiptDay> = emptyList()
) {
    val quantity: Double get() = lines.sumOf { it.quantity }
    val total: Double get() = lines.sumOf { it.total }
}

/** Paid collections of [collectorId] in the week starting [weekStart], grouped by feeding and price; null when none. */
fun collectionReceipt(entries: List<CollectionEntry>, collectorId: Int, weekStart: String, processedAt: String): Receipt? {
    val own = entries.filter { it.collectorId == collectorId && weekStart(it.date) == weekStart }
    if (own.isEmpty()) return null
    val lines = own.groupBy { it.feeding to it.price.toInt() }.map { (key, g) ->
        ReceiptLine(key.first, g.sumOf { it.kg }, key.second, g.sumOf { it.total })
    }.sortedByDescending { it.label }
    val days = own.groupBy { it.date.take(10) }.toSortedMap().map { (date, g) ->
        ReceiptDay(date, g.sortedBy { it.date }.map { ReceiptRow(it.feeding, it.kg, it.price.toInt(), it.total, timeOfDay(it.date)) })
    }
    return Receipt(ReceiptKind.Collection, own.first().collectorName, weekStart, weekEnd(weekStart), lines, processedAt, days)
}

/** Paid jornales of [workerId] in the week starting [weekStart], grouped by activity and price; null when none. */
fun laborReceipt(rows: List<LaborRow>, workerId: Int, weekStart: String, processedAt: String): Receipt? {
    val own = rows.filter { it.workerId == workerId && weekStart(it.date) == weekStart }
    if (own.isEmpty()) return null
    val lines = own.groupBy { it.activity to it.price }.map { (key, g) ->
        ReceiptLine(key.first, g.sumOf { it.days }.toDouble(), key.second, g.sumOf { laborAmount(it.days, it.price) })
    }.sortedBy { it.label }
    val days = own.groupBy { it.date.take(10) }.toSortedMap().map { (date, g) ->
        ReceiptDay(date, g.sortedBy { it.date }.map { ReceiptRow(it.activity, it.days.toDouble(), it.price, laborAmount(it.days, it.price), timeOfDay(it.date)) })
    }
    return Receipt(ReceiptKind.Labor, own.first().workerName, weekStart, weekEnd(weekStart), lines, processedAt, days)
}

fun receiptFileName(receipt: Receipt): String =
    "Comprobante_${receipt.person.trim().replace(' ', '_')}(${receipt.end}).pdf"
