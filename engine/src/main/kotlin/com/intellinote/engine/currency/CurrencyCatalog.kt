package com.intellinote.engine.currency

import com.intellinote.engine.units.Dimension
import com.intellinote.engine.units.UnitDef

/**
 * Static description of a currency.
 *
 * [names] are lowercase words (the lowercase ISO code is added automatically by [CurrencyCatalog.units]).
 * [extraExactNames] are additional case-sensitive symbols (e.g. "元" for CNY).
 */
data class CurrencyInfo(
    val code: String,
    val symbol: String,
    val symbolBefore: Boolean,
    val names: List<String>,
    val extraExactNames: List<String> = emptyList(),
)

/** Exchange rates fetched from a remote source, plus the time they were last updated (unix seconds). */
data class RatesSnapshot(val ratesPerUsd: Map<String, Double>, val updatedAtEpochSeconds: Long)

object CurrencyCatalog {

    /** ~45 major currencies. */
    val currencies: List<CurrencyInfo> = listOf(
        CurrencyInfo("USD", "$", true, listOf("dollar", "dollars", "us dollar", "us dollars", "bucks")),
        CurrencyInfo("EUR", "€", true, listOf("euro", "euros")),
        CurrencyInfo("GBP", "£", true, listOf("pound sterling", "pounds sterling", "quid", "sterling")),
        CurrencyInfo("JPY", "¥", true, listOf("yen")),
        CurrencyInfo("CNY", "CN¥", true, listOf("yuan", "renminbi", "rmb"), listOf("元")),
        CurrencyInfo("INR", "₹", true, listOf("rupee", "rupees", "indian rupee", "indian rupees")),
        CurrencyInfo("AUD", "A$", true, listOf("australian dollar", "australian dollars")),
        CurrencyInfo("CAD", "C$", true, listOf("canadian dollar", "canadian dollars")),
        CurrencyInfo("CHF", "CHF", false, listOf("swiss franc", "swiss francs", "franc", "francs")),
        CurrencyInfo("HKD", "HK$", true, listOf("hong kong dollar", "hong kong dollars")),
        CurrencyInfo("SGD", "S$", true, listOf("singapore dollar", "singapore dollars")),
        CurrencyInfo("NZD", "NZ$", true, listOf("new zealand dollar", "new zealand dollars")),
        CurrencyInfo("SEK", "kr", false, listOf("swedish krona", "swedish kronor", "krona", "kronor")),
        CurrencyInfo("NOK", "NOK", false, listOf("norwegian krone", "norwegian kroner", "krone", "kroner")),
        CurrencyInfo("DKK", "DKK", false, listOf("danish krone", "danish kroner")),
        CurrencyInfo("PLN", "PLN", false, listOf("zloty", "zlotys", "polish zloty"), listOf("zł")),
        CurrencyInfo("CZK", "Kč", false, listOf("koruna", "korun", "czech koruna")),
        CurrencyInfo("HUF", "Ft", false, listOf("forint", "forints")),
        CurrencyInfo("RUB", "₽", true, listOf("ruble", "rubles", "rouble", "roubles", "russian ruble", "russian rubles")),
        CurrencyInfo("TRY", "₺", true, listOf("lira", "turkish lira")),
        CurrencyInfo("BRL", "R$", true, listOf("real", "reais", "brazilian real", "brazilian reais")),
        CurrencyInfo("MXN", "MXN", false, listOf("mexican peso", "mexican pesos", "peso", "pesos")),
        CurrencyInfo("ARS", "ARS", false, listOf("argentine peso", "argentine pesos")),
        CurrencyInfo("CLP", "CLP", false, listOf("chilean peso", "chilean pesos")),
        CurrencyInfo("COP", "COP", false, listOf("colombian peso", "colombian pesos")),
        CurrencyInfo("ZAR", "ZAR", false, listOf("rand", "south african rand")),
        CurrencyInfo("NGN", "₦", true, listOf("naira", "nigerian naira")),
        CurrencyInfo("EGP", "EGP", false, listOf("egyptian pound", "egyptian pounds")),
        CurrencyInfo("KES", "KES", false, listOf("kenyan shilling", "kenyan shillings")),
        CurrencyInfo("AED", "AED", false, listOf("dirham", "dirhams", "uae dirham", "uae dirhams", "emirati dirham")),
        CurrencyInfo("SAR", "SAR", false, listOf("riyal", "riyals", "saudi riyal", "saudi riyals")),
        CurrencyInfo("QAR", "QAR", false, listOf("qatari riyal", "qatari riyals")),
        CurrencyInfo("ILS", "₪", true, listOf("shekel", "shekels", "israeli shekel", "israeli shekels", "new shekel")),
        CurrencyInfo("KRW", "₩", true, listOf("won", "south korean won")),
        CurrencyInfo("TWD", "NT$", true, listOf("new taiwan dollar", "new taiwan dollars", "taiwan dollar", "taiwan dollars")),
        CurrencyInfo("THB", "฿", true, listOf("baht", "thai baht")),
        CurrencyInfo("VND", "₫", true, listOf("dong", "vietnamese dong")),
        CurrencyInfo("IDR", "Rp", true, listOf("rupiah", "indonesian rupiah")),
        CurrencyInfo("MYR", "RM", true, listOf("ringgit", "malaysian ringgit")),
        CurrencyInfo("PHP", "₱", true, listOf("philippine peso", "philippine pesos")),
        CurrencyInfo("PKR", "PKR", false, listOf("pakistani rupee", "pakistani rupees")),
        CurrencyInfo("BDT", "BDT", false, listOf("taka", "bangladeshi taka")),
        CurrencyInfo("LKR", "LKR", false, listOf("sri lankan rupee", "sri lankan rupees")),
        CurrencyInfo("UAH", "₴", true, listOf("hryvnia", "hryvnias", "ukrainian hryvnia")),
        CurrencyInfo("RON", "RON", false, listOf("leu", "lei", "romanian leu", "romanian lei")),
        CurrencyInfo("ISK", "ISK", false, listOf("icelandic krona", "icelandic kronur")),
    )

    /**
     * Offline snapshot: units of currency per 1 USD, late-2025 approximate values.
     * Contains every code in [currencies] plus USD.
     */
    val defaultRatesPerUsd: Map<String, Double> = mapOf(
        "USD" to 1.0,
        "EUR" to 0.85,
        "GBP" to 0.75,
        "JPY" to 155.0,
        "CNY" to 7.10,
        "INR" to 89.5,
        "AUD" to 1.51,
        "CAD" to 1.40,
        "CHF" to 0.80,
        "HKD" to 7.78,
        "SGD" to 1.29,
        "NZD" to 1.72,
        "SEK" to 9.40,
        "NOK" to 10.0,
        "DKK" to 6.43,
        "PLN" to 3.63,
        "CZK" to 21.0,
        "HUF" to 330.0,
        "RUB" to 80.0,
        "TRY" to 42.5,
        "BRL" to 5.40,
        "MXN" to 18.4,
        "ARS" to 1450.0,
        "CLP" to 950.0,
        "COP" to 3900.0,
        "ZAR" to 17.2,
        "NGN" to 1480.0,
        "EGP" to 47.5,
        "KES" to 129.0,
        "AED" to 3.6725,
        "SAR" to 3.75,
        "QAR" to 3.64,
        "ILS" to 3.20,
        "KRW" to 1450.0,
        "TWD" to 31.5,
        "THB" to 32.5,
        "VND" to 26300.0,
        "IDR" to 16800.0,
        "MYR" to 4.12,
        "PHP" to 58.5,
        "PKR" to 280.0,
        "BDT" to 122.0,
        "LKR" to 310.0,
        "UAH" to 42.0,
        "RON" to 4.35,
        "ISK" to 125.0,
    )

    /**
     * Builds one [UnitDef] per currency (dimension CURRENCY, base USD). A unit value `v` in currency
     * equals `v / rate` USD, so `factor = 1 / ratePerUsd`. Currencies missing from [ratesPerUsd]
     * fall back to [defaultRatesPerUsd].
     */
    fun units(ratesPerUsd: Map<String, Double> = defaultRatesPerUsd): List<UnitDef> =
        currencies.map { info ->
            val factor = if (info.code == "USD") {
                1.0
            } else {
                val rate = ratesPerUsd[info.code]?.takeIf { it > 0.0 }
                    ?: defaultRatesPerUsd.getValue(info.code)
                1.0 / rate
            }
            UnitDef(
                id = info.code,
                dimension = Dimension.CURRENCY,
                symbol = info.symbol,
                factor = factor,
                names = (listOf(info.code.lowercase()) + info.names).distinct(),
                exactNames = (listOf(info.code, info.symbol) + info.extraExactNames).distinct(),
                symbolBefore = info.symbolBefore,
            )
        }

    private val resultRegex = Regex("\"result\"\\s*:\\s*\"([^\"]*)\"")
    private val ratesBlockRegex = Regex("\"rates\"\\s*:\\s*\\{([^}]*)\\}")
    private val rateEntryRegex = Regex("\"([A-Za-z]{3})\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?)")
    private val unixTimeRegex = Regex("\"time_last_update_unix\"\\s*:\\s*(\\d+)")

    /**
     * Parses a response from https://open.er-api.com/v6/latest/USD.
     * Returns null if `result` is not "success" or the `rates` object is missing.
     */
    fun parseOpenErApi(json: String): RatesSnapshot? {
        val result = resultRegex.find(json)?.groupValues?.get(1) ?: return null
        if (result != "success") return null
        val block = ratesBlockRegex.find(json)?.groupValues?.get(1) ?: return null

        val rates = LinkedHashMap<String, Double>()
        for (match in rateEntryRegex.findAll(block)) {
            val value = match.groupValues[2].toDoubleOrNull() ?: continue
            if (value > 0.0) rates[match.groupValues[1].uppercase()] = value
        }
        if (rates.isEmpty()) return null
        rates.putIfAbsent("USD", 1.0)

        val updatedAt = unixTimeRegex.find(json)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        return RatesSnapshot(rates, updatedAt)
    }
}
