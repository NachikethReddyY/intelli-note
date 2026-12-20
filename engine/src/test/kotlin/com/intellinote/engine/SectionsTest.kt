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

    @Test fun grandTotalIncludesTheCurrentSectionWithoutAnExtraHeading() {
        val note = "# Lunch\nNoodles: 24\nTea: 6\ngrand total\n# Dinner\nRice: 18\ntotal\nGrand Total ="
        assertEquals(mapOf(3 to "30", 6 to "18", 7 to "48"), engine.sideResults(note))
        assertEquals("48", engine.evaluate(note).last().display)
        assertEquals("48", engine.answers(note)[7])
        assertEquals("48", engine.suggest(note, note.length).single().text)
        assertEquals("49", engine.sideResults(note.replace("24", "25"))[7])
    }

    @Test fun completionAndUnderscoreSpellingUseTheSameLiveTotal() {
        val prefix = "Lunch = 12 + 18 =\n\nTea: 6\n"
        val typing = prefix + "grand t"
        assertEquals("36", engine.suggest(typing, typing.length).first { it.text == "grand total" }.preview)
        assertEquals("36", engine.sideResults(prefix + "Grand_Total")[3])
        assertEquals("36", engine.answers(prefix + "Grand Total = // trip")[3])
    }

    @Test fun repeatedSummaryLabelsStayLiveWithoutBecomingExpenses() {
        val note = "12\nTotal = sum\nGrand Total = grand total\n# Next day\n18\nGrand Total = grand total\ngrand total / 3\ngrand total"
        assertEquals(listOf("12", "12", "12", null, "18", "30", "10", "30"),
            engine.evaluate(note).map { it.display })
    }

    @Test fun aDateInTheTripNoteIsNotAPurchase() {
        val note = "20 December\nLunch: 30 CNY\n\n21 December\nTea: 6 CNY\n\ngrand total"
        assertEquals("CN¥36.00", engine.sideResults(note)[6])
    }

    @Test fun aTipAddsToTheBillButAShareOfTheTotalDoesNot() {
        val note = "Lunch: 30\nTip: 10% of total\nEach = (grand total) / 3\ngrand total"
        assertEquals(listOf("30", "3", "11", "33"), engine.evaluate(note).map { it.display })
    }

    @Test fun subtotalLinesAreNotCountedTwice() {
        val doc = """
            ## Transport
            Auto: 85 + 60
            Total = sum

            ## Other
            Sweets = 80
            Total: sum

            # Payable
            Grand Total = grand total
        """.trimIndent()
        assertEquals("225", engine.evaluate(doc).last().display)
    }

    @Test fun multiWordVariableCanBeReferenced() {
        val results = engine.evaluate("Grand Total = 5\nGrand Total * 2")
        assertEquals(listOf("5", "10"), results.map { it.display })
    }

    @Test fun answerAfterTrailingEquals() {
        assertEquals("4", engine.answers("2+2=")[0])
        assertEquals("394", engine.answers("Cab = 85 + 60 + 249 =")[0])
        assertEquals(null, engine.answers("2+2=4")[0])
    }

    @Test fun grandTotalAnswerAfterEquals() {
        val doc = "Cab = 5\n\n## X\nSweets = 10\n\n# P\nGrand Total = "
        assertEquals("15", engine.answers(doc)[6])
        val s = engine.suggest(doc, doc.length)
        assertEquals("15", s.single().text)
        assertEquals(doc.length, s.single().replaceStart)
    }

    @Test fun typoStillFindsTotal() {
        val doc = "Coffee = 4\ntotl"
        assertEquals("total", engine.suggest(doc, doc.length).first().text)
    }

    @Test fun completesPartlyTypedName() {
        val doc = "Coffee = 4\nCof"
        val s = engine.suggest(doc, doc.length)
        assertEquals("Coffee", s.single().text)
        assertEquals(doc.length - 3, s.single().replaceStart)
        assertEquals("4", s.single().preview)
    }

    @Test fun bareTotalAfterEqualsShowsValueNotName() {
        val answers = engine.answers("Sweets = 80 + 80\ntotal =")
        assertEquals("160", answers[1])
    }

    @Test fun bareGrandTotalAfterEqualsShowsValue() {
        val doc = "## A\nCab = 1\n\n## B\nSweets = 2\n\nGrand total ="
        assertEquals("3", engine.answers(doc)[6])
    }

    @Test fun grandTotalIgnoresCaseAndUnderscores() {
        val doc = "## A\nCab = 1\n\n## B\nSweets = 2\n\ngrand_total ="
        assertEquals("3", engine.answers(doc)[6])
        assertEquals("3", engine.answers(doc.replace("grand_total =", "GRAND TOTAL ="))[6])
        assertEquals("3", engine.answers(doc.replace("grand_total =", "Grand_Total ="))[6])
    }

    @Test fun variableNamesIgnoreCaseAndUnderscores() {
        val results = engine.evaluate("Sweets = 80 + 80\nr_total = total\nR Total * 2")
        assertEquals("320", results.last().display)
    }

    @Test fun assignedTotalStoresValue() {
        val results = engine.evaluate("Sweets = 80 + 80\nr_total = total")
        assertEquals("160", results.last().display)
    }
}
