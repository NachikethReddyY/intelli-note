package com.intellinote.engine

/** What a piece of note text means, so the editor can colour it. */
enum class SyntaxRole {
    /** `# Heading` line. */
    HEADER,
    /** `// comment`, whole line or trailing. */
    COMMENT,
    /** The `Label:` in front of an expression. */
    LABEL,
    NUMBER,
    OPERATOR,
    /** A variable that an earlier line has defined, used later. */
    VARIABLE,
    /** The name on the left of `=` in an assignment. */
    DEFINITION,
    /** A unit or currency: `km`, `EUR`, `square feet`. */
    UNIT,
    FUNCTION,
    /** Conversion and operator words: `in`, `to`, `of`, `plus`, `k`. */
    KEYWORD,
    /** The running total words: `sum`, `total`, `avg`. */
    TOTAL,
    /** Built-in names such as `pi`, `today`, `prev`. */
    CONSTANT,
}

/** A coloured run of text. [start] is inclusive and [end] exclusive, as character offsets into the document. */
data class SyntaxSpan(val start: Int, val end: Int, val role: SyntaxRole)

/**
 * A completion offered while typing. Inserting it replaces the text from [replaceStart] up to the
 * cursor with [text]. [preview] is the value it would produce, shown alongside the name.
 */
data class Suggestion(val text: String, val replaceStart: Int, val preview: String? = null)
