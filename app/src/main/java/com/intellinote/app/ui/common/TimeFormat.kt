package com.intellinote.app.ui.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS

/**
 * Human, short timestamp: "Just now", "5 min ago", "3 h ago", "Yesterday", "Mar 4", "Dec 31, 2025".
 */
fun relativeTime(epochMillis: Long, now: Long = System.currentTimeMillis()): String =
    relativeTime(epochMillis, now, ZoneId.systemDefault(), Locale.getDefault())

internal fun relativeTime(epochMillis: Long, now: Long, zone: ZoneId, locale: Locale): String {
    val elapsed = now - epochMillis
    // Anything under a minute, or stamped in the future (clock skew), reads as "Just now".
    if (elapsed < MINUTE_MS) return "Just now"
    if (elapsed < HOUR_MS) return "${elapsed / MINUTE_MS} min ago"

    val then = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return when (ChronoUnit.DAYS.between(then, today)) {
        0L -> "${elapsed / HOUR_MS} h ago"
        1L -> "Yesterday"
        else -> {
            val sameYear = then.year == today.year
            val pattern = if (sameYear) "MMM d" else "MMM d, yyyy"
            then.format(DateTimeFormatter.ofPattern(pattern, locale))
        }
    }
}
