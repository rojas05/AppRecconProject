package com.rojasdev.apprecconproject.ui.common

import com.rojasdev.apprecconproject.R
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FormattersTest {

    private fun day(year: Int, month: Int, dayOfMonth: Int) =
        LocalDate.of(year, month, dayOfMonth)

    @Test
    fun greetingFollowsTheHour() {
        assertEquals(R.string.common_greeting_morning, greetingRes(6))
        assertEquals(R.string.common_greeting_afternoon, greetingRes(12))
        assertEquals(R.string.common_greeting_night, greetingRes(19))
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
        assertEquals("Martes 24 de noviembre", dateLabel(day(2026, 11, 24), "EEEE d 'de' MMMM"))
    }

    @Test
    fun compactMoneyUsesMillionsOnlyAboveAMillion() {
        assertEquals("$ 873.600", compactMoney(873_600.0))
        assertEquals("$ 1,55 M", compactMoney(1_550_000.0))
    }

    @Test
    fun monthNamesAreSpanishAndCapitalized() {
        val names = monthNames()
        assertEquals(12, names.size)
        assertEquals("Enero", names[0])
        assertEquals("Diciembre", names[11])
    }

    @Test
    fun weekdayNameIsSpanishAndCapitalized() {
        assertEquals("Lunes", weekdayName("2026-11-23"))
    }

    @Test
    fun weekRangeSkipsTheMonthWhenItDoesNotChange() {
        val pattern = "d 'de' MMMM"
        assertEquals("23" to "29 de noviembre", weekRange("2026-11-23", "2026-11-29", pattern))
        assertEquals("28 de septiembre" to "4 de octubre", weekRange("2026-09-28", "2026-10-04", pattern))
    }

    @Test
    fun `time of day reads in 12 hours as in Colombia`() {
        // The JDK joins "a. m." with a no-break space (U+00A0 or U+202F, by version): compare it as a plain space.
        fun plain(s: String) = s.replace(' ', ' ').replace(' ', ' ')
        assertEquals("7:45 a. m.", plain(timeLabel(java.time.LocalTime.of(7, 45))))
        assertEquals("1:05 p. m.", plain(timeLabel(java.time.LocalTime.of(13, 5))))
    }
}
