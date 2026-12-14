package com.intellinote.engine.expenses

import com.intellinote.engine.Engine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExpenseBookTest {
    @Test fun tripWithGuests() {
        val note = """
            # China trip expenses
            17 december
            William + $20/6
            -taxi ride
            Shaun + $170 / 6
            -lunch
            18 december
            19 december
        """.trimIndent()
        val book = ExpenseParser.parse(note)
        assertTrue(book.issues.isEmpty())
        assertTrue(book.hasGuests)
        val ledger = book.ledgers.single()
        assertEquals("190.00", ledger.total.toPlainString())
        assertEquals(6, ledger.people.size)
        assertEquals("taxi ride", ledger.payments.first().description)
        assertEquals("17 december", ledger.payments.last().day)
        assertEquals(listOf("-11.67", "138.33", "-31.67", "-31.67", "-31.66", "-31.66"),
            ledger.people.map { it.balance.toPlainString() })
        assertEquals(listOf("$3.33", "$28.33"), Engine().sideResults(note).toSortedMap().values.toList())
    }

    @Test fun namedGroupTracksChangingParticipantsAcrossDays() {
        val book = ExpenseParser.parse("""
            People: William, Shaun, 李
            # 17 December
            William + $20 / 3
            Shaun + $1/3 = // Tea
            People: Shaun, 李
            # 18 December
            shaun + $4 / 2
        """.trimIndent())
        val ledger = book.ledgers.single()
        assertFalse(book.hasGuests)
        assertEquals(listOf("William", "Shaun", "李"), ledger.people.map { it.name })
        assertEquals(listOf("13.00", "-4.00", "-9.00"), ledger.people.map { it.balance.toPlainString() })
        assertEquals("Tea", ledger.payments[1].description)
        assertEquals("18 December", ledger.payments.last().day)
    }

    @Test fun currenciesDoNotMixOrInventFractionalYen() {
        val book = ExpenseParser.parse("Ana + ¥101/2\nSam + 10.50 USD/2\nANA + $1,000.00 / 2")
        assertEquals(listOf("JPY", "USD"), book.ledgers.map { it.currency.code })
        assertEquals("101", book.ledgers.first().total.toPlainString())
        assertEquals("51", book.ledgers.first().people.first().share.toPlainString())
        assertEquals("1010.50", book.ledgers.last().total.toPlainString())
    }

    @Test fun invalidOrAmbiguousEntriesWarnInsteadOfGuessing() {
        listOf("Ana + $5/0", "Ana + €1.001/2", "Ana + $5/999999999",
            "People: Ana, ana\nAna + $5/2", "People: Ana, Ben\nWilliam + $5/2",
            "Ben + $3/1\nAna + $5/2").forEach {
            assertTrue(ExpenseParser.parse(it).issues.isNotEmpty(), it)
        }
    }

    @Test fun unrelatedArithmeticDoesNotOpenAnExpenseSheet() {
        val note = "12 + $2 / 6\nrent = $700\nx + 2/3\nDinner: $60 / 4\n// Ana + $12/3"
        assertTrue(ExpenseParser.parse(note).ledgers.isEmpty())
    }

    @Test fun largeLedgerConservesEveryCent() {
        val note = List(5000) { "Payer${it % 77} + ₹0.01/100" }.joinToString("\n")
        val ledger = ExpenseParser.parse(note).ledgers.single()
        assertEquals("50.00", ledger.total.toPlainString())
        assertEquals(ledger.total, ledger.people.sumOf { it.share })
        assertEquals(0, ledger.people.sumOf { it.balance }.signum())
    }
}
