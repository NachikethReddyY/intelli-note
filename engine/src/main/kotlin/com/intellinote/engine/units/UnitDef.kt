package com.intellinote.engine.units

/**
 * Physical (or monetary) dimension of a unit. Two quantities can only be added,
 * subtracted or converted when they share a dimension.
 */
enum class Dimension {
    LENGTH, MASS, TIME, TEMPERATURE, AREA, VOLUME, DATA, SPEED, ANGLE,
    ENERGY, POWER, PRESSURE, FREQUENCY, CSS, CURRENCY,
}

/**
 * A single unit.
 *
 * A value `v` expressed in this unit equals `v * factor + offset` in the dimension's base unit.
 * Offsets are only used for temperature (base unit: kelvin).
 *
 * Name matching:
 *  - [exactNames] are matched case-sensitively (e.g. "MB" vs "Mb", "K" for kelvin).
 *  - [names] are matched case-insensitively and must already be lowercase. Include singular,
 *    plural and common spellings (e.g. "meter", "meters", "metre", "metres", "m" would be exact).
 *  - Multi-word names use a single space ("square meter", "light year"); names with a slash
 *    have no spaces ("km/h").
 */
data class UnitDef(
    val id: String,
    val dimension: Dimension,
    /** How results are displayed, e.g. "cm", "kg", "°C", "$". */
    val symbol: String,
    val factor: Double,
    val names: List<String> = emptyList(),
    val exactNames: List<String> = emptyList(),
    val offset: Double = 0.0,
    /** True for prefix symbols such as "$" or "€". */
    val symbolBefore: Boolean = false,
) {
    fun toBase(value: Double): Double = value * factor + offset
    fun fromBase(base: Double): Double = (base - offset) / factor
}
