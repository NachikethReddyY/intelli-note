package com.intellinote.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PadTest {

    private fun pad(body: String) = Pad(id = 1, body = body, pinned = false, createdAt = 0, updatedAt = 0)

    @Test
    fun customTitleKeepsFirstBodyLineInPreview() {
        assertEquals("Dinner  ·  Tip", pad("Dinner\nTip").copy(name = "Bill").preview)
        assertEquals("Tip", pad("# Bill\nTip").copy(name = "Bill").preview)
    }

    @Test
    fun emptyBodyHasEmptyTitleAndPreview() {
        val p = pad("")
        assertEquals("", p.title)
        assertEquals("", p.preview)
        assertTrue(p.isBlank)
    }

    @Test
    fun whitespaceOnlyBodyIsBlank() {
        val p = pad("  \n\t\n   ")
        assertEquals("", p.title)
        assertEquals("", p.preview)
        assertTrue(p.isBlank)
    }

    @Test
    fun titleSkipsBlankLinesAndStripsMarkers() {
        val p = pad("\n\n   # Groceries  \nmilk\n")
        assertEquals("Groceries", p.title)
        assertEquals("milk", p.preview)
    }

    @Test
    fun titleStripsSlashMarkers() {
        assertEquals("Everyday math", pad("// Everyday math").title)
        assertEquals("Everyday math", pad("  ## Everyday math").title)
    }

    @Test
    fun markerOnlyLinesAreNotContent() {
        val p = pad("#\n//\nReal title\n# \nsecond\nthird")
        assertEquals("Real title", p.title)
        assertEquals("second  ·  third", p.preview)
    }

    @Test
    fun titleIsCappedAt80Chars() {
        val long = "a".repeat(200)
        assertEquals(80, pad(long).title.length)
    }

    @Test
    fun previewTakesAtMostThreeLinesAfterTitle() {
        val p = pad("Title\none\n\ntwo\nthree\nfour\nfive")
        assertEquals("one  ·  two  ·  three", p.preview)
    }

    @Test
    fun previewIsCappedAt160Chars() {
        val body = "T\n" + (1..3).joinToString("\n") { "x".repeat(100) }
        val p = pad(body)
        assertTrue(p.preview.length <= 160)
        assertEquals(160, p.preview.length)
    }

    @Test
    fun singleLineHasNoPreview() {
        val p = pad("Only title")
        assertEquals("Only title", p.title)
        assertEquals("", p.preview)
        assertFalse(p.isBlank)
    }

    @Test
    fun handlesCrLfLineEndings() {
        val p = pad("# Head\r\nbody line\r\n")
        assertEquals("Head", p.title)
        assertEquals("body line", p.preview)
    }

    @Test
    fun entityToPadCopiesFields() {
        val pad = PadEntity(id = 7, body = "hi", pinned = true, createdAt = 1, updatedAt = 2, deletedAt = 3).toPad()
        assertEquals(Pad(7, "hi", true, 1, 2), pad)
    }

    @Test
    fun ftsQueryPrefixesEachTerm() {
        assertEquals("\"hello\"* \"wor\"*", buildFtsQuery("  hello wor "))
    }

    @Test
    fun ftsQueryNullWhenNoTermsSurvive() {
        assertNull(buildFtsQuery("$$$"))
        assertNull(buildFtsQuery("   "))
        assertNull(buildFtsQuery(""))
        assertNull(buildFtsQuery("!!! ??"))
    }

    @Test
    fun ftsQueryKeepsUnicodeLetters() {
        assertEquals("\"café\"*", buildFtsQuery("café"))
    }

    @Test
    fun ftsQueryStripsPunctuationInsideTerms() {
        assertEquals("\"rent\"* \"12\"*", buildFtsQuery("(rent) 12,"))
    }

    @Test
    fun ftsQueryStripsQuotesSoNoInjection() {
        assertEquals("\"foo\"* \"bar\"*", buildFtsQuery("\"foo\" bar*"))
    }
}
