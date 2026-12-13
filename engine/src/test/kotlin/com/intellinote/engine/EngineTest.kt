package com.intellinote.engine

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EngineTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-13T10:00:00Z"), ZoneId.of("UTC"))
    private val engine = Engine(formatter = Formatter(locale = Locale.UK), clock = clock)

    private fun calc(expr: String): String? = engine.evaluateExpression(expr).display
    private fun doc(text: String): List<String?> = engine.evaluate(text.trimIndent()).map { it.display }

    @Test fun arithmetic() {
        assertEquals("7", calc("1 + 2 * 3"))
        assertEquals("9", calc("(1 + 2) * 3"))
        assertEquals("-4", calc("-2^2"))
        assertEquals("0.3", calc("0.1 + 0.2"))
        assertEquals("1,234,567", calc("1234567"))
        assertEquals("2,469.5", calc("1,234.75 * 2"))
        assertEquals("0.3333", calc("1/3"))
        assertEquals("14", calc("2(3 + 4)"))
        assertEquals("15", calc("5 times 3"))
        assertEquals("15", calc("5 x 3"))
        assertEquals("2", calc("10 divided by 5"))
        assertEquals("1", calc("10 mod 3"))
        assertEquals("1,000", calc("1e3"))
        assertEquals("5,000", calc("5k"))
        assertEquals("2,500,000", calc("2.5 million"))
        assertEquals("120", calc("5!"))
        assertEquals("4", calc("sqrt 16"))
        assertEquals("4", calc("sqrt(16)"))
        assertEquals("3.1416", calc("pi"))
        assertEquals("0.5", calc("sin(30°)"))
    }

    @Test fun percentages() {
        assertEquals("10", calc("20% of 50"))
        assertEquals("105", calc("5% on 100"))
        assertEquals("95", calc("5% off 100"))
        assertEquals("110", calc("100 + 10%"))
        assertEquals("90", calc("100 - 10%"))
        assertEquals("25%", calc("50 as a % of 200"))
        assertEquals("15%", calc("10% + 5%"))
    }

    @Test fun units() {
        assertEquals("3.1069 mi", calc("5 km in miles"))
        assertEquals("22.2222 °C", calc("72 °F to °C"))
        assertEquals("100 °C", calc("212 F in C"))
        assertEquals("3,000 MB", calc("3 GB in MB"))
        assertEquals("1.2 m", calc("1 m + 20 cm"))
        assertEquals("15 m²", calc("5 m * 3 m"))
        assertEquals("5 km/h", calc("10 km / 2 h"))
        assertEquals("16 px", calc("1 em in px"))
        assertEquals("2 hours", calc("120 min in hours"))
        assertEquals("8 km", calc("5 + 3 km"))
        assertEquals("50", calc("1 m / 2 cm"))
        assertEquals("2 m²", calc("20000 cm² in m²"))
        assertEquals("10.7639 ft²", calc("1 m^2 in sq ft"))
    }

    @Test fun formats() {
        assertEquals("0xFF", calc("255 in hex"))
        assertEquals("0b1010", calc("10 in binary"))
        assertEquals("0o17", calc("15 in octal"))
        assertEquals("255", calc("0xFF"))
        assertEquals("1.5e3", calc("1500 in sci"))
        assertEquals("12", calc("0b1100"))
        assertEquals("8", calc("1 << 3"))
    }

    @Test fun currency() {
        assertEquals("$20.00", calc("$20"))
        assertEquals("$5,000.00", calc("$5k"))
        val eur = calc("$100 in EUR")!!
        assert(eur.startsWith("€")) { eur }
        assertEquals("$30.00", calc("$10 * 3"))
        assertEquals("-$5.00", calc("-$5"))
        val mixed = calc("20 usd + 10 usd")
        assertEquals("$30.00", mixed)
    }

    @Test fun dates() {
        assertEquals("Sun 13 Dec 2026", calc("today"))
        assertEquals("Sun 3 Jan 2027", calc("today + 3 weeks"))
        assertEquals("Mon 14 Dec 2026", calc("tomorrow"))
        assertEquals("1 day", calc("tomorrow - today"))
        assertEquals("Wed 13 Jan 2027", calc("today + 1 month"))
        assertEquals("19:00, Sun 13 Dec (JST)", calc("now in Tokyo"))
        assertEquals("19:00, Sun 13 Dec (JST)", calc("time in Tokyo"))
    }

    @Test fun documentFeatures() {
        val r = doc(
            """
            # Budget
            Coffee: 4.50 × 2
            Lunch: $12.80
            Tip: 18% of prev
            Total: sum

            rent = 1450
            rent × 12
            avg
            Some prose here
            Buy 3 apples
            Groceries 45
            // a comment
            10 + 5 // inline comment
            """
        )
        assertEquals(listOf(null, "9", "$12.80", "$2.30", "$24.10", null, "1,450", "17,400", "9,425", null, null, "45", null, "15"), r)
    }

    @Test fun textLinesHaveNoResult() {
        assertNull(calc("Hello world"))
        assertNull(calc("Meeting with Sam on Friday"))
        assertNull(calc("in"))
    }

    @Test fun settingsAffectFormatting() {
        val e = Engine(formatter = Formatter(decimalPlaces = 2, thousandsSeparator = false, locale = Locale.UK), clock = clock)
        assertEquals("0.33", e.evaluateExpression("1/3").display)
        assertEquals("1234567", e.evaluateExpression("1234567").display)
    }
}
