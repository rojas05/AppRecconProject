package com.rojasdev.apprecconproject.data.export

import com.rojasdev.apprecconproject.domain.model.LaborLine
import com.rojasdev.apprecconproject.domain.model.PriceUse
import org.junit.Assert.assertEquals
import org.junit.Test

class ReportFormatTest {
    private val range = { a: String, b: String -> "$a al $b" }

    @Test
    fun shortDayAlwaysEndsWithOneDot() {
        assertEquals("2 nov.", shortDayText("2026-11-02"))
    }

    @Test
    fun weekShortLabelSharesTheMonthWhenPossible() {
        assertEquals("18 al 24 de nov.", weekShortLabel("2026-11-18", "2026-11-24", range))
        assertEquals("28 de oct. al 3 de nov.", weekShortLabel("2026-10-28", "2026-11-03", range))
    }

    @Test
    fun weekShortLabelOfOneDayIsJustThatDay() {
        assertEquals("1 de nov.", weekShortLabel("2026-11-01", "2026-11-01", range))
    }

    @Test
    fun barDayRangeIsShort() {
        assertEquals("1 al 8", barDayRange("2026-11-01", "2026-11-08", range))
        assertEquals("30", barDayRange("2026-11-30", "2026-11-30", range))
    }

    @Test
    fun weekPeriodNamesTheMonthOnceWhenItIsShared() {
        assertEquals("23 al 29 de noviembre de 2026", weekPeriodText("2026-11-23", "2026-11-29", range))
        assertEquals("26 de octubre al 1 de noviembre de 2026", weekPeriodText("2026-10-26", "2026-11-01", range))
        assertEquals("28 de diciembre de 2026 al 3 de enero de 2027", weekPeriodText("2026-12-28", "2027-01-03", range))
    }

    @Test
    fun wholeKgDropsTheDecimal() {
        assertEquals("8.296", wholeKgText(8_295.5))
    }

    @Test
    fun priceRangesReadInOrderOfUse() {
        val until = { d: String -> "hasta el $d" }
        val since = { d: String -> "desde el $d" }
        val uses = listOf(
            PriceUse("yes", 700, 10.0, "2026-11-03", "2026-11-28"),
            PriceUse("yes", 650, 5.0, "2026-11-01", "2026-11-02")
        )
        assertEquals("$ 650 hasta el 2 nov. · $ 700 desde el 3 nov.", priceRangeText(uses, until, since))
        assertEquals("$ 900", priceRangeText(listOf(PriceUse("no", 900, 1.0, "2026-11-01", "2026-11-30")), until, since))
    }

    @Test
    fun laborRatesListEachActivityOnce() {
        val lines = listOf(
            LaborLine("Desyerbe", "Ana", 2, 50000, 100000.0),
            LaborLine("Desyerbe", "Luis", 1, 50000, 50000.0),
            LaborLine("Fumigación", "Ana", 1, 55000, 55000.0)
        )
        assertEquals("Desyerbe $ 50.000 · Fumigación $ 55.000", laborRatesText(lines))
    }

    @Test
    fun processedDateHasNoTime() {
        assertEquals("24 de noviembre de 2026", processedDateText("2026-11-24 16:15:00"))
        assertEquals("Noviembre", monthName("2026-11-01"))
    }
}
