package com.rojasdev.apprecconproject.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptRulesTest {
    private fun entry(collector: Int, kg: Double, price: Double, feeding: String, date: String) =
        CollectionEntry(1, collector, "Rosa", kg, kg * price, price, feeding, date)

    private fun job(worker: Int, activity: String, days: Int, price: Int, date: String) =
        LaborRow(1, worker, "Jairo", activity, days, price, "archive", date, 1)

    @Test
    fun collectionReceiptGroupsByFeedingAndPriceWithinTheWeek() {
        val entries = listOf(
            entry(1, 100.0, 700.0, "yes", "2026-11-18 10:00:00"),
            entry(1, 355.0, 700.0, "yes", "2026-11-20 10:00:00"),
            entry(1, 122.5, 900.0, "no", "2026-11-24 09:00:00"),
            entry(1, 50.0, 700.0, "yes", "2026-11-25 09:00:00"), // same week, other price line
            entry(2, 80.0, 700.0, "yes", "2026-11-19 09:00:00") // other collector
        )
        val r = collectionReceipt(entries, 1, "2026-11-23", "2026-11-26 08:00:00")!!
        assertEquals(ReceiptKind.Collection, r.kind)
        assertEquals("Rosa", r.person)
        assertEquals("2026-11-23" to "2026-11-29", r.start to r.end)
        assertEquals(listOf(ReceiptLine("yes", 50.0, 700, 35000.0), ReceiptLine("no", 122.5, 900, 110250.0)), r.lines)
        assertEquals(145250.0, r.total, 0.001)

        val first = collectionReceipt(entries, 1, "2026-11-16", "x")!!
        assertEquals(listOf(ReceiptLine("yes", 455.0, 700, 318500.0)), first.lines)
        assertEquals(455.0, first.quantity, 0.001)
    }

    @Test
    fun laborReceiptGroupsByActivity() {
        val rows = listOf(
            job(7, "Desyerbe", 3, 50000, "2026-11-23 09:00:00"),
            job(7, "Desyerbe", 2, 50000, "2026-11-25 09:00:00"),
            job(7, "Poda", 1, 60000, "2026-11-26 09:00:00"),
            job(8, "Poda", 4, 60000, "2026-11-26 09:00:00")
        )
        val r = laborReceipt(rows, 7, "2026-11-23", "p")!!
        assertEquals(ReceiptKind.Labor, r.kind)
        assertEquals(listOf(ReceiptLine("Desyerbe", 5.0, 50000, 250000.0), ReceiptLine("Poda", 1.0, 60000, 60000.0)), r.lines)
        assertEquals(310000.0, r.total, 0.001)
        assertEquals(6.0, r.quantity, 0.001)
    }

    @Test
    fun collectionHistoryIsPerDayAscendingWithSubtotals() {
        val entries = listOf(
            entry(1, 50.0, 700.0, "yes", "2026-11-25 09:00:00"),
            entry(1, 100.0, 700.0, "yes", "2026-11-23 10:00:00"),
            entry(1, 20.0, 900.0, "no", "2026-11-23 15:00:00"),
            entry(1, 999.0, 700.0, "yes", "2026-11-22 10:00:00"), // previous week
            entry(2, 80.0, 700.0, "yes", "2026-11-23 09:00:00") // other collector
        )
        val r = collectionReceipt(entries, 1, "2026-11-23", "p")!!
        assertEquals(listOf("2026-11-23", "2026-11-25"), r.days.map { it.date })
        val monday = r.days[0]
        assertEquals(listOf(ReceiptRow("yes", 100.0, 700, 70000.0), ReceiptRow("no", 20.0, 900, 18000.0)), monday.rows.map { it.copy(time = null) })
        assertEquals(120.0, monday.quantity, 0.001)
        assertEquals(88000.0, monday.total, 0.001)
        assertEquals(r.total, r.days.sumOf { it.total }, 0.001)
        assertEquals(r.quantity, r.days.sumOf { it.quantity }, 0.001)
    }

    @Test
    fun laborHistoryKeepsJornalesPerDay() {
        val rows = listOf(
            job(7, "Poda", 1, 60000, "2026-11-26 09:00:00"),
            job(7, "Desyerbe", 3, 50000, "2026-11-23 09:00:00"),
            job(7, "Poda", 2, 60000, "2026-11-23 11:00:00")
        )
        val r = laborReceipt(rows, 7, "2026-11-23", "p")!!
        assertEquals(listOf("2026-11-23", "2026-11-26"), r.days.map { it.date })
        assertEquals(listOf(ReceiptRow("Desyerbe", 3.0, 50000, 150000.0), ReceiptRow("Poda", 2.0, 60000, 120000.0)), r.days[0].rows.map { it.copy(time = null) })
        assertEquals(5.0, r.days[0].quantity, 0.001)
        assertEquals(330000.0, r.total, 0.001)
        assertEquals(r.total, r.days.sumOf { it.total }, 0.001)
    }

    @Test
    fun aSingleDayWeekHasOneDay() {
        val r = collectionReceipt(listOf(entry(1, 10.0, 700.0, "yes", "2026-11-29 08:00:00")), 1, "2026-11-23", "p")!!
        assertEquals(1, r.days.size)
        assertEquals("2026-11-29", r.days[0].date)
    }

    @Test
    fun noPaymentInTheWeekGivesNoReceipt() {
        assertNull(collectionReceipt(emptyList(), 1, "2026-11-23", "p"))
        assertNull(laborReceipt(emptyList(), 1, "2026-11-23", "p"))
    }

    @Test
    fun fileNameCarriesNameAndWeekEnd() {
        val r = Receipt(ReceiptKind.Labor, "Jairo Gómez", "2026-11-23", "2026-11-29", emptyList(), "p")
        assertEquals("Comprobante_Jairo_Gómez(2026-11-29).pdf", receiptFileName(r))
    }

    @Test
    fun historyRowsCarryTheTimeOfDayWhenStored() {
        val r = collectionReceipt(
            listOf(entry(1, 10.0, 700.0, "yes", "2026-11-24 07:45:10"), entry(1, 5.0, 900.0, "no", "2026-11-24 00:00:00")),
            1, "2026-11-23", "2026-11-29 18:00:00"
        )!!
        assertEquals(listOf(null, java.time.LocalTime.of(7, 45)), r.days.single().rows.map { it.time })
        val l = laborReceipt(listOf(job(1, "Poda", 2, 50_000, "2026-11-25 13:05:00")), 1, "2026-11-23", "2026-11-29 18:00:00")!!
        assertEquals(java.time.LocalTime.of(13, 5), l.days.single().rows.single().time)
    }
}
