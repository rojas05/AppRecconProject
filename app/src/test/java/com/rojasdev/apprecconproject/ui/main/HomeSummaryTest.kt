package com.rojasdev.apprecconproject.ui.main

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class HomeSummaryTest {

    private fun day(year: Int, month: Int, dayOfMonth: Int) =
        Calendar.getInstance().apply { clear(); set(year, month - 1, dayOfMonth) }

    @Test
    fun lastDaysCrossesMonthAndYearOldestFirst() {
        assertEquals(
            listOf("2026-12-27", "2026-12-28", "2026-12-29", "2026-12-30", "2026-12-31", "2027-01-01", "2027-01-02"),
            lastDays(day(2027, 1, 2))
        )
    }

    @Test
    fun weekStartsOnMonday() {
        assertEquals(1, daysIntoWeek(day(2026, 11, 23))) // Monday
        assertEquals(3, daysIntoWeek(day(2026, 11, 25))) // Wednesday
        assertEquals(7, daysIntoWeek(day(2026, 11, 29))) // Sunday
    }

    @Test
    fun greetingFollowsTheHour() {
        assertEquals("Buenos días", greeting(6))
        assertEquals("Buenas tardes", greeting(12))
        assertEquals("Buenas noches", greeting(19))
    }

    @Test
    fun numbersUseColombianGrouping() {
        assertEquals("1.248", formatNumber(1248.0))
        assertEquals("873.600", formatNumber(873600.0))
        assertEquals("12,5", formatNumber(12.5))
        assertEquals("0", formatNumber(0.0))
    }

    @Test
    fun dateLabelIsSpanishAndCapitalized() {
        assertEquals("Martes 24 de noviembre", dateLabel(day(2026, 11, 24)))
    }
}
