package com.intellinote.engine

import com.intellinote.engine.units.Dimension
import com.intellinote.engine.units.UnitDef
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/** Turns [Value]s into the short strings shown in the result column. */
data class Formatter(
    val decimalPlaces: Int = 4,
    val thousandsSeparator: Boolean = true,
    val locale: Locale = Locale.getDefault(),
) {
    fun format(value: Value): String = when (value) {
        is Quantity -> formatQuantity(value)
        is DateTimeValue -> formatDate(value)
    }

    fun formatQuantity(q: Quantity): String {
        val unit = q.unit
        when (q.format) {
            NumberFormat.HEX -> return radix(q.amount, 16, "0x")
            NumberFormat.BINARY -> return radix(q.amount, 2, "0b")
            NumberFormat.OCTAL -> return radix(q.amount, 8, "0o")
            NumberFormat.SCIENTIFIC -> return scientific(q.amount) + (unit?.let { " " + it.symbol } ?: "")
            NumberFormat.DECIMAL -> Unit
        }
        if (q.percent) return number(q.amount) + "%"
        if (unit == null) return number(q.amount)
        if (unit.dimension == Dimension.CURRENCY) {
            val n = money(abs(q.amount))
            val sign = if (q.amount < 0 && n.any { it in '1'..'9' }) "-" else ""
            return if (unit.symbolBefore) "$sign${unit.symbol}$n" else "$sign$n ${unit.symbol}"
        }
        val n = number(q.amount)
        return if (unit.symbolBefore) "${unit.symbol}$n" else "$n ${unitLabel(unit, q.amount)}"
    }

    private fun unitLabel(unit: UnitDef, amount: Double): String {
        val word = TIME_WORDS[unit.id] ?: return unit.symbol
        return if (abs(amount) == 1.0) word.first else word.second
    }

    fun number(x: Double): String {
        if (x.isNaN()) return "NaN"
        if (x.isInfinite()) return if (x > 0) "∞" else "-∞"
        val ax = abs(x)
        if (ax != 0.0 && (ax >= 1e15 || ax < 0.5 * Math.pow(10.0, -decimalPlaces.toDouble()) && ax < 1e-4)) {
            return scientific(x)
        }
        val bd = BigDecimal(x).setScale(decimalPlaces, RoundingMode.HALF_EVEN).stripTrailingZeros()
        return group(bd.toPlainString().let { if (it == "-0") "0" else it })
    }

    private fun money(x: Double): String {
        val places = if (x != 0.0 && x < 0.01) maxOf(decimalPlaces, 2) else 2
        val bd = BigDecimal(x).setScale(places, RoundingMode.HALF_EVEN)
        var s = bd.toPlainString()
        if (places > 2) s = s.trimEnd('0').let { if (it.substringAfter('.', "").length < 2) bd.setScale(2, RoundingMode.HALF_EVEN).toPlainString() else it }
        return group(s)
    }

    private fun group(plain: String): String {
        if (!thousandsSeparator) return plain
        val neg = plain.startsWith("-")
        val body = if (neg) plain.substring(1) else plain
        val intPart = body.substringBefore('.')
        val frac = body.substringAfter('.', "")
        val sb = StringBuilder()
        for ((i, c) in intPart.withIndex()) {
            if (i > 0 && (intPart.length - i) % 3 == 0) sb.append(',')
            sb.append(c)
        }
        return (if (neg) "-" else "") + sb + (if (frac.isNotEmpty()) ".$frac" else "")
    }

    private fun scientific(x: Double): String {
        if (x == 0.0) return "0"
        val exp = floor(Math.log10(abs(x))).toInt()
        val mant = x / Math.pow(10.0, exp.toDouble())
        val m = BigDecimal(mant).setScale(minOf(decimalPlaces, 6).coerceAtLeast(1), RoundingMode.HALF_EVEN).stripTrailingZeros().toPlainString()
        return "${m}e$exp"
    }

    private fun radix(x: Double, radix: Int, prefix: String): String {
        val l = x.toLong()
        val digits = if (l < 0) "-" + java.lang.Long.toString(-l, radix) else java.lang.Long.toString(l, radix)
        return prefix + digits.uppercase()
    }

    fun formatDate(v: DateTimeValue): String {
        val pattern = when {
            v.showZone -> "HH:mm, EEE d MMM"
            v.hasTime -> "EEE d MMM yyyy, HH:mm"
            else -> "EEE d MMM yyyy"
        }
        val s = v.dateTime.format(DateTimeFormatter.ofPattern(pattern, locale))
        return if (v.showZone) "$s (${v.dateTime.format(DateTimeFormatter.ofPattern("zzz", locale))})" else s
    }

    companion object {
        private val TIME_WORDS = mapOf(
            "second" to ("sec" to "sec"),
            "minute" to ("min" to "min"),
            "hour" to ("hour" to "hours"),
            "day" to ("day" to "days"),
            "week" to ("week" to "weeks"),
            "month" to ("month" to "months"),
            "year" to ("year" to "years"),
            "decade" to ("decade" to "decades"),
            "century" to ("century" to "centuries"),
        )
    }
}
