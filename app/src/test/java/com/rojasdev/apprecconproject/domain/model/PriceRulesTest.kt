package com.rojasdev.apprecconproject.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceRulesTest {
    private fun p(id: Int, name: String, cost: Int, status: String, date: String) = PriceSetting(id, name, cost, status, date)

    private val all = listOf(
        p(1, "yes", 650, "archived", "2026-08-04 08:00:00"),
        p(2, "no", 850, "archived", "2026-08-04 08:00:00"),
        p(3, "Desyerbe", 45000, "archived", "2026-08-04 08:00:00"),
        p(4, "Desyerbe", 50000, "active", "2026-10-12 09:00:00"),
        p(5, "yes", 700, "active", "2026-11-03 07:30:00"),
        p(6, "no", 900, "active", "2026-11-03 07:30:00")
    )

    @Test
    fun historyKeepsEndDatesAndRises() {
        val h = buildPriceHistory(all)
        val oldYes = h.first { it.price.id == 1 }
        assertEquals("2026-11-02", oldYes.endDate)
        assertNull(oldYes.rise)
        val yes = h.first { it.price.id == 5 }
        assertNull(yes.endDate)
        assertEquals(50, yes.rise)
        assertEquals(5000, h.first { it.price.id == 4 }.rise)
        assertEquals("2026-10-11", h.first { it.price.id == 3 }.endDate)
    }

    @Test
    fun historyIsNewestFirstAndSpansMonths() {
        val h = buildPriceHistory(all)
        assertEquals(listOf(5, 6, 4, 1, 2, 3).sorted(), h.map { it.price.id!! }.sorted())
        assertEquals(h.map { it.price.date }, h.map { it.price.date }.sortedDescending())
        val months = groupByMonth(h)
        assertEquals(listOf("2026-11", "2026-10", "2026-08"), months.map { it.key })
        assertEquals(2, months[0].entries.size)
    }

    @Test
    fun priceDropIsNegativeRise() {
        val h = buildPriceHistory(listOf(p(1, "yes", 700, "archived", "2026-01-01 00:00:00"), p(2, "yes", 650, "active", "2026-02-01 00:00:00")))
        assertEquals(-50, h.first { it.price.id == 2 }.rise)
        assertEquals("2026-01-31", h.first { it.price.id == 1 }.endDate)
    }

    @Test
    fun endDateCrossesYear() {
        assertEquals("2025-12-31", dayBefore("2026-01-01 10:00:00"))
    }

    @Test
    fun filtersSplitCollectionAndLabor() {
        val h = buildPriceHistory(all)
        assertEquals(4, h.filterBy(PriceFilter.COLLECTION).size)
        assertEquals(2, h.filterBy(PriceFilter.LABOR).size)
        assertEquals(6, h.filterBy(PriceFilter.ALL).size)
    }

    @Test
    fun priceKinds() {
        assertEquals(PriceKind.WITH_FEEDING, p(1, "yes", 1, "active", "").kind)
        assertEquals(PriceKind.WITHOUT_FEEDING, p(1, "no", 1, "active", "").kind)
        assertEquals(PriceKind.WORK, p(1, "Poda", 1, "active", "").kind)
    }

    @Test
    fun workPriceLimitIsLegacyFive() {
        assertTrue(canAddWorkPrice(4))
        assertFalse(canAddWorkPrice(5))
        assertEquals(1, remainingWorkPrices(4))
        assertEquals(0, remainingWorkPrices(7))
    }

    @Test
    fun keypadBuildsAmounts() {
        var s = ""
        s = keypadInput(s, "0"); assertEquals("", s)
        s = keypadInput(s, "7"); s = keypadInput(s, "5"); s = keypadInput(s, "0")
        assertEquals("750", s)
        assertEquals("750000", keypadInput(s, "000"))
        assertEquals("75", keypadInput(s, KEY_BACKSPACE))
        assertEquals("", keypadInput("", KEY_BACKSPACE))
        assertEquals("", keypadInput("", "000"))
    }

    @Test
    fun keypadStopsAtMaxDigits() {
        val full = "9".repeat(PRICE_MAX_DIGITS)
        assertEquals(full, keypadInput(full, "1"))
        assertEquals("9".repeat(PRICE_MAX_DIGITS - 1), keypadInput("9".repeat(PRICE_MAX_DIGITS - 1), "000"))
    }

    @Test
    fun parsePriceNeedsPositiveNumber() {
        assertEquals(750, parsePrice("750"))
        assertNull(parsePrice(""))
        assertNull(parsePrice("0"))
    }

    @Test
    fun themeModeMapping() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("garbage"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey(ThemeMode.DARK.key))
        assertTrue(ThemeMode.SYSTEM.isDark(true))
        assertFalse(ThemeMode.SYSTEM.isDark(false))
        assertTrue(ThemeMode.DARK.isDark(false))
        assertFalse(ThemeMode.LIGHT.isDark(true))
    }

    @Test fun `setup is needed when either kilo price is missing or zero`() {
        assertTrue(needsPriceSetup(null, null))
        assertTrue(needsPriceSetup(700, null))
        assertTrue(needsPriceSetup(null, 900))
        assertTrue(needsPriceSetup(0, 900))
        assertFalse(needsPriceSetup(700, 900))
    }

    @Test fun `setup input accepts only a positive whole amount`() {
        assertEquals(700, parsePrice("700"))
        assertNull(parsePrice("0"))
        assertNull(parsePrice(""))
        assertEquals("12", priceDigits("1a2,."))
        assertEquals("", priceDigits("abc"))
    }
}
