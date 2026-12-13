package com.intellinote.app.data

/**
 * A note. Its body is free text; the title and preview are derived from it.
 *
 * A line counts as "content" when it is non-blank after stripping leading '#', '/' and whitespace.
 */
data class Pad(
    val id: Long,
    val body: String,
    val pinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
) {
    private val contentLines: List<String> by lazy {
        body.lineSequence().map { stripMarkers(it) }.filter { it.isNotEmpty() }.toList()
    }

    /** First non-blank line, with leading '#', '/', whitespace stripped and trimmed; max 80 chars; "" if none. */
    val title: String by lazy {
        contentLines.firstOrNull()?.take(TITLE_MAX)?.trimEnd().orEmpty()
    }

    /** The next up-to-3 non-blank lines after the title line, each trimmed (leading '#'/'//' stripped), joined with "  ·  ", max 160 chars. */
    val preview: String by lazy {
        contentLines.drop(1).take(PREVIEW_LINES).joinToString(SEPARATOR).take(PREVIEW_MAX).trimEnd()
    }

    val isBlank: Boolean get() = body.isBlank()

    private companion object {
        const val TITLE_MAX = 80
        const val PREVIEW_MAX = 160
        const val PREVIEW_LINES = 3
        const val SEPARATOR = "  ·  "

        fun stripMarkers(line: String): String =
            line.trimStart { it == '#' || it == '/' || it.isWhitespace() }.trim()
    }
}
