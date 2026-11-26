package com.rojasdev.apprecconproject.domain.model

enum class ReceiptKind { Collection, Labor }

/** One priced line: [label] is the feeding ("yes"/"no") for a collection or the activity for jornales; [quantity] is kg or jornales. */
data class ReceiptLine(val label: String, val quantity: Double, val price: Int, val total: Double)

/** Payment of one person for one Monday-first week (V9). */
data class Receipt(
    val kind: ReceiptKind,
    val person: String,
    val start: String,
    val end: String,
    val lines: List<ReceiptLine>,
    /** "yyyy-MM-dd HH:mm:ss": when the receipt was produced (no payment date is stored). */
    val processedAt: String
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
    return Receipt(ReceiptKind.Collection, own.first().collectorName, weekStart, weekEnd(weekStart), lines, processedAt)
}

/** Paid jornales of [workerId] in the week starting [weekStart], grouped by activity and price; null when none. */
fun laborReceipt(rows: List<LaborRow>, workerId: Int, weekStart: String, processedAt: String): Receipt? {
    val own = rows.filter { it.workerId == workerId && weekStart(it.date) == weekStart }
    if (own.isEmpty()) return null
    val lines = own.groupBy { it.activity to it.price }.map { (key, g) ->
        ReceiptLine(key.first, g.sumOf { it.days }.toDouble(), key.second, g.sumOf { laborAmount(it.days, it.price) })
    }.sortedBy { it.label }
    return Receipt(ReceiptKind.Labor, own.first().workerName, weekStart, weekEnd(weekStart), lines, processedAt)
}

fun receiptFileName(receipt: Receipt): String =
    "Comprobante_${receipt.person.trim().replace(' ', '_')}(${receipt.end}).pdf"
