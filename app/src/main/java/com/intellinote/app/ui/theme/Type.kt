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

private val NoTrim = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

private fun ios(size: Float, lineHeight: Float, weight: FontWeight, tracking: Float) = TextStyle(
    fontFamily = GeistSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp,
    lineHeightStyle = NoTrim,
)

/** Apple's Dynamic Type scale at the default (Large) size. */
object IosType {
    val largeTitle = ios(34f, 41f, FontWeight.Bold, -0.8f)
    val title1 = ios(28f, 34f, FontWeight.Bold, -0.6f)
    val title2 = ios(22f, 28f, FontWeight.Bold, -0.35f)
    val title3 = ios(20f, 25f, FontWeight.SemiBold, -0.35f)
    val headline = ios(17f, 22f, FontWeight.SemiBold, -0.25f)
    val body = ios(17f, 22f, FontWeight.Normal, -0.25f)
    val callout = ios(16f, 21f, FontWeight.Normal, -0.2f)
    val subheadline = ios(15f, 20f, FontWeight.Normal, -0.15f)
    val footnote = ios(13f, 18f, FontWeight.Normal, 0f)
    val caption1 = ios(12f, 16f, FontWeight.Normal, 0f)
    val caption2 = ios(11f, 13f, FontWeight.Normal, 0.06f)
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

/** Results: same metrics as the editor, medium weight, tabular figures. */
val ResultTextStyle = EditorTextStyle.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
