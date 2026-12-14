package com.intellinote.app.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.intellinote.app.ui.theme.ExtendedColors
import com.intellinote.app.ui.theme.GeistMono

internal enum class Format(val marker: String, val block: Boolean = false) {
    Heading("# ", true), Subheading("## ", true), Checklist("- [ ] ", true),
    Bullet("- ", true), Quote("> ", true), Bold("**"), Italic("_"), Strike("~~"), Underline("++"), Highlight("=="), Code("`")
}

internal fun taskState(text: String, start: Int): Boolean? = when {
    text.startsWith("- [ ] ", start) -> false
    text.startsWith("- [x] ", start, ignoreCase = true) -> true
    else -> null
}

private val prefix = Regex("""^(?:#{1,6} |[-*] \[[xX ]\] |[-*] |> )""")

internal fun formatText(field: TextFieldValue, format: Format): TextFieldValue {
    val start = field.selection.min
    val end = field.selection.max
    val text = field.text
    val marker = format.marker
    if (format.block) {
        val from = text.lastIndexOf('\n', start - 1) + 1
        val to = text.indexOf('\n', maxOf(start, end - 1)).let { if (it < 0) text.length else it }
        val lines = text.substring(from, to).lines()
        val clear = lines.all { it.startsWith(marker) || format == Format.Checklist && taskState(it, 0) != null }
        val body = lines.joinToString("\n") { line -> (if (clear) "" else marker) + line.replaceFirst(prefix, "") }
        val next = text.replaceRange(from, to, body)
        val selection = if (start == end) TextRange((start + next.length - text.length).coerceIn(from, from + body.length))
            else TextRange(from, from + body.length)
        return TextFieldValue(next, selection)
    }
    val n = marker.length
    val remove = start >= n && text.startsWith(marker, start - n) && text.startsWith(marker, end)
    val selected = text.substring(start, end)
    return if (remove) TextFieldValue(text.replaceRange(start - n, end + n, selected), TextRange(start - n, end - n))
    else TextFieldValue(text.replaceRange(start, end, marker + selected + marker), TextRange(start + n, end + n))
}

internal fun continueList(before: TextFieldValue, after: TextFieldValue): TextFieldValue {
    val i = before.selection.start
    if (!before.selection.collapsed || after.selection.start != i + 1 || after.text.length != before.text.length + 1 ||
        after.text.getOrNull(i) != '\n' || before.text.getOrNull(i)?.let { it != '\n' } == true) return after
    val start = before.text.lastIndexOf('\n', i - 1) + 1
    val head = when {
        taskState(before.text, start) != null -> "- [ ] "
        before.text.startsWith("- ", start) -> "- "
        else -> return after
    }
    if (i == start + head.length) return TextFieldValue(before.text.removeRange(start, i), TextRange(start))
    return TextFieldValue(after.text.replaceRange(i + 1, i + 1, head), TextRange(i + 1 + head.length))
}

private val inlineMarkup = Regex("""(\*\*|~~|\+\+|==|`|(?<!\w)_(?!\s)|(?<!\w)\*(?![\s*]))(\S(?:.*?\S)?)\1""")

internal fun AnnotatedString.Builder.applyMarkdown(raw: String, cursorLine: Int, colors: ExtendedColors) {
    val hidden = SpanStyle(color = Color.Transparent, fontSize = 0.1.sp)
    var previous = ""
    var base = 0
    raw.lineSequence().forEachIndexed { line, source ->
        val end = base + source.length
        val task = taskState(source, 0)
        if (task != null) {
            addStyle(SpanStyle(color = Color.Transparent, fontFamily = GeistMono, fontSize = 10.sp), base, base + 6)
            if (task) addStyle(SpanStyle(color = colors.secondaryLabel, textDecoration = TextDecoration.LineThrough), base + 6, end)
        } else if (source.startsWith("- ") && cursorLine != line &&
            com.intellinote.engine.expenses.ExpenseParser.isPaymentLine(previous)
        ) {
            addStyle(SpanStyle(color = Color.Transparent, fontFamily = GeistMono), base, base + 2)
            addStyle(SpanStyle(color = colors.secondaryLabel, fontSize = 15.sp), base + 2, end)
        } else if (source.startsWith("> ")) {
            if (cursorLine != line) addStyle(SpanStyle(color = Color.Transparent, background = colors.yellow), base, base + 1)
            addStyle(SpanStyle(color = colors.secondaryLabel, fontStyle = FontStyle.Italic), base + 1, end)
        }
        for (match in inlineMarkup.findAll(source)) {
            val m = match.groupValues[1]
            val a = base + match.range.first
            val b = base + match.range.last + 1
            val style = when (m) {
                "**" -> SpanStyle(fontWeight = FontWeight.Bold)
                "==" -> SpanStyle(background = colors.yellow.copy(alpha = if (colors.dark) .32f else .38f))
                "++" -> SpanStyle(textDecoration = TextDecoration.Underline)
                "~~" -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                "`" -> SpanStyle(fontFamily = GeistMono, background = colors.fill)
                else -> SpanStyle(fontStyle = FontStyle.Italic)
            }
            addStyle(style, a + m.length, b - m.length)
            if (cursorLine != line) {
                addStyle(hidden, a, a + m.length)
                addStyle(hidden, b - m.length, b)
            }
        }
        previous = source
        base = end + 1
    }
}
