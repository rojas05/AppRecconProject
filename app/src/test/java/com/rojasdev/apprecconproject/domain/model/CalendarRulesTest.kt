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
}
