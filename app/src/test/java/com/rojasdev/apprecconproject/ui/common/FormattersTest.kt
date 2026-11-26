package com.rojasdev.apprecconproject.ui.common

import com.rojasdev.apprecconproject.R
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class FormattersTest {

    private fun day(year: Int, month: Int, dayOfMonth: Int) =
        Calendar.getInstance().apply { clear(); set(year, month - 1, dayOfMonth) }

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
}
