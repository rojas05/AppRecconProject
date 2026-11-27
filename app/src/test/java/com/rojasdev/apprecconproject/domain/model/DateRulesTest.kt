package com.rojasdev.apprecconproject.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class DateRulesTest {

    private fun day(year: Int, month: Int, dayOfMonth: Int) =
        LocalDate.of(year, month, dayOfMonth)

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
        val zone = ZoneId.of("America/Bogota")
        val evening = ZonedDateTime.of(2026, 11, 26, 23, 30, 0, 0, zone)
        assertEquals(30 * 60 * 1000L, millisUntilNextDay(evening))
        assertEquals(24 * 60 * 60 * 1000L, millisUntilNextDay(ZonedDateTime.of(2026, 11, 26, 0, 0, 0, 0, zone)))
    }

    @Test
    fun nextDayFollowsDstChanges() {
        val madrid = ZoneId.of("Europe/Madrid")
        // 2026-03-29 has 23 hours (02:00 -> 03:00), 2026-10-25 has 25 (03:00 -> 02:00).
        assertEquals(23 * 3_600_000L, millisUntilNextDay(ZonedDateTime.of(2026, 3, 29, 0, 0, 0, 0, madrid)))
        assertEquals(25 * 3_600_000L, millisUntilNextDay(ZonedDateTime.of(2026, 10, 25, 0, 0, 0, 0, madrid)))
        assertEquals(2 * 3_600_000L, millisUntilNextDay(ZonedDateTime.of(2026, 3, 29, 22, 0, 0, 0, madrid)))
    }

    @Test
    fun storedFormatsRoundTripExactly() {
        assertEquals("2026-02-03", parseDay("2026-02-03 17:05:09").toIso())
        val stamp = "2026-11-26 07:05:09"
        assertEquals(stamp, LocalDateTime.parse(stamp, STORED_DATE_TIME).format(STORED_DATE_TIME))
        assertEquals(true, Regex("[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}:[0-9]{2}").matches(nowString()))
    }

    @Test
    fun mondayWeekStartCrossesMonthAndYear() {
        assertEquals("2026-12-28", weekStart("2027-01-03")) // Sunday
        assertEquals("2026-12-28", weekStart("2026-12-28 09:00:00")) // Monday
        assertEquals("2027-01-03", weekEnd("2026-12-28"))
        assertEquals("2026-03-30", weekStart("2026-04-01"))
        assertEquals(2, leadingBlanks(2026, 7))
    }

    @Test
    fun timeOfDayShowsHourAndMinuteOnlyWhenStored() {
        assertEquals(java.time.LocalTime.of(7, 45), timeOfDay("2026-11-24 07:45:10"))
        assertEquals(java.time.LocalTime.of(13, 5), timeOfDay("2026-11-24 13:05:00"))
        assertNull(timeOfDay("2026-11-24 00:00:00"))
        assertNull(timeOfDay("2026-11-24"))
        assertNull(timeOfDay(null))
    }
}
