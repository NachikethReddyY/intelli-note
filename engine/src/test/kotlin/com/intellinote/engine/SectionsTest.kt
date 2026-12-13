package com.intellinote.engine

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class SectionsTest {
    private val engine = Engine(formatter = Formatter(locale = Locale.UK))

    private val payable = """
        ## Transport
        Cab = 85 + 60 + 249

        ## Recreational
        Bowling = 1166.08

        ## Other
        Sweets = 80 + 80

        # Payable
        Grand Total = grand total
    """.trimIndent()

    @Test fun grandTotalSumsClosedSections() {
        val results = engine.evaluate(payable)
        assertEquals("1,720.08", results.last().display)
    }

    @Test fun multiWordVariableCanBeReferenced() {
        val results = engine.evaluate("Grand Total = 5\nGrand Total * 2")
        assertEquals(listOf("5", "10"), results.map { it.display })
    }

    @Test fun suggestsGrandTotalAfterEquals() {
        val doc = "Cab = 5\n\n## X\nSweets = 10\n\n# P\nGrand Total = "
        val s = engine.suggest(doc, doc.length)
        assertEquals("grand total", s.first().text)
        assertEquals("15", s.first().preview)
        assertEquals(doc.length, s.first().replaceStart)
    }

    @Test fun completesPartlyTypedName() {
        val doc = "Coffee = 4\nCof"
        val s = engine.suggest(doc, doc.length)
        assertEquals("Coffee", s.single().text)
        assertEquals(doc.length - 3, s.single().replaceStart)
        assertEquals("4", s.single().preview)
    }
}
