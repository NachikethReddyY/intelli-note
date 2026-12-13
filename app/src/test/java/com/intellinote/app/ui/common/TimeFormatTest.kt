package com.intellinote.app.ui.common

import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    private val zone = ZoneOffset.UTC
    private val locale = Locale.US
    private val now = Instant.parse("2026-03-10T12:00:00Z").toEpochMilli()

    private fun rel(at: String): String =
        relativeTime(Instant.parse(at).toEpochMilli(), now, zone, locale)

    private fun relMillisAgo(millis: Long): String =
        relativeTime(now - millis, now, zone, locale)

    @Test
    fun underAMinuteIsJustNow() {
        assertEquals("Just now", relMillisAgo(0))
        assertEquals("Just now", relMillisAgo(59_000))
    }

    @Test
    fun futureTimestampsAreJustNow() {
        assertEquals("Just now", relativeTime(now + 3_600_000L, now, zone, locale))
    }

    @Test
    fun minutesAgo() {
        assertEquals("1 min ago", relMillisAgo(60_000))
        assertEquals("5 min ago", relMillisAgo(5 * 60_000))
        assertEquals("59 min ago", relMillisAgo(59 * 60_000 + 59_000))
    }

    @Test
    fun hoursAgoOnSameDay() {
        assertEquals("1 h ago", relMillisAgo(60 * 60_000))
        assertEquals("3 h ago", rel("2026-03-10T09:00:00Z"))
    }

    @Test
    fun yesterday() {
        assertEquals("Yesterday", rel("2026-03-09T23:00:00Z"))
    }

    @Test
    fun olderThisYearShowsMonthAndDay() {
        assertEquals("Mar 4", rel("2026-03-04T10:00:00Z"))
    }

    @Test
    fun previousYearIncludesYear() {
        assertEquals("Dec 31, 2025", rel("2025-12-31T10:00:00Z"))
    }
}
