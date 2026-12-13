package com.intellinote.engine.currency

import com.intellinote.engine.units.Dimension
import org.junit.Test
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CurrencyCatalogTest {

    private val forbiddenWords = setOf(
        "in", "to", "as", "of", "on", "off", "k", "m", "b", "t", "x", "e", "and", "at",
        "into", "by", "per", "mod", "c", "f", "g", "l", "s", "h", "d",
    )

    @Test
    fun everyCurrencyHasDefaultRate() {
        for (info in CurrencyCatalog.currencies) {
            assertNotNull(
                CurrencyCatalog.defaultRatesPerUsd[info.code],
                "missing default rate for ${info.code}",
            )
        }
        assertEquals(1.0, CurrencyCatalog.defaultRatesPerUsd["USD"])
    }

    @Test
    fun unitsReturnOneUnitPerCurrencyWithCorrectFactors() {
        val units = CurrencyCatalog.units()
        assertEquals(CurrencyCatalog.currencies.size, units.size)
        assertEquals(CurrencyCatalog.currencies.map { it.code }, units.map { it.id })
        assertTrue(units.all { it.dimension == Dimension.CURRENCY })

        val usd = units.single { it.id == "USD" }
        assertEquals(1.0, usd.factor)

        val eur = units.single { it.id == "EUR" }
        assertEquals(1.0 / CurrencyCatalog.defaultRatesPerUsd.getValue("EUR"), eur.factor, 1e-12)
    }

    @Test
    fun unitsUseProvidedRatesAndFallBackToDefaults() {
        val units = CurrencyCatalog.units(mapOf("EUR" to 0.5))
        assertEquals(2.0, units.single { it.id == "EUR" }.factor, 1e-12)
        val jpy = units.single { it.id == "JPY" }
        assertEquals(1.0 / CurrencyCatalog.defaultRatesPerUsd.getValue("JPY"), jpy.factor, 1e-12)
    }

    @Test
    fun exactNamesAreUniqueAcrossCurrencies() {
        val exacts = CurrencyCatalog.units().flatMap { it.exactNames }
        assertEquals(exacts.size, exacts.toSet().size, "duplicate exact names: $exacts")
    }

    @Test
    fun namesAreUniqueLowercaseAndNotForbidden() {
        val units = CurrencyCatalog.units()
        val names = units.flatMap { it.names }
        assertEquals(names.size, names.toSet().size, "duplicate names")
        assertTrue(names.all { it == it.lowercase() }, "names must be lowercase")
        val tokens = names.flatMap { it.split(' ') }
        assertTrue(tokens.none { it in forbiddenWords }, "forbidden word in names: $names")
        assertFalse("pound" in names)
        assertFalse("pounds" in names)
    }

    @Test
    fun symbolsMapToExpectedCurrencies() {
        val units = CurrencyCatalog.units()
        assertEquals(listOf("USD"), units.filter { "$" in it.exactNames }.map { it.id })
        assertEquals(listOf("JPY"), units.filter { "¥" in it.exactNames }.map { it.id })
        assertEquals(listOf("CNY"), units.filter { "CN¥" in it.exactNames }.map { it.id })
        assertEquals(listOf("SEK"), units.filter { "kr" in it.exactNames }.map { it.id })
        assertEquals(listOf("EUR"), units.filter { "€" in it.exactNames }.map { it.id })
    }

    @Test
    fun parseOpenErApiReadsRatesAndTime() {
        val json = """
            {
              "result": "success",
              "provider": "https://www.exchangerate-api.com",
              "documentation": "https://www.exchangerate-api.com/docs/free",
              "terms_of_use": "https://www.exchangerate-api.com/terms",
              "time_last_update_unix": 1765584151,
              "time_last_update_utc": "Fri, 13 Dec 2025 00:02:31 +0000",
              "time_next_update_unix": 1765670551,
              "time_next_update_utc": "Sat, 14 Dec 2025 00:02:31 +0000",
              "time_eol_unix": 0,
              "base_code": "USD",
              "rates": {"USD":1,"EUR":0.9512,"JPY":152.3,"INR":84.85}
            }
        """.trimIndent()

        val snapshot = CurrencyCatalog.parseOpenErApi(json)
        assertNotNull(snapshot)
        assertEquals(1765584151L, snapshot.updatedAtEpochSeconds)
        assertEquals(
            mapOf("USD" to 1.0, "EUR" to 0.9512, "JPY" to 152.3, "INR" to 84.85),
            snapshot.ratesPerUsd,
        )

        val eur = CurrencyCatalog.units(snapshot.ratesPerUsd).single { it.id == "EUR" }
        assertEquals(1.0 / 0.9512, eur.factor, 1e-12)
    }

    @Test
    fun parseOpenErApiReturnsNullOnError() {
        assertNull(CurrencyCatalog.parseOpenErApi("""{"result":"error","error-type":"unsupported-code"}"""))
    }

    @Test
    fun parseOpenErApiReturnsNullWhenRatesMissing() {
        assertNull(CurrencyCatalog.parseOpenErApi("""{"result":"success","time_last_update_unix":1}"""))
    }

    @Test
    fun zoneFindIsCaseAndWhitespaceInsensitive() {
        assertEquals(ZoneId.of("America/New_York"), ZoneCatalog.find("New  York"))
        assertEquals(ZoneId.of("America/New_York"), ZoneCatalog.find("  new york "))
        assertEquals(ZoneId.of("America/Los_Angeles"), ZoneCatalog.find("pst"))
        assertEquals(ZoneId.of("Asia/Kolkata"), ZoneCatalog.find("IST"))
        assertEquals(ZoneId.of("Asia/Tokyo"), ZoneCatalog.find("Tokyo"))
        assertNull(ZoneCatalog.find("nowhere"))
    }

    @Test
    fun everyZoneIsValid() {
        for ((key, zone) in ZoneCatalog.zones) {
            assertNotNull(zone.rules, "zone for '$key' has no rules")
            assertEquals(zone, ZoneId.of(zone.id), "zone for '$key' does not round-trip")
        }
    }
}
