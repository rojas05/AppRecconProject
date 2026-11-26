package com.rojasdev.apprecconproject.domain.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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
    val total: Double
) {
    /** Average price per kilo (the single price when it never changed). */
    val price: Int get() = if (kg > 0) Math.round(total / kg).toInt() else 0
}

data class LaborLine(val activity: String, val workerName: String, val days: Int, val price: Int, val total: Double)

data class ReportTotals(
    val collectors: Int,
    val kg: Double,
    val collectionTotal: Double,
    val laborDays: Int,
    val laborTotal: Double
) {
    val grandTotal: Double get() = collectionTotal + laborTotal
}

/** A per-kilo price that was applied in the period. */
data class PriceUse(val feeding: String, val price: Int, val kg: Double)

private fun iso() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

private fun parseIso(date: String): Calendar = Calendar.getInstance().apply { time = iso().parse(date)!! }

private fun Calendar.format(): String = iso().format(time)

private fun Calendar.plusDays(n: Int): Calendar = (clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, n) }

/** Weekly: the Monday-based week of [today]; monthly: its calendar month; annual: its calendar year. */
fun reportPeriod(kind: ReportKind, today: Calendar): ReportPeriod = when (kind) {
    ReportKind.Weekly -> {
        val monday = today.plusDays(-(daysIntoWeek(today) - 1))
        ReportPeriod(kind, monday.format(), monday.plusDays(6).format())
    }
    ReportKind.Monthly -> {
        val first = (today.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
        val last = (first.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH)) }
        ReportPeriod(kind, first.format(), last.format())
    }
    ReportKind.Annual -> {
        val year = today.get(Calendar.YEAR)
        ReportPeriod(kind, "$year-01-01", "$year-12-31")
    }
}

fun reportBuckets(period: ReportPeriod): List<ReportBucket> = when (period.kind) {
    ReportKind.Weekly -> {
        val start = parseIso(period.start)
        (0..6).map { start.plusDays(it).format().let { d -> ReportBucket(d, d) } }
    }
    ReportKind.Monthly -> {
        val buckets = mutableListOf<ReportBucket>()
        var cursor = parseIso(period.start)
        while (cursor.format() <= period.end) {
            val weekEnd = minOf(cursor.plusDays(7 - daysIntoWeek(cursor)).format(), period.end)
            buckets += ReportBucket(cursor.format(), weekEnd)
            cursor = parseIso(weekEnd).plusDays(1)
        }
        buckets
    }
    ReportKind.Annual -> {
        val year = period.start.take(4).toInt()
        (0..11).map { m ->
            val first = Calendar.getInstance().apply { clear(); set(year, m, 1) }
            val last = (first.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH)) }
            ReportBucket(first.format(), last.format())
        }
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
        CollectorLine(own.first().collectorId, own.first().collectorName, own.first().feeding, kgByBucket.toList(), own.sumOf { it.kg }, own.sumOf { it.total })
    }.sortedWith(compareBy({ it.name }, { it.feeding }))
}

/** Jornales grouped by activity and worker (legacy work table), sorted by activity then worker. */
fun laborLines(rows: List<LaborRow>): List<LaborLine> =
    rows.groupBy { Triple(it.activity, it.workerId, it.price) }.map { (_, own) ->
        LaborLine(own.first().activity, own.first().workerName, own.sumOf { it.days }, own.first().price, own.sumOf { laborAmount(it.days, it.price) })
    }.sortedWith(compareBy({ it.activity }, { it.workerName }))

fun reportTotals(report: Report): ReportTotals {
    val labor = laborTotals(report.labor)
    return ReportTotals(
        collectors = report.collections.map { it.collectorId }.distinct().size,
        kg = report.collections.sumOf { it.kg },
        collectionTotal = report.collections.sumOf { it.total },
        laborDays = labor.days,
        laborTotal = labor.amount
    )
}

/** Prices applied to the collections, each (feeding, price) once, with the kilos paid at it. */
fun priceUses(collections: List<CollectionEntry>): List<PriceUse> =
    collections.groupBy { it.feeding to it.price.toInt() }
        .map { (key, own) -> PriceUse(key.first, key.second, own.sumOf { it.kg }) }
        .sortedWith(compareBy({ it.feeding }, { it.price }))

/** Kilos of every collector per bucket. */
fun bucketKg(report: Report): List<Double> {
    val buckets = reportBuckets(report.period)
    val kg = DoubleArray(buckets.size)
    report.collections.forEach { e -> bucketIndex(buckets, e.date).takeIf { it >= 0 }?.let { kg[it] += e.kg } }
    return kg.toList()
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
