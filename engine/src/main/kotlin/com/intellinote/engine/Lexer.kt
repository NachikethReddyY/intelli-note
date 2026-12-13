package com.intellinote.engine

internal sealed class Token {
    data class Num(val value: Double, val text: String) : Token()
    data class Word(val text: String) : Token() {
        // Names match regardless of case or underscores: "grand_total", "Grand Total", "GRAND TOTAL".
        val lower: String = text.lowercase().replace('_', ' ')
    }
    data class Sym(val s: String) : Token()
}

/** A token together with the half-open character range `[start, end)` it was read from. */
internal data class SpannedToken(val token: Token, val start: Int, val end: Int)

internal object Lexer {
    private const val CURRENCY_CHARS = "$€£¥₹₩₽₺₪₫₱฿₴₦₵¢"

    private fun isWordStart(c: Char) = c.isLetter() || c == '_' || c == '°' || c == 'µ'
    private fun isWordPart(c: Char) = c.isLetterOrDigit() || c == '_' || c == '²' || c == '³' || c == '°'

    fun tokenize(input: String): List<Token> = tokenizeSpans(input).map { it.token }

    fun tokenizeSpans(input: String): List<SpannedToken> {
        val out = ArrayList<SpannedToken>()
        var i = 0
        val n = input.length
        while (i < n) {
            val c = input[i]
            val start = i
            when {
                c.isWhitespace() -> i++
                c.isDigit() || (c == '.' && i + 1 < n && input[i + 1].isDigit()) -> {
                    val (num, end) = readNumber(input, i)
                    out += SpannedToken(num, start, end)
                    i = end
                }
                CURRENCY_CHARS.indexOf(c) >= 0 -> {
                    i++
                    out += SpannedToken(Token.Word(c.toString()), start, i)
                }
                isWordStart(c) -> {
                    i++
                    while (i < n && isWordPart(input[i])) i++
                    var word = input.substring(start, i)
                    // R$, A$, HK$, NZ$, CN¥ …
                    if (i < n && (input[i] == '$' || input[i] == '¥') && word.length <= 3 && word.all { it.isUpperCase() }) {
                        word += input[i]; i++
                    }
                    out += SpannedToken(Token.Word(word), start, i)
                }
                else -> {
                    val two = if (i + 1 < n) input.substring(i, i + 2) else ""
                    when (two) {
                        "**" -> { i += 2; out += SpannedToken(Token.Sym("^"), start, i) }
                        "<<", ">>" -> { i += 2; out += SpannedToken(Token.Sym(two), start, i) }
                        else -> {
                            val s = when (c) {
                                '×', '·', '∙' -> "*"
                                '÷', '∕' -> "/"
                                '−', '–', '—' -> "-"
                                else -> c.toString()
                            }
                            i++
                            out += SpannedToken(Token.Sym(s), start, i)
                        }
                    }
                }
            }
        }
        return out
    }

    /** Reads a number starting at [start]; returns the token and the index just past it. */
    private fun readNumber(s: String, start: Int): Pair<Token.Num, Int> {
        val n = s.length
        // Radix prefixes
        if (s[start] == '0' && start + 2 <= n - 1) {
            val p = s[start + 1].lowercaseChar()
            val radix = when (p) { 'x' -> 16; 'b' -> 2; 'o' -> 8; else -> 0 }
            if (radix != 0) {
                var j = start + 2
                while (j < n && (Character.digit(s[j], radix) >= 0 || s[j] == '_')) j++
                val digits = s.substring(start + 2, j).replace("_", "")
                if (digits.isNotEmpty() && (j >= n || !s[j].isLetterOrDigit())) {
                    return Token.Num(java.lang.Long.parseUnsignedLong(digits, radix).toDouble(), s.substring(start, j)) to j
                }
            }
        }
        val sb = StringBuilder()
        var i = start
        while (i < n) {
            val c = s[i]
            if (c.isDigit()) { sb.append(c); i++; continue }
            if (c == '_' && i + 1 < n && s[i + 1].isDigit()) { i++; continue }
            // thousands separator: ",ddd" not followed by another digit
            if (c == ',' && i + 3 < n + 0 && i + 3 <= n - 1 + 1 &&
                (1..3).all { k -> i + k < n && s[i + k].isDigit() } &&
                (i + 4 >= n || !s[i + 4].isDigit()) && !sb.contains('.')
            ) { i++; continue }
            break
        }
        if (i < n && s[i] == '.' && i + 1 < n && s[i + 1].isDigit()) {
            sb.append('.'); i++
            while (i < n && (s[i].isDigit() || (s[i] == '_' && i + 1 < n && s[i + 1].isDigit()))) {
                if (s[i] != '_') sb.append(s[i]); i++
            }
        }
        // exponent
        if (i < n && (s[i] == 'e' || s[i] == 'E')) {
            var j = i + 1
            if (j < n && (s[j] == '+' || s[j] == '-')) j++
            if (j < n && s[j].isDigit()) {
                val expStart = j
                while (j < n && s[j].isDigit()) j++
                // don't treat "2em" etc. as exponent: next char must not be a letter
                if (j >= n || !s[j].isLetter()) {
                    sb.append('e').append(s, i + 1, j)
                    i = j
                } else if (expStart == i + 1) {
                    // e.g. "1e3km" – still an exponent
                    sb.append('e').append(s, i + 1, j)
                    i = j
                }
            }
        }
        return Token.Num(sb.toString().toDouble(), s.substring(start, i)) to i
    }
}
