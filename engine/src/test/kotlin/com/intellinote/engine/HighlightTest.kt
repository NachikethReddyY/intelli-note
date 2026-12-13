package com.intellinote.engine

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HighlightTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-13T10:00:00Z"), ZoneId.of("UTC"))

    /** Each highlighted run as (text, role), in document order. */
    private fun runs(doc: String): List<Pair<String, SyntaxRole>> =
        Engine(clock = clock).highlight(doc).map { doc.substring(it.start, it.end) to it.role }

    @Test fun assignmentAndTotal() {
        assertEquals(
            listOf(
                "Cab" to SyntaxRole.DEFINITION,
                "=" to SyntaxRole.OPERATOR,
                "85" to SyntaxRole.NUMBER,
                "+" to SyntaxRole.OPERATOR,
                "60" to SyntaxRole.NUMBER,
                "+" to SyntaxRole.OPERATOR,
                "249" to SyntaxRole.NUMBER,
            ),
            runs("Cab = 85 + 60 + 249"),
        )
    }

    @Test fun nameOnLineWithTrailingEqualsIsDefinition() {
        // Lines ending in "=" show a ghost answer; the name must still be coloured as a definition.
        val r = runs("Auto = 85 + 60 =\nAuto * 2")
        assertEquals(SyntaxRole.DEFINITION, r.first { it.first == "Auto" }.second)
        assertEquals(SyntaxRole.VARIABLE, r.filter { it.first == "Auto" }[1].second)
    }

    @Test fun totalWordStaysTotalNotDefinition() {
        assertEquals(SyntaxRole.TOTAL, runs("Cab = 5\nTotal = Cab").first { it.first == "Total" }.second)
    }

    @Test fun definedVariableIsColouredOnlyAfterAssignment() {
        val doc = "Cab = 85 + 60\nCab * 2\nCoffee * 2"
        val r = runs(doc)
        // First "Cab" is the definition; the one on line 2 is a use of the variable.
        assertEquals(SyntaxRole.DEFINITION, r.filter { it.first == "Cab" }[0].second)
        assertEquals(SyntaxRole.VARIABLE, r.filter { it.first == "Cab" }[1].second)
        // "Coffee" was never assigned, so it stays plain text.
        assertEquals(null, r.firstOrNull { it.first == "Coffee" })
    }

    @Test fun variableBeforeAssignmentIsNotAVariable() {
        val r = runs("Cab * 2\nCab = 5")
        assertEquals(null, r.firstOrNull { it.first == "Cab" && it.second == SyntaxRole.VARIABLE })
    }

    @Test fun unitsAndConversion() {
        assertEquals(
            listOf("12" to SyntaxRole.NUMBER, "km" to SyntaxRole.UNIT, "in" to SyntaxRole.KEYWORD, "miles" to SyntaxRole.UNIT),
            runs("12 km in miles"),
        )
    }

    @Test fun multiWordUnit() {
        assertEquals(
            listOf("5" to SyntaxRole.NUMBER, "square feet" to SyntaxRole.UNIT),
            runs("5 square feet"),
        )
    }

    @Test fun currencyPrefix() {
        val r = runs("\$40 in EUR")
        assertEquals("40" to SyntaxRole.NUMBER, r[1])
        assertEquals("EUR" to SyntaxRole.UNIT, r.last())
    }

    @Test fun totalFunctionsAndConstants() {
        assertEquals(listOf("sum" to SyntaxRole.TOTAL), runs("sum"))
        assertEquals(
            listOf("sqrt" to SyntaxRole.FUNCTION, "(" to SyntaxRole.OPERATOR, "16" to SyntaxRole.NUMBER, ")" to SyntaxRole.OPERATOR),
            runs("sqrt(16)"),
        )
        assertEquals(listOf("pi" to SyntaxRole.CONSTANT), runs("pi"))
    }

    @Test fun headersCommentsAndLabels() {
        assertEquals(listOf("# Groceries" to SyntaxRole.HEADER), runs("# Groceries"))
        assertEquals(listOf("// note" to SyntaxRole.COMMENT), runs("// note"))
        assertEquals(
            listOf("Rent:" to SyntaxRole.LABEL, "500" to SyntaxRole.NUMBER, "// monthly" to SyntaxRole.COMMENT),
            runs("Rent: 500 // monthly"),
        )
    }

    @Test fun proseLineOnlyColoursNumbers() {
        assertEquals(listOf("4.50" to SyntaxRole.NUMBER), runs("Coffee 4.50"))
    }

    @Test fun spansDoNotOverlapAndStayInBounds() {
        val doc = "a = 1\n\nb = a * 2 // ok\n# h\n12 km in m"
        val spans = Engine(clock = clock).highlight(doc)
        var last = 0
        for (s in spans) {
            assertTrue(s.start >= last && s.end > s.start && s.end <= doc.length, "bad span $s")
            last = s.end
        }
    }
}
