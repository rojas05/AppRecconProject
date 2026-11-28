package com.rojasdev.apprecconproject.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ReportRulesTest {
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d)

    private fun entry(id: Int, name: String, kg: Double, price: Double, feeding: String, date: String) =
        CollectionEntry(id, id, name, kg, kg * price, price, feeding, date)

    private fun job(worker: String, activity: String, days: Int, price: Int, date: String) =
        LaborRow(1, 1, worker, activity, days, price, "active", date, 1)

    @Test
    fun weekRunsMondayToSunday() {
        val p = reportPeriod(ReportKind.Weekly, day(2026, 11, 26)) // Thursday
        assertEquals("2026-11-23" to "2026-11-29", p.start to p.end)
        assertEquals(7, reportBuckets(p).size)
        val sunday = reportPeriod(ReportKind.Weekly, day(2026, 11, 29))
        assertEquals("2026-11-23", sunday.start)
    }

    @Test
    fun monthAndYearCoverTheCalendarPeriod() {
        val m = reportPeriod(ReportKind.Monthly, day(2026, 2, 10))
        assertEquals("2026-02-01" to "2026-02-28", m.start to m.end)
        val y = reportPeriod(ReportKind.Annual, day(2026, 6, 1))
        assertEquals("2026-01-01" to "2026-12-31", y.start to y.end)
        assertEquals(12, reportBuckets(y).size)
        assertEquals(ReportBucket("2026-02-01", "2026-02-28"), reportBuckets(y)[1])
    }

    @Test
    fun monthBucketsAreMondayWeeksClippedToTheMonth() {
        val b = reportBuckets(reportPeriod(ReportKind.Monthly, day(2026, 11, 5)))
        assertEquals(
            listOf("11-01..11-01", "11-02..11-08", "11-09..11-15", "11-16..11-22", "11-23..11-29", "11-30..11-30"),
            b.map { it.start.drop(5) + ".." + it.end.drop(5) }
        )
    }

    private val period = ReportPeriod(ReportKind.Weekly, "2026-11-23", "2026-11-29")

    @Test
    fun collectorLinesGroupByCollectorAndFeedingWithKgPerBucket() {
        val report = Report(
            period, "x",
            listOf(
                entry(1, "Rosa", 10.0, 700.0, "yes", "2026-11-23 08:00:00"),
                entry(1, "Rosa", 5.5, 700.0, "yes", "2026-11-25 09:00:00"),
                entry(1, "Rosa", 4.0, 900.0, "no", "2026-11-25 09:00:00"),
                entry(2, "Ana", 8.0, 900.0, "no", "2026-11-29 10:00:00")
            ),
            emptyList()
        )
        val lines = collectorLines(report)
        assertEquals(listOf("Ana", "Rosa", "Rosa"), lines.map { it.name })
        val rosa = lines.first { it.name == "Rosa" && it.feeding == "yes" }
        assertEquals(listOf(10.0, 0.0, 5.5, 0.0, 0.0, 0.0, 0.0), rosa.kgByBucket)
        assertEquals(15.5, rosa.kg, 0.0)
        assertEquals(10850.0, rosa.total, 0.0)
        assertEquals(700, rosa.price)
        assertEquals(8.0, lines.first { it.name == "Ana" }.kgByBucket[6], 0.0)
    }

    @Test
    fun totalsAddCollectionsAndJornales() {
        val report = Report(
            period, "x",
            listOf(entry(1, "Rosa", 10.0, 700.0, "yes", "2026-11-23 08:00:00"), entry(2, "Ana", 2.0, 900.0, "no", "2026-11-24 08:00:00")),
            listOf(job("Jairo", "Desyerbe", 9, 50_000, "2026-11-24"), job("Luz", "Abonado", 6, 50_000, "2026-11-25"))
        )
        val t = reportTotals(report)
        assertEquals(2, t.collectors)
        assertEquals(12.0, t.kg, 0.0)
        assertEquals(8800.0, t.collectionTotal, 0.0)
        assertEquals(15, t.laborDays)
        assertEquals(750_000.0, t.laborTotal, 0.0)
        assertEquals(758_800.0, t.grandTotal, 0.0)
    }

    @Test
    fun laborLinesGroupByActivityAndWorker() {
        val lines = laborLines(
            listOf(
                job("Jairo", "Desyerbe", 3, 50_000, "2026-11-23"),
                job("Jairo", "Desyerbe", 2, 50_000, "2026-11-24"),
                job("Jairo", "Abonado", 1, 55_000, "2026-11-24")
            )
        )
        assertEquals(listOf("Abonado", "Desyerbe"), lines.map { it.activity })
        assertEquals(5, lines.first { it.activity == "Desyerbe" }.days)
        assertEquals(250_000.0, lines.first { it.activity == "Desyerbe" }.total, 0.0)
    }

    @Test
    fun priceUsesListEachFeedingPriceOnce() {
        val uses = priceUses(
            listOf(
                entry(1, "A", 1.0, 700.0, "yes", "d"), entry(2, "B", 2.0, 700.0, "yes", "d"),
                entry(3, "C", 4.0, 800.0, "yes", "d"), entry(4, "D", 1.0, 900.0, "no", "d")
            )
        )
        assertEquals(listOf(Triple("no", 900, 1.0), Triple("yes", 700, 3.0), Triple("yes", 800, 4.0)), uses.map { Triple(it.feeding, it.price, it.kg) })
    }

    @Test
    fun bucketKgSumsEveryCollector() {
        val report = Report(
            period, "x",
            listOf(entry(1, "A", 1.5, 1.0, "yes", "2026-11-23 01:00:00"), entry(2, "B", 2.0, 1.0, "no", "2026-11-23 02:00:00")),
            emptyList()
        )
        assertEquals(3.5, bucketKg(report)[0], 0.0)
    }

    @Test
    fun bucketMoneyAndFileName() {
        val report = Report(period, "x", listOf(entry(1, "A", 2.0, 700.0, "yes", "2026-11-24 01:00:00")), emptyList())
        assertEquals(1400.0, bucketMoney(report)[1], 0.0)
        assertEquals("Informe_Semanal(2026-11-29).pdf", reportFileName(period, "pdf"))
    }

    private fun weekReport(collections: List<CollectionEntry>, labor: List<LaborRow>) =
        Report(reportPeriod(ReportKind.Weekly, day(2026, 11, 25)), "2026-11-29 10:00:00", collections, labor)

    @Test
    fun bucketLaborSumsDaysAndMoneyPerBucket() {
        val report = weekReport(
            emptyList(),
            listOf(
                job("Jairo", "Desyerbe", 1, 50_000, "2026-11-23"),
                job("Luis", "Desyerbe", 1, 50_000, "2026-11-23"),
                job("Jairo", "Abonado", 2, 55_000, "2026-11-25")
            )
        )
        val buckets = bucketLabor(report)
        assertEquals(7, buckets.size)
        assertEquals(LaborTotals(2, 100_000.0), buckets[0])
        assertEquals(LaborTotals(0, 0.0), buckets[1])
        assertEquals(LaborTotals(2, 110_000.0), buckets[2])
    }

    @Test
    fun laborBucketLinesSpreadEachLineDaysOverTheBuckets() {
        val report = weekReport(
            emptyList(),
            listOf(
                job("Jairo", "Desyerbe", 1, 50_000, "2026-11-23"),
                job("Jairo", "Desyerbe", 1, 50_000, "2026-11-24"),
                job("Jairo", "Abonado", 1, 55_000, "2026-11-28")
            )
        )
        val lines = laborBucketLines(report)
        assertEquals(laborLines(report.labor), lines.map { it.line })
        assertEquals(listOf(0, 0, 0, 0, 0, 1, 0), lines[0].daysByBucket)
        assertEquals(listOf(1, 1, 0, 0, 0, 0, 0), lines[1].daysByBucket)
    }

    @Test
    fun priceUsesKeepTheFirstAndLastDayOfEachPrice() {
        val uses = priceUses(
            listOf(
                entry(1, "Ana", 10.0, 650.0, "yes", "2026-11-02 08:00:00"),
                entry(2, "Ana", 10.0, 650.0, "yes", "2026-11-01 08:00:00"),
                entry(3, "Ana", 10.0, 700.0, "yes", "2026-11-03 08:00:00")
            )
        )
        assertEquals(listOf("2026-11-01" to "2026-11-02", "2026-11-03" to "2026-11-03"), uses.map { it.from to it.to })
    }

    private fun paidEntry(id: Int, name: String, kg: Double, price: Double, feeding: String, date: String, status: String) =
        CollectionEntry(id, id, name, kg, kg * price, price, feeding, date, status)

    @Test
    fun feedingSubtotalsAddUpToTheTotalAndKeepTheirOwnPrice() {
        val report = Report(
            period, "x",
            listOf(
                entry(1, "Rosa", 10.0, 700.0, "yes", "2026-11-23 08:00:00"),
                entry(1, "Rosa", 4.0, 900.0, "no", "2026-11-25 09:00:00"),
                entry(2, "Ana", 8.0, 900.0, "no", "2026-11-25 10:00:00")
            ),
            emptyList()
        )
        val subs = feedingSubtotals(collectorLines(report))
        assertEquals(listOf("yes", "no"), subs.map { it.feeding })
        val yes = subs[0]
        val no = subs[1]
        assertEquals(10.0, yes.kg, 0.0)
        assertEquals(7_000.0, yes.total, 0.0)
        assertEquals(700, yes.price)
        assertEquals(12.0, no.kg, 0.0)
        assertEquals(10_800.0, no.total, 0.0)
        assertEquals(900, no.price)
        assertEquals(1.0 * 10.0, yes.kgByBucket[0], 0.0)
        assertEquals(12.0, no.kgByBucket[2], 0.0)
        val totals = reportTotals(report)
        assertEquals(totals.kg, subs.sumOf { it.kg }, 0.0)
        assertEquals(totals.collectionTotal, subs.sumOf { it.total }, 0.0)
    }

    @Test
    fun aCollectorLineIsPendingWhenAnyOfItsRecordsIsStillOpen() {
        val report = Report(
            period, "x",
            listOf(
                paidEntry(1, "Rosa", 10.0, 700.0, "yes", "2026-11-23", "archive"),
                paidEntry(2, "Rosa", 5.0, 700.0, "yes", "2026-11-24", "active"),
                paidEntry(3, "Rosa", 4.0, 900.0, "no", "2026-11-24", "archive"),
                paidEntry(4, "Ana", 8.0, 900.0, "no", "2026-11-25", "archive")
            ),
            emptyList()
        )
        val byKey = collectorLines(report).associate { (it.name to it.feeding) to it.pending }
        assertEquals(mapOf(("Ana" to "no") to false, ("Rosa" to "no") to false, ("Rosa" to "yes") to true), byKey)
        assertEquals(10.0 * 700 + 4.0 * 900 + 8.0 * 900, reportTotals(report).paidTotal, 0.0)
    }

    @Test
    fun aLaborLineIsPendingWhenAnyJornalIsStillOpenAndPaidTotalSkipsIt() {
        val rows = listOf(
            LaborRow(1, 1, "Luis", "Poda", 2, 50_000, "archive", "2026-11-23", 1),
            LaborRow(2, 1, "Luis", "Poda", 1, 50_000, "active", "2026-11-24", 1),
            LaborRow(3, 2, "Ana", "Riego", 1, 40_000, "archive", "2026-11-24", 2)
        )
        val lines = laborLines(rows).associate { it.workerName to it.pending }
        assertEquals(mapOf("Luis" to true, "Ana" to false), lines)
        assertEquals(140_000.0, reportTotals(Report(period, "x", emptyList(), rows)).paidTotal, 0.0)
    }
}
