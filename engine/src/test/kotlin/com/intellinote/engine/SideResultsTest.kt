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
