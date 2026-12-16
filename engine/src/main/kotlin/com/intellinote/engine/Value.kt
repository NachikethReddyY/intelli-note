package com.intellinote.engine

import com.intellinote.engine.units.UnitDef
import java.time.ZonedDateTime

/** Output radix / notation requested with `in hex`, `in binary`, … */
enum class NumberFormat { DECIMAL, HEX, BINARY, OCTAL, SCIENTIFIC }

sealed interface Value

/** A number, optionally carrying a unit (incl. currency) or marked as a percentage. */
data class Quantity(
    val amount: Double,
    val unit: UnitDef? = null,
    val percent: Boolean = false,
    val format: NumberFormat = NumberFormat.DECIMAL,
) : Value {
    val isPlain: Boolean get() = unit == null && !percent
}

/** A point in time. [hasTime] is false for whole-day values like `today`. */
data class DateTimeValue(
    val dateTime: ZonedDateTime,
    val hasTime: Boolean,
    /** Set when the user converted to a zone (`time in Tokyo`), so the zone is shown. */
    val showZone: Boolean = false,
) : Value

enum class LineKind { EMPTY, HEADER, COMMENT, TEXT, RESULT, ASSIGNMENT, ERROR }

/** The evaluation of one line of a document. [display] is what the result column shows. */
data class LineResult(
    val kind: LineKind,
    val display: String? = null,
    val value: Value? = null,
    val error: String? = null,
    /** A subtotal line ("Total = sum"): shown, but never added into its section's total again. */
    val isSubtotal: Boolean = false,
) {
    val hasResult: Boolean get() = display != null

    companion object {
        val Empty = LineResult(LineKind.EMPTY)
        val Header = LineResult(LineKind.HEADER)
        val Comment = LineResult(LineKind.COMMENT)
        val Text = LineResult(LineKind.TEXT)
    }
}

class CalcException(message: String) : Exception(message)
