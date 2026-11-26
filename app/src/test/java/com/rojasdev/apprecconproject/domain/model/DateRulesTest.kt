package com.rojasdev.apprecconproject.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class DateRulesTest {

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
    fun nextDayStartsAtLocalMidnight() {
        val evening = day(2026, 11, 26).apply { set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 30) }
        assertEquals(30 * 60 * 1000L, millisUntilNextDay(evening))
        assertEquals(24 * 60 * 60 * 1000L, millisUntilNextDay(day(2026, 11, 26)))
    }
}
