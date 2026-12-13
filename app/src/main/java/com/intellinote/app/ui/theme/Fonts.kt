package com.intellinote.app.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.intellinote.app.R
import com.intellinote.app.settings.NoteFont

/** One selectable note typeface: family + optional style variant. All Geist, all bundled. */
data class NoteTypeface(val font: NoteFont, val style: String, val label: String, val family: FontFamily)

object NoteFonts {
    private fun single(res: Int) = FontFamily(Font(res, FontWeight.Normal), Font(res, FontWeight.Medium), Font(res, FontWeight.SemiBold))

    /** Style variants per family (first is the default). */
    val styles: Map<NoteFont, List<NoteTypeface>> = mapOf(
        NoteFont.SANS to listOf(NoteTypeface(NoteFont.SANS, "regular", "Sans", GeistSans)),
        NoteFont.SERIF to listOf(
            NoteTypeface(NoteFont.SERIF, "regular", "Regular", single(R.font.geist_serif_regular)),
            NoteTypeface(NoteFont.SERIF, "heart", "Heart", single(R.font.geist_serif_heart)),
            NoteTypeface(NoteFont.SERIF, "square", "Square", single(R.font.geist_serif_square)),
            NoteTypeface(NoteFont.SERIF, "triangle", "Triangle", single(R.font.geist_serif_triangle)),
        ),
        NoteFont.MONO to listOf(NoteTypeface(NoteFont.MONO, "regular", "Mono", GeistMono)),
        NoteFont.PIXEL to listOf(
            NoteTypeface(NoteFont.PIXEL, "square", "Square", single(R.font.geist_pixel_square)),
            NoteTypeface(NoteFont.PIXEL, "circle", "Circle", single(R.font.geist_pixel_circle)),
            NoteTypeface(NoteFont.PIXEL, "grid", "Grid", single(R.font.geist_pixel_grid)),
            NoteTypeface(NoteFont.PIXEL, "line", "Line", single(R.font.geist_pixel_line)),
            NoteTypeface(NoteFont.PIXEL, "triangle", "Triangle", single(R.font.geist_pixel_triangle)),
        ),
    )

    fun resolve(font: NoteFont, style: String): NoteTypeface {
        val list = styles.getValue(font)
        return list.firstOrNull { it.style == style } ?: list.first()
    }
}
