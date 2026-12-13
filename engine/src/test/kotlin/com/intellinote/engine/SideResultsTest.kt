package com.intellinote.engine

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class SideResultsTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-13T10:00:00Z"), ZoneId.of("UTC"))

    private fun side(doc: String): Map<Int, String> = Engine(clock = clock).sideResults(doc)

    @Test fun calculationGetsAResult() {
        assertEquals(mapOf(0 to "9"), side("Coffee: 4.50 × 2"))
    }

    @Test fun bareValueDoesNotRepeatItself() {
        assertEquals(emptyMap(), side("Lunch: $12.80"))
    }

    @Test fun plainAssignmentDoesNotRepeatItself() {
        assertEquals(emptyMap(), side("rent = 1450"))
    }

    @Test fun trailingEqualsAssignmentShowsTheSum() {
        assertEquals(mapOf(0 to "145"), side("Auto = 85 + 60 ="))
    }

    @Test fun resultsAreKeyedByLine() {
        assertEquals(mapOf(1 to "16"), side("Lunch: $12.80\nBreakfast: 32/2"))
    }
}

class WelcomeSideResultsTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-13T10:00:00Z"), ZoneId.of("UTC"))

    /** The welcome note: its calculations get results, its bare values and plain definitions do not. */
    @Test fun welcomeNoteShowsItsCalculations() {
        val doc = "# Welcome to Intelli Note\nNotes that can do math. Type on any line —\nanswers appear on the right.\n\n// Everyday math\nCoffee: 4.50 × 2\nLunch: \$12.80\nTip: 18% of prev\nTotal: sum\n\n// Conversions\n5 km in miles\n72 °F to °C\n3 GB in MB\n\$120 in EUR\n\n// Variables\nrent = 1450\nrent × 12\n\n// Dates & time\ntoday + 3 weeks\ntime in Tokyo"
        val got = Engine(clock = clock).sideResults(doc)
        assertEquals("9", got[5])
        assertEquals("\$2.30", got[7])
        assertEquals(null, got[6]) // "Lunch: $12.80" is a bare value
        assertEquals(null, got[16]) // "rent = 1450" is a plain definition
    }
}
