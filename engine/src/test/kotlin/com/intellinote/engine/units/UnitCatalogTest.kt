package com.intellinote.engine.units

import kotlin.test.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs

class UnitCatalogTest {

    private val forbidden = setOf(
        "in", "to", "as", "of", "on", "off", "k", "M", "x", "e", "and", "at", "into", "by", "per", "mod",
    )

    private fun unit(id: String): UnitDef = UnitCatalog.all.single { it.id == id }

    private fun assertClose(expected: Double, actual: Double) {
        val tol = 1e-9 * maxOf(1.0, abs(expected))
        assertTrue(abs(expected - actual) <= tol, "expected $expected but was $actual")
    }

    private fun duplicates(values: List<String>): Set<String> =
        values.groupingBy { it }.eachCount().filter { it.value > 1 }.keys

    @Test
    fun idsAreUnique() {
        val dups = duplicates(UnitCatalog.all.map { it.id })
        assertTrue(dups.isEmpty(), "duplicate ids: $dups")
    }

    @Test
    fun namesAreUnique() {
        val dups = duplicates(UnitCatalog.all.flatMap { it.names })
        assertTrue(dups.isEmpty(), "duplicate names: $dups")
    }

    @Test
    fun exactNamesAreUnique() {
        val dups = duplicates(UnitCatalog.all.flatMap { it.exactNames })
        assertTrue(dups.isEmpty(), "duplicate exact names: $dups")
    }

    @Test
    fun allNamesAreLowercase() {
        val bad = UnitCatalog.all.flatMap { it.names }.filter { it != it.lowercase() }
        assertTrue(bad.isEmpty(), "non-lowercase names: $bad")
    }

    @Test
    fun forbiddenWordsAreNeverNames() {
        val used = UnitCatalog.all.flatMap { it.names + it.exactNames }.filter { it in forbidden }
        assertTrue(used.isEmpty(), "forbidden names used: $used")
    }

    @Test
    fun uppercaseMIsNotAUnit() {
        assertTrue(UnitCatalog.all.none { "M" in it.exactNames || "M" in it.names })
    }

    @Test
    fun lowercaseGbResolvesToGigabyte() {
        assertEquals("gigabyte", UnitCatalog.all.single { "gb" in it.names }.id)
    }

    @Test
    fun mileIs1609_344Meters() {
        assertClose(1609.344, unit("mile").toBase(1.0))
    }

    @Test
    fun inchIs0_0254Meters() {
        assertClose(0.0254, unit("inch").toBase(1.0))
    }

    @Test
    fun hundredCelsiusIs212Fahrenheit() {
        val kelvin = unit("celsius").toBase(100.0)
        assertClose(212.0, unit("fahrenheit").fromBase(kelvin))
    }

    @Test
    fun thirtyTwoFahrenheitIsZeroCelsius() {
        val kelvin = unit("fahrenheit").toBase(32.0)
        assertClose(0.0, unit("celsius").fromBase(kelvin))
    }

    @Test
    fun zeroCelsiusIs273_15Kelvin() {
        assertClose(273.15, unit("celsius").toBase(0.0))
    }

    @Test
    fun oneGigabyteIs1000Megabytes() {
        assertClose(1000.0, unit("gigabyte").toBase(1.0) / unit("megabyte").toBase(1.0))
    }

    @Test
    fun oneGibibyteIs1024Mebibytes() {
        assertClose(1024.0, unit("gibibyte").toBase(1.0) / unit("mebibyte").toBase(1.0))
    }

    @Test
    fun gallonIs3_785411784Liters() {
        assertClose(3.785411784, unit("us_gallon").toBase(1.0))
    }

    @Test
    fun kilometerPerHourIsOneOverThreePointSixMetersPerSecond() {
        assertClose(1.0 / 3.6, unit("kilometer_per_hour").toBase(1.0))
    }

    @Test
    fun hourIs3600Seconds() {
        assertClose(3600.0, unit("hour").toBase(1.0))
    }

    @Test
    fun acreIs4046_8564224SquareMeters() {
        assertClose(4046.8564224, unit("acre").toBase(1.0))
    }

    @Test
    fun oneHundredEightyDegreesIsPiRadians() {
        assertClose(PI, unit("degree").toBase(180.0))
    }
}
