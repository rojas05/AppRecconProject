package com.rojasdev.apprecconproject.notification

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class ReminderScheduleTest {

    private val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    private fun at(text: String, zone: ZoneId = ZoneId.systemDefault()): ZonedDateTime =
        LocalDateTime.parse(text, fmt).atZone(zone)

    private fun next(text: String, zone: ZoneId = ZoneId.systemDefault()) =
        fmt.format(Instant.ofEpochMilli(nextSaturdayAt8(at(text, zone))).atZone(zone))

    @Test
    fun saturdayAcrossTheEuropeDstChangeStaysAtEightLocal() =
        assertEquals("2026-03-28 08:00", next("2026-03-27 10:00", ZoneId.of("Europe/Madrid")))

    @Test
    fun nextSaturdayCrossesYearEnd() = assertEquals("2027-01-02 08:00", next("2026-12-30 10:00"))

    @Test
    fun weekdayGoesToThisSaturday() = assertEquals("2026-11-28 08:00", next("2026-11-26 10:15"))

    @Test
    fun saturdayBeforeEightIsToday() = assertEquals("2026-11-28 08:00", next("2026-11-28 07:30"))

    @Test
    fun saturdayAfterEightIsNextWeek() = assertEquals("2026-12-05 08:00", next("2026-11-28 09:00"))

    @Test
    fun sundayGoesToTheComingSaturday() = assertEquals("2026-12-05 08:00", next("2026-11-29 12:00"))
}
