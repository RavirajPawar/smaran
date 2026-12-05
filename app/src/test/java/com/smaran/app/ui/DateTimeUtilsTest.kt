package com.smaran.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class DateTimeUtilsTest {

    @Test
    fun formatRelativeTime_justNow() {
        val now = System.currentTimeMillis()
        assertEquals("Just now", DateTimeUtils.formatRelativeTime(now - 10_000))
    }

    @Test
    fun formatRelativeTime_minutesAgo() {
        val now = System.currentTimeMillis()
        assertEquals("5 mins ago", DateTimeUtils.formatRelativeTime(now - 5 * 60_000))
    }

    @Test
    fun formatPlannedDateTime_today() {
        val today = LocalDate.now(ZoneId.systemDefault())
        val time = LocalTime.of(18, 0)
        val epochMillis = today.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val formatted = DateTimeUtils.formatPlannedDateTime(epochMillis)
        assertTrue(formatted.startsWith("Today, 6:00"))
    }

    @Test
    fun formatCompletedDate_today() {
        val now = System.currentTimeMillis()
        assertEquals("Done: Today", DateTimeUtils.formatCompletedDate(now))
    }

    @Test
    fun combineDateAndTime_createsValidTimestamp() {
        val today = LocalDate.of(2026, 12, 1)
        val utcMillis = today.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val combined = DateTimeUtils.combineDateAndTime(utcMillis, 14, 30)

        val resultZoned = java.time.Instant.ofEpochMilli(combined).atZone(ZoneId.systemDefault())
        assertEquals(2026, resultZoned.year)
        assertEquals(12, resultZoned.monthValue)
        assertEquals(1, resultZoned.dayOfMonth)
        assertEquals(14, resultZoned.hour)
        assertEquals(30, resultZoned.minute)
    }

    @Test
    fun toUtcDateMillis_and_toLocalHourMinute_roundTrip() {
        val localDateTime = java.time.LocalDateTime.of(2026, 12, 6, 0, 15)
        val epochMillis = localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val utcDateMillis = DateTimeUtils.toUtcDateMillis(epochMillis)
        val (hour, minute) = DateTimeUtils.toLocalHourMinute(epochMillis)
        val roundTripped = DateTimeUtils.combineDateAndTime(utcDateMillis, hour, minute)

        assertEquals(epochMillis, roundTripped)
    }
}
