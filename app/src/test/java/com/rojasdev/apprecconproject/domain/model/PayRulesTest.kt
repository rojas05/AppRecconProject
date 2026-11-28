package com.rojasdev.apprecconproject.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PayRulesTest {

    private fun entry(id: Int, date: String, kg: Double, price: Double, feeding: String) =
        CollectionEntry(id, 1, "Ana", kg, kg * price, price, feeding, date)

    private fun labor(id: Int, date: String, days: Int, price: Int) =
        LaborRow(id, 1, "Luis", "Poda", days, price, "pending", date, 1)

    @Test
    fun collectionLinesAreOldestFirstWithPerRowFeedingAndTotalsAreTheSum() {
        val detail = collectionPayDetail(
            listOf(
                entry(2, "2026-11-24 16:15:00", 10.0, 800.0, "no"),
                entry(1, "2026-11-23 07:00:00", 12.5, 700.0, "yes")
            )
        )
        assertEquals(listOf(1, 2), detail.lines.map { it.id })
        assertEquals(listOf(true, false), detail.lines.map { it.withFeeding })
        assertEquals(listOf(700.0, 800.0), detail.lines.map { it.price })
        assertEquals(12.5 * 700, detail.lines[0].amount, 0.0)
        assertEquals(22.5, detail.kg, 0.0)
        assertEquals(detail.lines.sumOf { it.amount }, detail.total, 0.0)
    }

    @Test
    fun emptyCollectionDetailIsZero() {
        val detail = collectionPayDetail(emptyList())
        assertTrue(detail.lines.isEmpty())
        assertEquals(0.0, detail.total, 0.0)
    }

    @Test
    fun laborLinesAreOldestFirstAndGanadoIsDaysTimesPrice() {
        val detail = laborPayDetail(
            listOf(
                labor(2, "2026-11-27 07:00:00", 2, 50_000),
                labor(1, "2026-11-26 00:00:00", 1, 40_000)
            )
        )
        assertEquals(listOf(1, 2), detail.lines.map { it.id })
        assertEquals(listOf(40_000.0, 100_000.0), detail.lines.map { it.amount })
        assertEquals(3, detail.days)
        assertEquals(140_000.0, detail.total, 0.0)
    }
}
