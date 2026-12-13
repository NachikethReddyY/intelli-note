package com.intellinote.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.intellinote.app.R

/** Geist Sans — UI typeface (OFL, Vercel). Set on Apple's type scale for an HIG feel. */
val GeistSans: FontFamily = FontFamily(
    Font(R.font.geist_sans_regular, FontWeight.Normal),
    Font(R.font.geist_sans_medium, FontWeight.Medium),
    Font(R.font.geist_sans_semibold, FontWeight.SemiBold),
    Font(R.font.geist_sans_bold, FontWeight.Bold),
)

val GeistMono: FontFamily = FontFamily(
    Font(R.font.geist_mono_regular, FontWeight.Normal),
    Font(R.font.geist_mono_medium, FontWeight.Medium),
    Font(R.font.geist_mono_semibold, FontWeight.SemiBold),
)

/** Geist Serif — headings: large titles, section headers, `# headings` in notes. Single weight. */
val GeistSerif: FontFamily = FontFamily(Font(R.font.geist_serif_regular, FontWeight.Normal))

/** Geist Pixel — display: brand marks, the big result readout, empty-state titles. */
val GeistPixel: FontFamily = FontFamily(Font(R.font.geist_pixel_square, FontWeight.Normal))

private val NoTrim = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

private fun ios(size: Float, lineHeight: Float, weight: FontWeight, tracking: Float, family: FontFamily = GeistSans) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp,
    lineHeightStyle = NoTrim,
)

/** Apple's Dynamic Type scale at the default (Large) size. */
object IosType {
    // Titles are set in Geist Serif, bold. Geist Serif ships a single weight, so the bold is
    // synthesised by the platform (FontSynthesis.Weight) — at title sizes it holds up well.
    val largeTitle = ios(36f, 43f, FontWeight.Bold, -0.6f, GeistSerif)
    val title1 = ios(30f, 36f, FontWeight.Bold, -0.5f, GeistSerif)
    val title2 = ios(24f, 30f, FontWeight.Bold, -0.3f, GeistSerif)
    val title3 = ios(21f, 26f, FontWeight.Bold, -0.2f, GeistSerif)
    val headline = ios(17f, 22f, FontWeight.SemiBold, -0.25f)
    val body = ios(17f, 22f, FontWeight.Normal, -0.25f)
    val callout = ios(16f, 21f, FontWeight.Normal, -0.2f)
    val subheadline = ios(15f, 20f, FontWeight.Normal, -0.15f)
    val footnote = ios(13f, 18f, FontWeight.Normal, 0f)
    val caption1 = ios(12f, 16f, FontWeight.Normal, 0f)
    val caption2 = ios(11f, 13f, FontWeight.Normal, 0.06f)
}

/**
 * Type roles beyond Apple's scale — how the four Geist families divide the work:
 *  Sans = interface · Serif = headings · Mono = calculations & code · Pixel = display.
 */
object Typo {
    /** Pixel display, e.g. the live result readout. */
    val display = TextStyle(fontFamily = GeistPixel, fontSize = 24.sp, lineHeight = 28.sp, lineHeightStyle = NoTrim)
    /** Small pixel label: brand eyebrow, counters. */
    val eyebrow = TextStyle(fontFamily = GeistPixel, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp, lineHeightStyle = NoTrim)
    /** Mono for numbers & expressions. */
    val code = TextStyle(fontFamily = GeistMono, fontSize = 15.sp, lineHeight = 20.sp, fontFeatureSettings = "tnum", lineHeightStyle = NoTrim)
    val codeSmall = TextStyle(fontFamily = GeistMono, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = "tnum", lineHeightStyle = NoTrim)
}

/** Material slots mapped onto the iOS scale so stock components inherit it. */
val AppTypography = Typography(
    displayLarge = IosType.largeTitle,
    displayMedium = IosType.largeTitle,
    displaySmall = IosType.title1,
    headlineLarge = IosType.largeTitle,
    headlineMedium = IosType.title1,
    headlineSmall = IosType.title2,
    titleLarge = IosType.title3,
    titleMedium = IosType.headline,
    titleSmall = IosType.subheadline.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = IosType.body,
    bodyMedium = IosType.subheadline,
    bodySmall = IosType.footnote,
    labelLarge = IosType.body,
    labelMedium = IosType.footnote,
    labelSmall = IosType.caption1,
)

/** Note body: Notes-style body text with roomy, fixed line height so results align. */
val EditorTextStyle = IosType.body.copy(lineHeight = 28.sp)

/** Results are code-like: Geist Mono on the editor's line metrics so they share its baseline. */
val ResultTextStyle = EditorTextStyle.copy(fontFamily = GeistMono, fontSize = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.2).sp, fontFeatureSettings = "tnum")

/** Side-column totals: Geist Pixel, a step larger than the body so each total reads as a readout. */
val ResultPixelStyle = EditorTextStyle.copy(fontFamily = GeistPixel, fontSize = 17.sp, letterSpacing = 0.sp)
