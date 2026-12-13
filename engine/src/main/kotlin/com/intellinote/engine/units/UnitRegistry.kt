package com.intellinote.engine.units

import com.intellinote.engine.currency.CurrencyCatalog

/** Fast lookup of units by name. Immutable; rebuild with new rates via [withRates]. */
class UnitRegistry(val units: List<UnitDef>) {
    private val exact = HashMap<String, UnitDef>()
    private val insensitive = HashMap<String, UnitDef>()
    private val byId = HashMap<String, UnitDef>()
    private val bySymbol = HashMap<String, UnitDef>()

    init {
        for (u in units) {
            byId.putIfAbsent(u.id, u)
            for (n in u.exactNames) exact.putIfAbsent(n, u)
            for (n in u.names) insensitive.putIfAbsent(n.lowercase(), u)
            if (u.symbol !in SYMBOL_BLOCKLIST) bySymbol.putIfAbsent(u.symbol, u)
        }
    }

    /** Longest multi-word unit name is at most this many tokens. */
    val maxWords: Int = units.maxOfOrNull { u -> (u.names + u.exactNames).maxOfOrNull { it.count { c -> c == ' ' } + 1 } ?: 1 } ?: 1

    fun lookup(text: String): UnitDef? {
        if (text.isEmpty()) return null
        exact[text]?.let { return it }
        val normalized = text.lowercase()
        insensitive[normalized]?.let { return it }
        // Display symbols ("cm²", "°C") as a last resort, so results can be typed back in.
        return bySymbol[text]
    }

    fun byId(id: String): UnitDef? = byId[id]

    fun inDimension(dimension: Dimension): List<UnitDef> = units.filter { it.dimension == dimension }

    fun withRates(ratesPerUsd: Map<String, Double>): UnitRegistry =
        UnitRegistry(UnitCatalog.all + CurrencyCatalog.units(ratesPerUsd))

    companion object {
        private val SYMBOL_BLOCKLIST = setOf("in", "M", "k", "e", "x")

        fun default(): UnitRegistry = UnitRegistry(UnitCatalog.all + CurrencyCatalog.units())
    }
}
