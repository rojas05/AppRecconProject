package com.rojasdev.apprecconproject

import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ReminderScheduleTest {

    private fun at(text: String) = Calendar.getInstance().apply {
        time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(text)!!
    }

    private fun next(text: String) =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(nextSaturdayAt8(at(text)))

    @Test
    fun weekdayGoesToThisSaturday() = assertEquals("2026-11-28 08:00", next("2026-11-26 10:15"))

    @Test
    fun saturdayBeforeEightIsToday() = assertEquals("2026-11-28 08:00", next("2026-11-28 07:30"))

    @Test
    fun saturdayAfterEightIsNextWeek() = assertEquals("2026-12-05 08:00", next("2026-11-28 09:00"))

    @Test
    fun sundayGoesToTheComingSaturday() = assertEquals("2026-12-05 08:00", next("2026-11-29 12:00"))
}
