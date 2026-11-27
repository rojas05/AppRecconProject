package com.rojasdev.apprecconproject.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarRulesTest {
    @Test
    fun monthStartsOnTheRightWeekday() {
        assertEquals(6, leadingBlanks(2026, 11)) // 1 Nov 2026 is a Sunday
        assertEquals(0, leadingBlanks(2026, 6)) // 1 Jun 2026 is a Monday
        assertEquals(2, leadingBlanks(2026, 7)) // 1 Jul 2026 is a Wednesday
    }

    @Test
    fun marksCollectionAndLaborDays() {
        val days = markedDays(2026, 2, setOf("2026-02-03", "2026-02-28"), setOf("2026-02-03", "2026-03-01"))
        assertEquals(28, days.size)
        assertEquals(MarkedDay("2026-02-03", 3, hasCollection = true, hasWork = true), days[2])
        assertEquals(MarkedDay("2026-02-28", 28, hasCollection = true, hasWork = false), days[27])
        assertEquals(MarkedDay("2026-02-01", 1, hasCollection = false, hasWork = false), days[0])
    }

    @Test
    fun leapYearFebruaryHas29Days() {
        assertEquals(29, markedDays(2028, 2, emptySet(), emptySet()).size)
    }

    @Test
    fun weekIsMondayFirst() {
        val week = weekOf(java.time.LocalDate.of(2026, 11, 25)) // Wednesday
        assertEquals(java.time.LocalDate.of(2026, 11, 23), week.first())
        assertEquals(java.time.LocalDate.of(2026, 11, 29), week.last())
        assertEquals(7, week.size)
    }

    @Test
    fun sundayBelongsToTheWeekThatStartedOnMonday() {
        assertEquals(java.time.LocalDate.of(2026, 11, 23), weekOf(java.time.LocalDate.of(2026, 11, 29)).first())
    }

    @Test
    fun weekCrossesMonthAndYearEnds() {
        val week = weekOf(java.time.LocalDate.of(2026, 12, 31)) // Thursday
        assertEquals(java.time.LocalDate.of(2026, 12, 28), week.first())
        assertEquals(java.time.LocalDate.of(2027, 1, 3), week.last())
    }

    @Test
    fun `changing the month keeps the day number, clamped to the month length`() {
        assertEquals(java.time.LocalDate.of(2026, 12, 24), dayInMonth(java.time.LocalDate.of(2026, 11, 24), 2026, 12))
        assertEquals(java.time.LocalDate.of(2027, 2, 28), dayInMonth(java.time.LocalDate.of(2027, 1, 31), 2027, 2))
        assertEquals(java.time.LocalDate.of(2028, 2, 29), dayInMonth(java.time.LocalDate.of(2026, 3, 31), 2028, 2))
    }
}
