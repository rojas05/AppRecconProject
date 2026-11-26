package com.rojasdev.apprecconproject.ui.recollection

import com.rojasdev.apprecconproject.domain.model.PaidRow
import com.rojasdev.apprecconproject.domain.model.applyKey
import com.rojasdev.apprecconproject.domain.model.canDeleteCollector
import com.rojasdev.apprecconproject.domain.model.collectionTotal
import com.rojasdev.apprecconproject.domain.model.compactMoney
import com.rojasdev.apprecconproject.domain.model.dayLabel
import com.rojasdev.apprecconproject.domain.model.groupPaidByWeek
import com.rojasdev.apprecconproject.domain.model.kgByDay
import com.rojasdev.apprecconproject.domain.model.parseKg
import com.rojasdev.apprecconproject.domain.model.weekLabel
import com.rojasdev.apprecconproject.domain.model.weekStart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RecollectionRulesTest {

    @Test
    fun totalWithAndWithoutFeedingUsesEachPrice() {
        assertEquals(19_950.0, collectionTotal(28.5, 700), 0.001) // con alimentación
        assertEquals(25_650.0, collectionTotal(28.5, 900), 0.001) // sin alimentación
    }

    @Test
    fun kgAcceptsCommaAndRejectsZeroOrGarbage() {
        assertEquals(28.5, parseKg("28,5")!!, 0.0)
        assertNull(parseKg("0"))
        assertNull(parseKg(""))
        assertNull(parseKg(","))
    }

    @Test
    fun keypadBuildsNumberWithOneCommaTwoDecimalsAndBackspace() {
        assertEquals("28,5", "28,5".fold("") { s, c -> applyKey(s, c) })
        assertEquals("0,", applyKey("", ','))
        assertEquals("1,5", applyKey("1,5", ','))
        assertEquals("1,25", applyKey("1,25", '9'))
        assertEquals("7", applyKey("0", '7'))
        assertEquals("2", applyKey("28", null))
    }

    @Test
    fun collectorWithPendingCollectionsCannotBeDeleted() {
        assertFalse(canDeleteCollector(3, listOf(1L, 3L)))
        assertTrue(canDeleteCollector(2, listOf(1L, 3L)))
        assertTrue(canDeleteCollector(2, emptyList()))
    }

    @Test
    fun kgByDaySumsPerDayAndFillsGapsWithZero() {
        val days = listOf("2026-11-24", "2026-11-25", "2026-11-26")
        val data = listOf("2026-11-26 10:42:00" to 72.0, "2026-11-26 16:15:00" to 70.5, "2026-11-24 08:00:00" to 10.0)
        assertEquals(listOf(10.0, 0.0, 142.5), kgByDay(data, days))
    }

    @Test
    fun weekStartsOnMondayAndLabelsWeek() {
        assertEquals("2026-11-23", weekStart("2026-11-29 18:00:00")) // Sunday
        assertEquals("2026-11-23", weekStart("2026-11-23 06:00:00")) // Monday
        assertEquals("Semana del 23 al 29 de noviembre", weekLabel("2026-11-23"))
        assertEquals("Semana del 28 de septiembre al 4 de octubre", weekLabel("2026-09-28"))
    }

    @Test
    fun paidCollectionsGroupByWeekNewestFirstAndSumPerCollector() {
        val weeks = groupPaidByWeek(
            listOf(
                PaidRow(1, "Rosa", "2026-11-25 09:00:00", 100.0, 70_000.0),
                PaidRow(1, "Rosa", "2026-11-24 09:00:00", 50.0, 35_000.0),
                PaidRow(2, "Jairo", "2026-11-17 09:00:00", 40.0, 36_000.0)
            )
        )
        assertEquals(listOf("2026-11-23", "2026-11-16"), weeks.map { it.start })
        assertEquals(150.0, weeks[0].items.single().kg, 0.0)
        assertEquals(105_000.0, weeks[0].items.single().total, 0.0)
    }

    @Test
    fun compactMoneyUsesMillionsOnlyAboveAMillion() {
        assertEquals("$ 873.600", compactMoney(873_600.0))
        assertEquals("$ 1,55 M", compactMoney(1_550_000.0))
    }

    @Test
    fun dayLabelSaysHoyAyerOrWeekday() {
        val today = Calendar.getInstance().apply { clear(); set(2026, Calendar.NOVEMBER, 26, 12, 0) }
        assertEquals("Hoy", dayLabel("2026-11-26 10:42:00", today))
        assertEquals("Ayer", dayLabel("2026-11-25 10:42:00", today))
        assertEquals("Lunes", dayLabel("2026-11-23 15:50:00", today))
    }
}
