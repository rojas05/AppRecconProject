package com.rojasdev.apprecconproject.domain.model

/** One unpaid collection as the legacy pay dialog listed it: feeding, price per kg, kg and "Ganado". */
data class CollectionPayLine(
    val id: Int,
    /** Stored "yyyy-MM-dd HH:mm:ss". */
    val date: String,
    val withFeeding: Boolean,
    val price: Double,
    val kg: Double,
    val amount: Double
)

data class CollectionPayDetail(val lines: List<CollectionPayLine>, val kg: Double, val total: Double)

/** Pending collections of one collector, oldest first; the totals are the sum of the lines. */
fun collectionPayDetail(entries: List<CollectionEntry>): CollectionPayDetail {
    val lines = entries.sortedBy { it.date }
        .map { CollectionPayLine(it.id, it.date, it.feeding == "yes", it.price, it.kg, it.total) }
    return CollectionPayDetail(lines, lines.sumOf { it.kg }, lines.sumOf { it.amount })
}

/** One unpaid jornal as the legacy pay dialog listed it: activity, price, jornales and "Ganado". */
data class LaborPayLine(
    val id: Int,
    val date: String,
    val activity: String,
    val days: Int,
    val price: Int,
    val amount: Double
)

data class LaborPayDetail(val lines: List<LaborPayLine>, val days: Int, val total: Double)

/** Pending jornales of one worker, oldest first; the totals are the sum of the lines. */
fun laborPayDetail(rows: List<LaborRow>): LaborPayDetail {
    val lines = rows.sortedBy { it.date }
        .map { LaborPayLine(it.id, it.date, it.activity, it.days, it.price, laborAmount(it.days, it.price)) }
    return LaborPayDetail(lines, lines.sumOf { it.days }, lines.sumOf { it.amount })
}
