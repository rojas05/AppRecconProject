package com.rojasdev.apprecconproject.domain.model

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

enum class ReportKind { Weekly, Monthly, Annual }

/** Inclusive "yyyy-MM-dd" bounds of a report. */
data class ReportPeriod(val kind: ReportKind, val start: String, val end: String)

/** Everything a report shows: every collection and jornal of the period (paid or not, as the legacy PDFs). */
data class Report(
    val period: ReportPeriod,
    /** "yyyy-MM-dd HH:mm:ss" */
    val generatedAt: String,
    val collections: List<CollectionEntry>,
    val labor: List<LaborRow>
)

/** A column of the report tables: a day (weekly), a Monday-based week (monthly) or a month (annual). */
data class ReportBucket(val start: String, val end: String)

/** One collector's collections with one feeding price name ("yes"/"no"), as the legacy GROUP BY collector, feeding. */
data class CollectorLine(
    val collectorId: Int,
    val name: String,
    val feeding: String,
    val kgByBucket: List<Double>,
    val kg: Double,
    val total: Double,
    /** True while any collection of the line is still unpaid. */
    val pending: Boolean = false
) {
    /** Average price per kilo (the single price when it never changed). */
    val price: Int get() = if (kg > 0) Math.round(total / kg).toInt() else 0
}

data class LaborLine(
    val activity: String,
    val workerName: String,
    val days: Int,
    val price: Int,
    val total: Double,
    /** True while any jornal of the line is still unpaid. */
    val pending: Boolean = false
)

/** Kilos and money of every collector with one feeding, for the subtotal rows before TOTAL GENERAL. */
data class FeedingSubtotal(val feeding: String, val kgByBucket: List<Double>, val kg: Double, val total: Double) {
    val price: Int get() = if (kg > 0) Math.round(total / kg).toInt() else 0
}

data class ReportTotals(
    val collectors: Int,
    val kg: Double,
    val collectionTotal: Double,
    val laborDays: Int,
    val laborTotal: Double,
    /** Money already paid (collections and jornales not pending); the rest of [grandTotal] is still owed. */
    val paidTotal: Double = 0.0
) {
    val grandTotal: Double get() = collectionTotal + laborTotal
}

/** A per-kilo price that was applied in the period, with the first and last day ("yyyy-MM-dd") it was used. */
data class PriceUse(val feeding: String, val price: Int, val kg: Double, val from: String = "", val to: String = "")

/** A [LaborLine] with its jornales per report bucket (day, week or month). */
data class LaborBucketLine(val line: LaborLine, val daysByBucket: List<Int>)

/** Weekly: the Monday-based week of [today]; monthly: its calendar month; annual: its calendar year. */
fun reportPeriod(kind: ReportKind, today: LocalDate): ReportPeriod = when (kind) {
    ReportKind.Weekly -> {
        val monday = today.minusDays(daysIntoWeek(today) - 1L)
        ReportPeriod(kind, monday.toIso(), monday.plusDays(6).toIso())
    }
    ReportKind.Monthly -> {
        val first = today.withDayOfMonth(1)
        ReportPeriod(kind, first.toIso(), first.with(TemporalAdjusters.lastDayOfMonth()).toIso())
    }
    ReportKind.Annual -> ReportPeriod(kind, "${today.year}-01-01", "${today.year}-12-31")
}

fun reportBuckets(period: ReportPeriod): List<ReportBucket> = when (period.kind) {
    ReportKind.Weekly -> {
        val start = parseDay(period.start)
        (0..6).map { start.plusDays(it.toLong()).toIso().let { d -> ReportBucket(d, d) } }
    }
    ReportKind.Monthly -> {
        val buckets = mutableListOf<ReportBucket>()
        val end = parseDay(period.end)
        var cursor = parseDay(period.start)
        while (cursor <= end) {
            val weekEnd = minOf(cursor.plusDays(7L - daysIntoWeek(cursor)), end)
            buckets += ReportBucket(cursor.toIso(), weekEnd.toIso())
            cursor = weekEnd.plusDays(1)
        }
        buckets
    }
    ReportKind.Annual -> {
        val year = period.start.take(4).toInt()
        (1..12).map { m -> YearMonth.of(year, m).let { ReportBucket(it.atDay(1).toIso(), it.atEndOfMonth().toIso()) } }
    }
}

private fun bucketIndex(buckets: List<ReportBucket>, date: String): Int =
    date.take(10).let { d -> buckets.indexOfFirst { d >= it.start && d <= it.end } }

/** Collectors with their kilos per bucket, sorted by name. */
fun collectorLines(report: Report): List<CollectorLine> {
    val buckets = reportBuckets(report.period)
    return report.collections.groupBy { it.collectorId to it.feeding }.map { (_, own) ->
        val kgByBucket = DoubleArray(buckets.size)
        own.forEach { e -> bucketIndex(buckets, e.date).takeIf { it >= 0 }?.let { kgByBucket[it] += e.kg } }
        CollectorLine(own.first().collectorId, own.first().collectorName, own.first().feeding, kgByBucket.toList(), own.sumOf { it.kg }, own.sumOf { it.total }, own.any { it.status == PENDING })
    }.sortedWith(compareBy({ it.name }, { it.feeding }))
}

/** One subtotal per feeding ("yes" then "no") present in [lines]. */
fun feedingSubtotals(lines: List<CollectorLine>): List<FeedingSubtotal> =
    listOf("yes", "no").mapNotNull { f ->
        lines.filter { it.feeding == f }.takeIf { it.isNotEmpty() }?.let { own ->
            FeedingSubtotal(f, own.first().kgByBucket.indices.map { i -> own.sumOf { it.kgByBucket[i] } }, own.sumOf { it.kg }, own.sumOf { it.total })
        }
    }

/** Jornales grouped by activity and worker (legacy work table), sorted by activity then worker. */
fun laborLines(rows: List<LaborRow>): List<LaborLine> = laborGroups(rows).map { it.first }

private fun laborGroups(rows: List<LaborRow>): List<Pair<LaborLine, List<LaborRow>>> =
    rows.groupBy { Triple(it.activity, it.workerId, it.price) }.values.map { own ->
        LaborLine(own.first().activity, own.first().workerName, own.sumOf { it.days }, own.first().price, own.sumOf { laborAmount(it.days, it.price) }, own.any { it.status == PENDING }) to own
    }.sortedWith(compareBy({ it.first.activity }, { it.first.workerName }))

fun reportTotals(report: Report): ReportTotals {
    val labor = laborTotals(report.labor)
    return ReportTotals(
        collectors = report.collections.map { it.collectorId }.distinct().size,
        kg = report.collections.sumOf { it.kg },
        collectionTotal = report.collections.sumOf { it.total },
        laborDays = labor.days,
        laborTotal = labor.amount,
        paidTotal = report.collections.filter { it.status != PENDING }.sumOf { it.total } + laborTotals(report.labor.filter { it.status != PENDING }).amount
    )
}

/** Prices applied to the collections, each (feeding, price) once, with the kilos paid at it. */
fun priceUses(collections: List<CollectionEntry>): List<PriceUse> =
    collections.groupBy { it.feeding to it.price.toInt() }
        .map { (key, own) ->
            val days = own.map { it.date.take(10) }
            PriceUse(key.first, key.second, own.sumOf { it.kg }, days.min(), days.max())
        }
        .sortedWith(compareBy({ it.feeding }, { it.price }))

/** Kilos of every collector per bucket. */
fun bucketKg(report: Report): List<Double> {
    val buckets = reportBuckets(report.period)
    val kg = DoubleArray(buckets.size)
    report.collections.forEach { e -> bucketIndex(buckets, e.date).takeIf { it >= 0 }?.let { kg[it] += e.kg } }
    return kg.toList()
}

/** Jornales (days and money) of every worker per bucket. */
fun bucketLabor(report: Report): List<LaborTotals> {
    val buckets = reportBuckets(report.period)
    val rows = report.labor.groupBy { bucketIndex(buckets, it.date) }
    return buckets.indices.map { laborTotals(rows[it].orEmpty()) }
}

/** [laborLines] of the report, each with its jornales per bucket. */
fun laborBucketLines(report: Report): List<LaborBucketLine> {
    val buckets = reportBuckets(report.period)
    return laborGroups(report.labor).map { (line, own) ->
        val days = IntArray(buckets.size)
        own.forEach { r -> bucketIndex(buckets, r.date).takeIf { it >= 0 }?.let { days[it] += r.days } }
        LaborBucketLine(line, days.toList())
    }
}

/** Money (collections only) of every collector per bucket. */
fun bucketMoney(report: Report): List<Double> {
    val buckets = reportBuckets(report.period)
    val money = DoubleArray(buckets.size)
    report.collections.forEach { e -> bucketIndex(buckets, e.date).takeIf { it >= 0 }?.let { money[it] += e.total } }
    return money.toList()
}

/** "Informe_Semanal(2026-11-29).pdf": the period's last day identifies the file. */
fun reportFileName(period: ReportPeriod, extension: String): String {
    val kind = when (period.kind) {
        ReportKind.Weekly -> "Semanal"
        ReportKind.Monthly -> "Mensual"
        ReportKind.Annual -> "Anual"
    }
    return "Informe_$kind(${period.end}).$extension"
}
