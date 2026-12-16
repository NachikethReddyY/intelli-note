package com.intellinote.engine

import com.intellinote.engine.currency.ZoneCatalog
import com.intellinote.engine.units.Dimension
import com.intellinote.engine.units.UnitDef
import com.intellinote.engine.units.UnitRegistry
import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * Numi-style natural language calculator.
 *
 * Evaluates a whole document line by line; variables, `prev`, `sum` and `avg`
 * depend on earlier lines. Instances are cheap and not thread-safe.
 */
class Engine(
    var registry: UnitRegistry = UnitRegistry.default(),
    var formatter: Formatter = Formatter(),
    var clock: Clock = Clock.systemDefaultZone(),
) {

    fun evaluate(document: String): List<LineResult> = evaluateLines(document.split('\n'))

    fun evaluateLines(lines: List<String>): List<LineResult> {
        val ctx = DocContext()
        return lines.map { raw -> evaluateLine(raw, ctx).also { applyToContext(it, ctx) } }
    }

    /** Folds one evaluated line into the document state that later lines can see. */
    private fun applyToContext(r: LineResult, ctx: DocContext) {
        when (r.kind) {
            LineKind.EMPTY, LineKind.HEADER -> {
                // A blank line or heading closes the current section and keeps its total.
                if (ctx.block.isNotEmpty()) ctx.sections += sum(ctx.block)
                ctx.block.clear()
            }
            LineKind.RESULT, LineKind.ASSIGNMENT -> {
                ctx.prev = r.value
                if (!r.isSubtotal) r.value?.let { ctx.block += it }
            }
            else -> Unit
        }
    }

    /**
     * Completions for the cursor at [cursor]. After a trailing `=` it offers the totals and `prev`;
     * a partly typed name offers the names this note has defined, plus `grand total`, `total` and `prev`.
     */
    fun suggest(document: String, cursor: Int): List<Suggestion> {
        val c = cursor.coerceIn(0, document.length)
        val lineStart = document.lastIndexOf('\n', c - 1) + 1
        val before = document.substring(lineStart, c)
        val earlier = if (lineStart == 0) emptyList() else document.substring(0, lineStart - 1).split('\n')
        val ctx = DocContext()
        for (raw in earlier) applyToContext(evaluateLine(raw, ctx), ctx)

        val out = ArrayList<Suggestion>()
        if (before.trimEnd().endsWith("=")) {
            // The answer for a line ending in "=" is offered in place, as the inline preview is.
            answers(document)[document.substring(0, lineStart).count { it == '\n' }]?.let { out += Suggestion(it, c) }
            return out
        }

        // The phrase being typed, e.g. "gr" or "Grand To", up to the cursor.
        val word = before.takeLastWhile { it.isLetter() || it == ' ' || it == '_' }.trimStart()
        if (word.isEmpty()) return out
        // Units and keywords only help inside a calculation, i.e. after a number on the line.
        val mathLine = before.dropLast(word.length).any { it.isDigit() }
        val names = LinkedHashSet<String>().apply {
            addAll(ctx.labels.values)
            addAll(listOf("grand total", "total", "prev"))
            if (mathLine) {
                addAll(listOf("in", "to"))
                addAll(registry.units.flatMap { it.names }.filter { ' ' !in it })
            }
        }
        for (name in rankMatches(word, names)) {
            val preview = valueOf(name.lowercase().replace('_', ' '), ctx)?.let { formatter.format(it) }
            out += Suggestion(name, c - word.length, preview)
        }
        return out
    }

    /**
     * Names that match what was typed: prefixes first, then near misses (one letter off, such as
     * "totl" for "total"), shortest first. Returns at most six.
     */
    private fun rankMatches(word: String, names: Collection<String>): List<String> {
        val w = word.lowercase().replace('_', ' ')
        return names
            .filter { it.length > 1 && !it.equals(word, ignoreCase = true) }
            .mapNotNull { n ->
                val l = n.lowercase()
                when {
                    l.startsWith(w) -> 0 to n
                    w.length >= 3 && editDistance(w, l.take(w.length)) <= 1 -> 1 to n
                    else -> null
                }
            }
            .sortedWith(compareBy({ it.first }, { it.second.length }))
            .map { it.second }
            .take(6)
    }

    private fun editDistance(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            prev = cur
        }
        return prev[b.length]
    }

    /**
     * The answer shown after a trailing "=" on each line, keyed by line index: `2+2=` → 4,
     * `Grand Total =` → the grand total. A line ending in "=" still counts for later lines
     * as its left side would.
     */
    fun answers(document: String): Map<Int, String> {
        val ctx = DocContext()
        val out = HashMap<Int, String>()
        for ((i, raw) in document.split('\n').withIndex()) {
            val t = raw.trimEnd()
            if (t.endsWith("=") && !t.startsWith("#") && !t.startsWith("//")) {
                val lhs = t.dropLast(1).trimEnd()
                val r = if (lhs.isEmpty()) LineResult.Text else evaluateLine(lhs, ctx)
                if (r.kind == LineKind.RESULT || r.kind == LineKind.ASSIGNMENT) r.display?.let { out[i] = it }
                applyToContext(r, ctx)
            } else {
                applyToContext(evaluateLine(raw, ctx), ctx)
            }
        }
        return out
    }

    /**
     * Results for the right-hand column, keyed by line index. Only lines that compute something get
     * one: an expression, a conversion or a running total. A bare value ("Lunch: $12.80") or a plain
     * assignment ("rent = 1450") would only repeat itself, so it gets none.
     */
    fun sideResults(document: String): Map<Int, String> {
        val lines = document.split('\n')
        // A trailing "=" only asks for the answer, so evaluate the line without it, as the ghost answer did.
        val evaluable = lines.map { raw ->
            val t = raw.trimEnd()
            if (t.endsWith("=") && !t.startsWith("#") && !t.startsWith("//")) t.dropLast(1) else raw
        }
        val out = HashMap<Int, String>()
        for ((i, r) in evaluateLines(evaluable).withIndex()) {
            if (r.kind != LineKind.RESULT && r.kind != LineKind.ASSIGNMENT) continue
            val display = r.display ?: continue
            if (lines[i].trimEnd().endsWith("=") || computes(lines[i])) out[i] = display
        }
        return out
    }

    /** Whether the part of [raw] after its name or label holds an operation, not just a value. */
    private fun computes(raw: String): Boolean {
        var body = raw.substringBefore("//").trim()
        if (body.endsWith("=")) body = body.dropLast(1).trim()
        body = when {
            body.contains('=') -> body.substringAfter('=')
            body.contains(':') -> body.substringAfter(':')
            else -> body
        }.trim()
        if (body.isEmpty()) return false
        if (body.any { it in "+-×÷*/^%()" }) return true
        return body.split(Regex("\\s+")).any { it.lowercase() in COMPUTE_WORDS }
    }

    /** Current value of a name as the note would see it, or null if it is not set. */
    private fun valueOf(name: String, ctx: DocContext): Value? = when (name) {
        "grand total" -> ctx.sections.takeIf { it.isNotEmpty() }?.let { sum(it) }
        "total" -> ctx.block.takeIf { it.isNotEmpty() }?.let { sum(it) }
        "prev" -> ctx.prev
        else -> ctx.variables[name]
    }

    /** Evaluate one standalone expression (no document context). */
    fun evaluateExpression(expr: String): LineResult = evaluateLine(expr, DocContext())

    /**
     * Classifies the text of [document] for syntax colouring. Follows the evaluator's rules, so a
     * word counts as a variable only after an earlier line has assigned it. Spans are sorted by
     * position and never overlap.
     */
    fun highlight(document: String): List<SyntaxSpan> {
        val lines = document.split('\n')
        val spans = ArrayList<SyntaxSpan>()
        val defined = HashSet<String>()
        var base = 0
        for (raw in lines) {
            // Colour by line shape: "Auto = 85 + 60 =" has a name before "=" even though its trailing
            // "=" stops it evaluating as an assignment.
            highlightLine(raw, base, true, defined, spans)
            base += raw.length + 1
        }
        return spans.sortedBy { it.start }
    }

    private fun highlightLine(raw: String, base: Int, assigned: Boolean, defined: MutableSet<String>, out: MutableList<SyntaxSpan>) {
        val lead = raw.indexOfFirst { !it.isWhitespace() }
        if (lead < 0) return
        val content = raw.substring(lead, raw.indexOfLast { !it.isWhitespace() } + 1)
        val at = base + lead
        if (content.startsWith("#")) { out += SyntaxSpan(at, at + content.length, SyntaxRole.HEADER); return }
        if (content.startsWith("//")) { out += SyntaxSpan(at, at + content.length, SyntaxRole.COMMENT); return }

        // Trailing comment, then "Label:" — mirrors evaluateLine.
        var segEnd = content.length
        val slash = content.indexOf("//")
        if (slash > 0) {
            out += SyntaxSpan(at + slash, at + content.length, SyntaxRole.COMMENT)
            segEnd = content.substring(0, slash).trimEnd().length
        }
        var segStart = 0
        val colon = content.indexOf(':')
        if (colon in 1 until segEnd) {
            val label = content.substring(0, colon)
            if (label.any { it.isLetter() } && !label.contains('=')) {
                out += SyntaxSpan(at, at + colon + 1, SyntaxRole.LABEL)
                segStart = colon + 1
                while (segStart < segEnd && content[segStart].isWhitespace()) segStart++
            }
        }

        val spanned = try {
            Lexer.tokenizeSpans(content.substring(segStart, segEnd))
        } catch (_: Exception) {
            return
        }
        val toks = spanned.map { it.token }
        val origin = at + segStart
        // Words before the "=" name the variable being assigned (one or more words).
        val eq = toks.indexOf(Token.Sym("="))
        // Total words keep their total colour ("Total = 636.79" is not a definition).
        val firstWord = (toks.firstOrNull() as? Token.Word)?.lower
        val defEnd = if (assigned && eq >= 1 && toks.subList(0, eq).all { it is Token.Word } && firstWord !in TOTAL_WORDS) eq else 0
        val assignName = if (defEnd > 0) toks.subList(0, defEnd).joinToString(" ") { (it as Token.Word).lower } else null

        var k = 0
        while (k < toks.size) {
            val s = origin + spanned[k].start
            val e = origin + spanned[k].end
            var step = 1
            when (val tok = toks[k]) {
                is Token.Num -> out += SyntaxSpan(s, e, SyntaxRole.NUMBER)
                is Token.Sym -> out += SyntaxSpan(s, e, SyntaxRole.OPERATOR)
                is Token.Word -> {
                    val w = tok.lower
                    val nextIsTotal = (toks.getOrNull(k + 1) as? Token.Word)?.lower == "total"
                    val role: SyntaxRole? = when {
                        k < defEnd -> SyntaxRole.DEFINITION
                        w in TOTAL_WORDS -> SyntaxRole.TOTAL
                        (w == "grand" && nextIsTotal) || w == "grand total" -> SyntaxRole.TOTAL
                        w in defined -> SyntaxRole.VARIABLE
                        w == "x" -> SyntaxRole.OPERATOR // "3 x 4" → multiplication
                        w in KEYWORD_WORDS -> SyntaxRole.KEYWORD
                        w in CONSTANTS -> SyntaxRole.CONSTANT
                        FUNCTIONS.containsKey(w) -> SyntaxRole.FUNCTION
                        else -> null
                    }
                    if (role != null) {
                        out += SyntaxSpan(s, e, role)
                    } else {
                        // Longest unit name starting here, possibly several words ("square feet").
                        step = unitWordCount(toks, k)
                        if (step > 0) {
                            out += SyntaxSpan(s, origin + spanned[k + step - 1].end, SyntaxRole.UNIT)
                        } else {
                            step = 1
                        }
                    }
                }
            }
            k += step
        }
        if (assignName != null) defined += assignName
    }

    /** Number of tokens, from [start], that form the longest unit name; 0 if none. Mirrors matchUnit. */
    private fun unitWordCount(toks: List<Token>, start: Int): Int {
        val maxTokens = registry.maxWords * 2 + 1
        var best = 0
        val sb = StringBuilder()
        var i = 0
        while (i < maxTokens && start + i < toks.size) {
            when (val tok = toks[start + i]) {
                is Token.Word -> {
                    if (i == 0 && tok.lower in NON_UNIT_WORDS) return 0
                    if (sb.isNotEmpty() && !sb.endsWith("/")) sb.append(' ')
                    sb.append(tok.text)
                }
                is Token.Sym -> if (tok.s == "/" && sb.isNotEmpty()) sb.append('/') else break
                else -> break
            }
            i++
            if (!sb.endsWith("/") && registry.lookup(sb.toString()) != null) best = i
        }
        return best
    }

    // ------------------------------------------------------------------------------------------

    private class DocContext {
        val variables = HashMap<String, Value>()
        /** Display spelling of each variable name, keyed by its lower-case form. */
        val labels = LinkedHashMap<String, String>()
        var prev: Value? = null
        /** Totals of the blocks already closed by a blank line or heading. */
        val sections = ArrayList<Value>()
        val block = ArrayList<Value>()
    }

    private fun evaluateLine(raw: String, ctx: DocContext): LineResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return LineResult.Empty
        if (trimmed.startsWith("#")) return LineResult.Header
        if (trimmed.startsWith("//")) return LineResult.Comment

        var text = trimmed
        // inline comment
        val slash = text.indexOf("//")
        if (slash > 0) text = text.substring(0, slash).trim()
        // "Label: expression"
        val colon = text.indexOf(':')
        if (colon > 0) {
            val label = text.substring(0, colon)
            if (label.any { it.isLetter() } && !label.contains('=')) text = text.substring(colon + 1).trim()
        }
        if (text.isEmpty()) return LineResult.Text

        val tokens = try {
            Lexer.tokenize(text)
        } catch (e: Exception) {
            return LineResult.Text
        }
        if (tokens.isEmpty()) return LineResult.Text

        // 1. strict parse
        val strictError: String
        try {
            return run(tokens, ctx)
        } catch (e: CalcException) {
            strictError = e.message ?: "Error"
        } catch (e: ArithmeticException) {
            strictError = e.message ?: "Error"
        }

        // 2. lenient: drop leading / trailing words ("Coffee 4.50", "3 km walk")
        val maxDrop = minOf(6, tokens.size - 1)
        for (lead in 0..maxDrop) {
            if (lead > 0 && tokens[lead - 1] !is Token.Word) break
            for (trail in 0..maxDrop - lead) {
                if (lead == 0 && trail == 0) continue
                if (trail > 0 && tokens[tokens.size - trail] !is Token.Word) break
                val sub = tokens.subList(lead, tokens.size - trail)
                if (sub.isEmpty()) continue
                // A lone number pulled out of a sentence ("buy 3 apples") is not a calculation.
                if (trail > 0 && sub.size == 1 && sub[0] is Token.Num) continue
                if (lead > 0 && sub.size == 1 && sub[0] is Token.Word) continue
                try {
                    return run(sub, ctx)
                } catch (_: CalcException) {
                } catch (_: ArithmeticException) {
                }
            }
        }
        // Looks like prose rather than a broken calculation → plain text, no error shown.
        val looksLikeMath = tokens.any { it is Token.Num } &&
            tokens.count { it is Token.Word } <= tokens.count { it !is Token.Word }
        return if (looksLikeMath) LineResult(LineKind.ERROR, error = strictError) else LineResult.Text
    }

    private fun run(tokens: List<Token>, ctx: DocContext): LineResult {
        val parser = Parser(tokens, ctx)
        // assignment: one or more words, then "=" — "Cab = …", "Grand Total = …"
        val eq = tokens.indexOf(Token.Sym("="))
        if (eq >= 1 && tokens.subList(0, eq).all { it is Token.Word }) {
            val words = tokens.subList(0, eq).map { it as Token.Word }
            val name = words.joinToString(" ") { it.lower }
            if (words.size == 1 && (name in RESERVED || FUNCTIONS.containsKey(name) || name in CONSTANTS)) throw CalcException("Reserved name")
            if (words.any { it.lower in CONVERSION_WORDS }) throw CalcException("Reserved name")
            parser.pos = eq + 1
            val v = parser.parseLine()
            parser.expectEnd()
            ctx.variables[name] = v
            ctx.labels[name] = words.joinToString(" ") { it.text }
            return LineResult(
                LineKind.ASSIGNMENT, display = formatter.format(v), value = v,
                isSubtotal = isSubtotalExpr(tokens.subList(eq + 1, tokens.size)),
            )
        }
        val v = parser.parseLine()
        parser.expectEnd()
        return LineResult(LineKind.RESULT, display = formatter.format(v), value = v, isSubtotal = isSubtotalExpr(tokens))
    }

    /** True for an expression that is only a running total: `sum`, `total`, `grand total`, `avg`… */
    private fun isSubtotalExpr(expr: List<Token>): Boolean {
        val words = expr.map { (it as? Token.Word)?.lower ?: return false }
        return words.isNotEmpty() && words.joinToString(" ") in SUBTOTAL_EXPRS
    }

    // ------------------------------------------------------------------------------------------

    private inner class Parser(val t: List<Token>, val ctx: DocContext) {
        var pos = 0

        fun peek(o: Int = 0): Token? = t.getOrNull(pos + o)
        fun peekWord(o: Int = 0): String? = (peek(o) as? Token.Word)?.lower
        fun isSym(s: String, o: Int = 0) = (peek(o) as? Token.Sym)?.s == s
        fun atEnd() = pos >= t.size
        fun expectEnd() { if (!atEnd()) throw CalcException("Unexpected ${describe(peek())}") }

        private fun describe(tok: Token?): String = when (tok) {
            null -> "end"
            is Token.Num -> tok.text
            is Token.Word -> tok.text
            is Token.Sym -> tok.s
        }

        // line := expr (conversion)*
        fun parseLine(): Value {
            var v = parseBitwise()
            while (!atEnd()) {
                val w = peekWord() ?: break
                if (w !in CONVERSION_WORDS) break
                pos++
                v = parseConversionTarget(v)
            }
            return v
        }

        private fun parseConversionTarget(v: Value): Value {
            // "as a % of X", "as % of X", "as percent of X"
            val save = pos
            if (peekWord() == "a") pos++
            if (isSym("%") || peekWord() == "percent" || peekWord() == "percentage") {
                pos++
                if (peekWord() == "of") {
                    pos++
                    val base = parseBitwise()
                    return asPercentOf(v, base)
                }
                if (v is Quantity && v.isPlain) return v.copy(amount = v.amount * 100, percent = true)
                throw CalcException("Expected 'of'")
            }
            pos = save

            when (peekWord()) {
                "hex", "hexadecimal" -> { pos++; return numberFormat(v, NumberFormat.HEX) }
                "binary", "bin" -> { pos++; return numberFormat(v, NumberFormat.BINARY) }
                "octal", "oct" -> { pos++; return numberFormat(v, NumberFormat.OCTAL) }
                "sci", "scientific", "exponential" -> { pos++; return numberFormat(v, NumberFormat.SCIENTIFIC) }
                "decimal", "dec" -> { pos++; return numberFormat(v, NumberFormat.DECIMAL) }
            }

            if (v is DateTimeValue) {
                val zone = matchZone() ?: throw CalcException("Unknown time zone")
                return v.copy(dateTime = v.dateTime.withZoneSameInstant(zone), hasTime = true, showZone = true)
            }

            val unit = matchUnit() ?: throw CalcException("Unknown unit")
            return convert(v, unit)
        }

        private fun matchZone(): java.time.ZoneId? {
            // longest match over up to 3 words
            for (n in 3 downTo 1) {
                if (pos + n > t.size) continue
                val words = (0 until n).map { peek(it) as? Token.Word ?: return@map null }
                if (words.any { it == null }) continue
                val name = words.joinToString(" ") { it!!.text }
                val zone = ZoneCatalog.find(name)
                    ?: runCatching { java.time.ZoneId.of(name.replace(' ', '_')) }.getOrNull()
                if (zone != null) { pos += n; return zone }
            }
            return null
        }

        /** Longest unit name starting at [pos] (multi-word "square feet", slash "km/h"). */
        fun matchUnit(): UnitDef? {
            val maxTokens = registry.maxWords * 2 + 1
            var best: UnitDef? = null
            var bestLen = 0
            val sb = StringBuilder()
            var i = 0
            while (i < maxTokens && pos + i < t.size) {
                val tok = t[pos + i]
                when {
                    tok is Token.Word -> {
                        if (i == 0 && tok.lower in NON_UNIT_WORDS) return null
                        if (sb.isNotEmpty() && !sb.endsWith("/")) sb.append(' ')
                        sb.append(tok.text)
                    }
                    tok is Token.Sym && tok.s == "/" && sb.isNotEmpty() -> sb.append('/')
                    tok is Token.Num && sb.endsWith("/") -> break
                    else -> break
                }
                i++
                if (!sb.endsWith("/")) {
                    val u = registry.lookup(sb.toString())
                    if (u != null) { best = u; bestLen = i }
                }
            }
            if (best != null) pos += bestLen
            return best
        }

        // bitwise: lowest arithmetic precedence
        private fun parseBitwise(): Value {
            var left = parseAdditive()
            while (true) {
                val op = when {
                    isSym("&") -> "&"; isSym("|") -> "|"; isSym("<<") -> "<<"; isSym(">>") -> ">>"
                    peekWord() == "xor" -> "xor"
                    else -> return left
                }
                pos++
                val right = parseAdditive()
                left = bitwise(left, right, op)
            }
        }

        private fun parseAdditive(): Value {
            var left = parseMultiplicative()
            while (true) {
                val op = when {
                    isSym("+") || peekWord() == "plus" || peekWord() == "add" -> '+'
                    isSym("-") || peekWord() == "minus" || peekWord() == "subtract" -> '-'
                    peekWord() == "with" -> '+'
                    peekWord() == "without" -> '-'
                    else -> return left
                }
                pos++
                val right = parseMultiplicative()
                left = if (op == '+') add(left, right) else subtract(left, right)
            }
        }

        private fun parseMultiplicative(): Value {
            var left = parsePercentOf()
            while (true) {
                val op: Char = when {
                    isSym("*") -> '*'
                    isSym("/") -> '/'
                    peekWord() == "times" || peekWord() == "mul" -> '*'
                    peekWord() == "x" && !ctx.variables.containsKey("x") -> '*'
                    peekWord() == "multiplied" && peekWord(1) == "by" -> { pos++; '*' }
                    peekWord() == "divided" && peekWord(1) == "by" -> { pos++; '/' }
                    peekWord() == "divide" && peekWord(1) == "by" -> { pos++; '/' }
                    peekWord() == "over" || peekWord() == "per" -> '/'
                    peekWord() == "mod" -> 'm'
                    startsPrimary() -> 'i' // implicit multiplication: 2(3+1), 2 pi, 3 x
                    else -> return left
                }
                if (op != 'i') pos++
                val right = parsePercentOf()
                left = when (op) {
                    '*', 'i' -> multiply(left, right)
                    '/' -> divide(left, right)
                    else -> modulo(left, right)
                }
            }
        }

        private fun startsPrimary(): Boolean {
            val tok = peek() ?: return false
            return when (tok) {
                is Token.Num -> false // "2 3" is not 6
                is Token.Sym -> tok.s == "("
                is Token.Word -> {
                    val w = tok.lower
                    ctx.variables.containsKey(w) || w in CONSTANTS || FUNCTIONS.containsKey(w)
                }
            }
        }

        // "20% of 50", "5% on 100", "5% off 100"
        private fun parsePercentOf(): Value {
            val left = parseUnary()
            if (left is Quantity && left.percent) {
                when (peekWord()) {
                    "of" -> { pos++; val b = parseUnary(); return scale(b, left.amount / 100) }
                    "on" -> { pos++; val b = parseUnary(); return scale(b, 1 + left.amount / 100) }
                    "off" -> { pos++; val b = parseUnary(); return scale(b, 1 - left.amount / 100) }
                }
            }
            return left
        }

        private fun parseUnary(): Value {
            if (isSym("-")) { pos++; return negate(parseUnary()) }
            if (isSym("+")) { pos++; return parseUnary() }
            return parsePower()
        }

        private fun parsePower(): Value {
            val base = parsePostfix()
            if (isSym("^")) {
                pos++
                val exp = parseUnary()
                return power(base, exp)
            }
            return base
        }

        private fun parsePostfix(): Value {
            var v = parsePrimary()
            loop@ while (true) {
                val tok = peek() ?: break
                when {
                    tok is Token.Sym && tok.s == "%" -> {
                        pos++
                        val q = v as? Quantity ?: throw CalcException("Bad %")
                        if (!q.isPlain) throw CalcException("Bad %")
                        v = q.copy(percent = true)
                    }
                    tok is Token.Sym && tok.s == "!" -> {
                        pos++
                        v = applyFunction("fact", v)
                    }
                    tok is Token.Word && v is Quantity && v.isPlain && SCALES.containsKey(tok.text) -> {
                        pos++
                        v = v.copy(amount = v.amount * SCALES.getValue(tok.text))
                    }
                    tok is Token.Word && v is Quantity && v.isPlain && SCALE_WORDS.containsKey(tok.lower) -> {
                        pos++
                        v = v.copy(amount = v.amount * SCALE_WORDS.getValue(tok.lower))
                    }
                    tok is Token.Word && v is Quantity && v.unit == null && !v.percent -> {
                        val u = matchUnit() ?: break@loop
                        v = v.copy(unit = u)
                    }
                    else -> break@loop
                }
            }
            return v
        }

        private fun parsePrimary(): Value {
            val tok = peek() ?: throw CalcException("Unexpected end")
            when (tok) {
                is Token.Num -> { pos++; return Quantity(tok.value) }
                is Token.Sym -> {
                    if (tok.s == "(") {
                        pos++
                        val v = parseLine()
                        if (isSym(")")) pos++ // tolerate a missing closing paren at end of line
                        else if (!atEnd()) throw CalcException("Expected )")
                        return v
                    }
                    throw CalcException("Unexpected ${tok.s}")
                }
                is Token.Word -> return parseWordPrimary(tok)
            }
        }

        /** A multi-word variable such as "grand total" if one is defined at [pos]; advances past it. */
        private fun multiWordVariable(): Value? {
            for (n in 3 downTo 2) {
                val words = t.drop(pos).take(n)
                if (words.size < n || words.any { it !is Token.Word }) continue
                val name = words.joinToString(" ") { (it as Token.Word).lower }
                ctx.variables[name]?.let { pos += n; return it }
            }
            return null
        }

        private fun parseWordPrimary(tok: Token.Word): Value {
            multiWordVariable()?.let { return it }
            val w = tok.lower
            // currency prefix: $5, € 3, USD 20
            val save = pos
            val u = if (w !in RESERVED && !ctx.variables.containsKey(w)) matchUnit() else null
            if (u != null) {
                if (u.dimension == Dimension.CURRENCY && (peek() is Token.Num || isSym("(") || isSym("-"))) {
                    val amount = if (isSym("-")) { pos++; negate(parsePostfixNoUnit()) } else parsePostfixNoUnit()
                    val q = amount as? Quantity ?: throw CalcException("Expected amount")
                    return q.copy(unit = u)
                }
                pos = save
            }
            pos++
            ctx.variables[w]?.let { return it }
            when (w) {
                "pi", "π" -> return Quantity(Math.PI)
                "e" -> return Quantity(Math.E)
                "tau", "τ" -> return Quantity(2 * Math.PI)
                "phi", "φ" -> return Quantity((1 + Math.sqrt(5.0)) / 2)
                "prev", "previous", "ans", "last" -> return ctx.prev ?: throw CalcException("No previous result")
                "sum", "total" -> return sum(ctx.block)
                "grand total" -> return sum(ctx.sections)
                "grand" -> {
                    if (peekWord() != "total") throw CalcException("Unknown word ${tok.text}")
                    pos++
                    return sum(ctx.sections)
                }
                "avg", "average", "mean" -> {
                    if (ctx.block.isEmpty()) throw CalcException("Nothing to average")
                    val s = sum(ctx.block)
                    val n = ctx.block.count { it is Quantity }
                    return divide(s, Quantity(n.toDouble()))
                }
                "now", "time" -> return DateTimeValue(ZonedDateTime.now(clock), hasTime = true)
                "today" -> return DateTimeValue(ZonedDateTime.now(clock).truncatedTo(ChronoUnit.DAYS), hasTime = false)
                "tomorrow" -> return DateTimeValue(ZonedDateTime.now(clock).truncatedTo(ChronoUnit.DAYS).plusDays(1), hasTime = false)
                "yesterday" -> return DateTimeValue(ZonedDateTime.now(clock).truncatedTo(ChronoUnit.DAYS).minusDays(1), hasTime = false)
            }
            if (FUNCTIONS.containsKey(w)) {
                val arg = if (isSym("(")) parsePrimary() else parsePower()
                return applyFunction(w, arg)
            }
            if (w == "root" || w == "sqrt") throw CalcException("Expected argument")
            throw CalcException("Unknown word ${tok.text}")
        }

        /** Number (with scale) right after a currency symbol, without attaching another unit. */
        private fun parsePostfixNoUnit(): Value {
            var v = parsePrimary()
            while (true) {
                val tok = peek() as? Token.Word ?: break
                val q = v as? Quantity ?: break
                val m = SCALES[tok.text] ?: SCALE_WORDS[tok.lower] ?: break
                pos++
                v = q.copy(amount = q.amount * m)
            }
            return v
        }
    }

    // ------------------------------------------------------------------------------------------
    // Arithmetic

    private fun numberFormat(v: Value, f: NumberFormat): Value {
        val q = v as? Quantity ?: throw CalcException("Not a number")
        return q.copy(format = f)
    }

    private fun asPercentOf(v: Value, base: Value): Value {
        val a = v as? Quantity ?: throw CalcException("Not a number")
        val b = base as? Quantity ?: throw CalcException("Not a number")
        val ratio = toCommon(a, b).let { (x, y) -> if (y == 0.0) throw CalcException("Division by zero") else x / y }
        return Quantity(ratio * 100, percent = true)
    }

    /** Returns the two amounts expressed in the same unit (b's unit when both have one). */
    private fun toCommon(a: Quantity, b: Quantity): Pair<Double, Double> {
        val ua = a.unit
        val ub = b.unit
        if (ua == null || ub == null) return a.amount to b.amount
        if (ua.dimension != ub.dimension) throw CalcException("Incompatible units")
        return ub.fromBase(ua.toBase(a.amount)) to b.amount
    }

    private fun convert(v: Value, unit: UnitDef): Value {
        val q = v as? Quantity ?: throw CalcException("Cannot convert")
        if (q.percent) throw CalcException("Cannot convert a percentage")
        val from = q.unit ?: return q.copy(unit = unit)
        if (from.dimension != unit.dimension) throw CalcException("Cannot convert ${from.symbol} to ${unit.symbol}")
        return q.copy(amount = unit.fromBase(from.toBase(q.amount)), unit = unit)
    }

    private fun negate(v: Value): Value = when (v) {
        is Quantity -> v.copy(amount = -v.amount)
        is DateTimeValue -> throw CalcException("Cannot negate a date")
    }

    private fun scale(v: Value, factor: Double): Value {
        val q = v as? Quantity ?: throw CalcException("Not a number")
        return q.copy(amount = q.amount * factor)
    }

    private fun add(a: Value, b: Value): Value = addSub(a, b, 1.0)
    private fun subtract(a: Value, b: Value): Value = addSub(a, b, -1.0)

    private fun addSub(a: Value, b: Value, sign: Double): Value {
        if (a is DateTimeValue) {
            if (b is DateTimeValue) {
                if (sign > 0) throw CalcException("Cannot add dates")
                return dateDifference(a, b)
            }
            return shiftDate(a, b as Quantity, sign)
        }
        if (b is DateTimeValue) {
            if (sign < 0) throw CalcException("Cannot subtract a date")
            return shiftDate(b, a as Quantity, 1.0)
        }
        a as Quantity; b as Quantity
        // x + 5%  →  x * 1.05
        if (b.percent && !a.percent) return a.copy(amount = a.amount * (1 + sign * b.amount / 100))
        if (a.percent && b.percent) return a.copy(amount = a.amount + sign * b.amount)
        if (a.percent) throw CalcException("Cannot add a number to a percentage")
        val ua = a.unit
        val ub = b.unit
        return when {
            ua == null && ub == null -> a.copy(amount = a.amount + sign * b.amount)
            ua == null -> b.copy(amount = a.amount + sign * b.amount, format = a.format)
            ub == null -> a.copy(amount = a.amount + sign * b.amount)
            ua.dimension != ub.dimension -> throw CalcException("Incompatible units")
            // temperatures: add differences, not absolute values
            ua.offset != 0.0 || ub.offset != 0.0 -> a.copy(amount = a.amount + sign * b.amount * ub.factor / ua.factor)
            else -> a.copy(amount = a.amount + sign * ua.fromBase(ub.toBase(b.amount)))
        }
    }

    private fun shiftDate(d: DateTimeValue, q: Quantity, sign: Double): Value {
        val unit = q.unit ?: registry.byId("day") ?: throw CalcException("Need a unit")
        if (unit.dimension != Dimension.TIME) throw CalcException("Can only add time to a date")
        val amount = q.amount * sign
        val whole = amount == floor(amount)
        val dt = when {
            whole && unit.id == "month" -> d.dateTime.plusMonths(amount.toLong())
            whole && unit.id == "year" -> d.dateTime.plusYears(amount.toLong())
            whole && unit.id == "decade" -> d.dateTime.plusYears(amount.toLong() * 10)
            whole && unit.id == "century" -> d.dateTime.plusYears(amount.toLong() * 100)
            whole && unit.id == "week" -> d.dateTime.plusWeeks(amount.toLong())
            whole && unit.id == "day" -> d.dateTime.plusDays(amount.toLong())
            else -> d.dateTime.plus(Duration.ofMillis((unit.toBase(amount) * 1000).roundToLong()))
        }
        val hasTime = d.hasTime || !(unit.id in setOf("day", "week", "month", "year", "decade", "century") && whole)
        return d.copy(dateTime = dt, hasTime = hasTime)
    }

    private fun dateDifference(a: DateTimeValue, b: DateTimeValue): Value {
        val seconds = Duration.between(b.dateTime, a.dateTime).seconds.toDouble()
        val days = seconds / 86400.0
        val unit = if (abs(days) >= 1 || (!a.hasTime && !b.hasTime)) registry.byId("day") else registry.byId("hour")
        unit ?: return Quantity(days)
        return Quantity(unit.fromBase(seconds), unit)
    }

    private fun multiply(a: Value, b: Value): Value {
        a as? Quantity ?: throw CalcException("Cannot multiply a date")
        b as? Quantity ?: throw CalcException("Cannot multiply a date")
        if (b.percent && !a.percent) return a.copy(amount = a.amount * b.amount / 100)
        if (a.percent && !b.percent) return b.copy(amount = b.amount * a.amount / 100)
        val ua = a.unit
        val ub = b.unit
        return when {
            ua == null && ub == null -> a.copy(amount = a.amount * b.amount, percent = a.percent && b.percent)
            ua == null -> b.copy(amount = a.amount * b.amount)
            ub == null -> a.copy(amount = a.amount * b.amount)
            else -> combine(a, b, ua, ub, multiply = true)
        }
    }

    private fun divide(a: Value, b: Value): Value {
        a as? Quantity ?: throw CalcException("Cannot divide a date")
        b as? Quantity ?: throw CalcException("Cannot divide a date")
        if (b.amount == 0.0) throw CalcException("Division by zero")
        if (b.percent && !a.percent) return a.copy(amount = a.amount / (b.amount / 100))
        val ua = a.unit
        val ub = b.unit
        return when {
            ua == null && ub == null -> a.copy(amount = a.amount / b.amount)
            ub == null -> a.copy(amount = a.amount / b.amount)
            ua == null -> throw CalcException("Cannot divide by a unit")
            ua.dimension == ub.dimension -> Quantity(ua.toBase(a.amount) / ub.toBase(b.amount))
            else -> combine(a, b, ua, ub, multiply = false)
        }
    }

    /** Derived units: length×length=area, length/time=speed, … */
    private fun combine(a: Quantity, b: Quantity, ua: UnitDef, ub: UnitDef, multiply: Boolean): Quantity {
        val da = ua.dimension
        val db = ub.dimension
        val baseA = ua.toBase(a.amount)
        val baseB = ub.toBase(b.amount)
        val rule = DERIVED.firstOrNull { it.a == da && it.b == db && it.multiply == multiply }
            ?: (if (multiply) DERIVED.firstOrNull { it.a == db && it.b == da && it.multiply } else null)
            ?: throw CalcException("Incompatible units")
        val base = (if (multiply) baseA * baseB else baseA / baseB) * rule.factor
        val preferred = preferredUnit(rule.result, ua, ub, multiply)
        return Quantity(preferred.fromBase(base), preferred)
    }

    private fun preferredUnit(dim: Dimension, ua: UnitDef, ub: UnitDef, multiply: Boolean): UnitDef {
        val candidates = buildList {
            if (multiply && ua.id == ub.id) {
                add(ua.symbol + "²"); add(ua.symbol + "³")
            } else if (multiply) {
                add(ua.symbol + "³"); add(ub.symbol + "³")
            } else {
                add(ua.symbol + "/" + ub.symbol)
                add(ua.symbol.removeSuffix("²") .removeSuffix("³"))
                add(ua.symbol.removeSuffix("³") + "²")
            }
        }
        for (c in candidates) {
            registry.units.firstOrNull { it.dimension == dim && (it.symbol == c || c.lowercase() in it.names || c in it.exactNames) }
                ?.let { return it }
        }
        // same-unit power on area etc.: fall back to the dimension's base unit
        return registry.units.first { it.dimension == dim && it.factor == 1.0 && it.offset == 0.0 }
    }

    private fun modulo(a: Value, b: Value): Value {
        a as? Quantity ?: throw CalcException("Bad mod")
        b as? Quantity ?: throw CalcException("Bad mod")
        if (b.amount == 0.0) throw CalcException("Division by zero")
        val (x, y) = toCommon(a, b)
        val r = x - y * floor(x / y)
        return (if (a.unit != null && b.unit != null) b else a).copy(amount = r)
    }

    private fun power(a: Value, b: Value): Value {
        a as? Quantity ?: throw CalcException("Bad power")
        val e = (b as? Quantity)?.takeIf { it.isPlain } ?: throw CalcException("Bad exponent")
        val u = a.unit
        if (u == null) return a.copy(amount = Math.pow(a.amount, e.amount))
        if (u.dimension == Dimension.LENGTH && (e.amount == 2.0 || e.amount == 3.0)) {
            var r: Quantity = a
            repeat(e.amount.toInt() - 1) { r = multiply(r, a) as Quantity }
            return r
        }
        return a.copy(amount = Math.pow(a.amount, e.amount))
    }

    private fun bitwise(a: Value, b: Value, op: String): Value {
        val x = (a as? Quantity)?.amount?.toLong() ?: throw CalcException("Bad operand")
        val y = (b as? Quantity)?.amount?.toLong() ?: throw CalcException("Bad operand")
        val r = when (op) {
            "&" -> x and y; "|" -> x or y; "xor" -> x xor y
            "<<" -> x shl y.toInt(); ">>" -> x shr y.toInt()
            else -> throw CalcException("Bad operator")
        }
        return (a as Quantity).copy(amount = r.toDouble(), unit = null, percent = false)
    }

    private fun sum(values: List<Value>): Value {
        var acc: Quantity? = null
        for (v in values) {
            val q = v as? Quantity ?: continue
            if (q.percent) continue
            acc = when {
                acc == null -> q.copy(format = NumberFormat.DECIMAL)
                acc.unit == null && q.unit != null -> q.copy(amount = acc.amount + q.amount, format = NumberFormat.DECIMAL)
                q.unit != null && acc.unit != null && q.unit.dimension != acc.unit.dimension -> acc
                else -> (add(acc, q) as Quantity)
            }
        }
        return acc ?: Quantity(0.0)
    }

    private fun applyFunction(name: String, arg: Value): Value {
        val q = arg as? Quantity ?: throw CalcException("$name needs a number")
        val f = FUNCTIONS[name] ?: throw CalcException("Unknown function")
        var x = q.amount
        if (name in TRIG && q.unit?.dimension == Dimension.ANGLE) x = q.unit.toBase(q.amount)
        val r = f(x)
        if (r.isNaN() || r.isInfinite()) throw ArithmeticException("Out of range")
        return when (name) {
            "abs", "round", "ceil", "floor", "trunc" -> q.copy(amount = r)
            else -> Quantity(r)
        }
    }

    private data class Derived(val a: Dimension, val b: Dimension, val multiply: Boolean, val result: Dimension, val factor: Double = 1.0)

    companion object {
        private val CONVERSION_WORDS = setOf("in", "to", "as", "into")

        private val SCALES = mapOf("k" to 1e3, "K" to 1e3, "M" to 1e6, "B" to 1e9)
        private val SCALE_WORDS = mapOf(
            "thousand" to 1e3, "million" to 1e6, "mn" to 1e6, "mil" to 1e6, "mln" to 1e6,
            "billion" to 1e9, "bn" to 1e9, "trillion" to 1e12, "tn" to 1e12,
            "lakh" to 1e5, "lakhs" to 1e5, "crore" to 1e7, "crores" to 1e7,
        )

        private val CONSTANTS = setOf("pi", "π", "e", "tau", "τ", "phi", "φ", "prev", "previous", "ans", "last",
            "sum", "total", "avg", "average", "mean", "now", "time", "today", "tomorrow", "yesterday")

        /** Words that can never start a unit name. */
        private val NON_UNIT_WORDS = setOf("in", "to", "as", "into", "of", "on", "off", "plus", "minus", "times",
            "x", "mod", "over", "per", "with", "without", "xor", "and", "a")

        private val RESERVED = CONSTANTS + NON_UNIT_WORDS + CONVERSION_WORDS +
            setOf("hex", "binary", "octal", "sci", "scientific", "decimal", "percent", "grand")

        private val TOTAL_WORDS = setOf("sum", "total", "avg", "average", "mean")
        private val SUBTOTAL_EXPRS = setOf("sum", "total", "avg", "average", "mean", "grand total")
        /** Words that make a line an operation even without an operator symbol. */
        private val COMPUTE_WORDS = setOf("in", "to", "as", "of", "plus", "minus", "times", "by", "mod", "prev", "sum", "total", "avg", "average", "mean", "grand")

        /** Words that shape a calculation rather than name a value, for syntax colouring. */
        private val KEYWORD_WORDS = NON_UNIT_WORDS + CONVERSION_WORDS + SCALE_WORDS.keys + SCALES.keys +
            setOf("plus", "minus", "times", "mul", "add", "subtract", "with", "without", "multiplied", "divided",
                "divide", "by", "over", "per", "mod", "xor", "percent", "percentage", "hex", "hexadecimal",
                "binary", "bin", "octal", "oct", "decimal", "dec", "sci", "scientific", "exponential")

        private val TRIG = setOf("sin", "cos", "tan")

        private val FUNCTIONS: Map<String, (Double) -> Double> = mapOf(
            "sqrt" to { x -> Math.sqrt(x) },
            "cbrt" to { x -> Math.cbrt(x) },
            "abs" to { x -> abs(x) },
            "round" to { x -> Math.round(x).toDouble() },
            "ceil" to { x -> Math.ceil(x) },
            "floor" to { x -> floor(x) },
            "trunc" to { x -> if (x < 0) Math.ceil(x) else floor(x) },
            "sin" to { x -> Math.sin(x) },
            "cos" to { x -> Math.cos(x) },
            "tan" to { x -> Math.tan(x) },
            "asin" to { x -> Math.asin(x) }, "arcsin" to { x -> Math.asin(x) },
            "acos" to { x -> Math.acos(x) }, "arccos" to { x -> Math.acos(x) },
            "atan" to { x -> Math.atan(x) }, "arctan" to { x -> Math.atan(x) },
            "sinh" to { x -> Math.sinh(x) },
            "cosh" to { x -> Math.cosh(x) },
            "tanh" to { x -> Math.tanh(x) },
            "ln" to { x -> Math.log(x) },
            "log" to { x -> Math.log10(x) },
            "log2" to { x -> Math.log(x) / Math.log(2.0) },
            "log10" to { x -> Math.log10(x) },
            "exp" to { x -> Math.exp(x) },
            "fact" to { x -> factorial(x) },
            "factorial" to { x -> factorial(x) },
        )

        private fun factorial(x: Double): Double {
            if (x < 0 || x != floor(x)) throw CalcException("Factorial needs a whole number")
            if (x > 170) return Double.POSITIVE_INFINITY
            var r = 1.0
            for (i in 2..x.toInt()) r *= i
            return r
        }

        private val DERIVED = listOf(
            Derived(Dimension.LENGTH, Dimension.LENGTH, true, Dimension.AREA),
            Derived(Dimension.AREA, Dimension.LENGTH, true, Dimension.VOLUME, 1000.0), // m³ → L
            Derived(Dimension.LENGTH, Dimension.TIME, false, Dimension.SPEED),
            Derived(Dimension.SPEED, Dimension.TIME, true, Dimension.LENGTH),
            Derived(Dimension.LENGTH, Dimension.SPEED, false, Dimension.TIME),
            Derived(Dimension.AREA, Dimension.LENGTH, false, Dimension.LENGTH),
            Derived(Dimension.VOLUME, Dimension.LENGTH, false, Dimension.AREA, 0.001),
            Derived(Dimension.VOLUME, Dimension.AREA, false, Dimension.LENGTH, 0.001),
            Derived(Dimension.POWER, Dimension.TIME, true, Dimension.ENERGY),
            Derived(Dimension.ENERGY, Dimension.TIME, false, Dimension.POWER),
            Derived(Dimension.ENERGY, Dimension.POWER, false, Dimension.TIME),
            Derived(Dimension.DATA, Dimension.TIME, false, Dimension.DATA), // unused placeholder guard
        ).filterNot { it.a == Dimension.DATA }
    }
}
