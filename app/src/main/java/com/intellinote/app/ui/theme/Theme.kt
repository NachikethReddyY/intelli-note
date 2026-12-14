package com.intellinote.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.intellinote.app.settings.ThemeMode

/** iOS uses continuous ~10–13pt corners for cells, 8–9 for controls. */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

private fun materialScheme(c: ExtendedColors) = if (c.dark) {
    darkColorScheme(
        primary = c.tint, onPrimary = c.label, secondary = c.tint, tertiary = c.orange,
        background = c.groupedBackground, onBackground = c.label,
        surface = c.cell, onSurface = c.label, surfaceVariant = c.elevated, onSurfaceVariant = c.secondaryLabel,
        surfaceContainer = c.elevated, surfaceContainerHigh = c.elevated, surfaceContainerHighest = c.elevated,
        surfaceContainerLow = c.cell, surfaceContainerLowest = c.background,
        outline = c.separator, outlineVariant = c.separator, error = c.red,
        inverseSurface = c.label, inverseOnSurface = c.background,
    )
} else {
    lightColorScheme(
        primary = c.tint, onPrimary = c.background, secondary = c.tint, tertiary = c.orange,
        background = c.groupedBackground, onBackground = c.label,
        surface = c.cell, onSurface = c.label, surfaceVariant = c.groupedBackground, onSurfaceVariant = c.secondaryLabel,
        surfaceContainer = c.elevated, surfaceContainerHigh = c.elevated, surfaceContainerHighest = c.elevated,
        surfaceContainerLow = c.cell, surfaceContainerLowest = c.background,
        outline = c.separator, outlineVariant = c.separator, error = c.red,
        inverseSurface = c.label, inverseOnSurface = c.background,
    )
}

/**
 * @param dynamicColor kept for settings compatibility; HIG apps use a fixed tint, so it only
 * swaps the tint to the system accent on Android 12+.
 */
@Composable
fun IntelliNoteTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    var palette = if (dark) DarkPalette else LightPalette
    if (dynamicColor && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        val ctx = LocalView.current.context
        val accent = androidx.compose.ui.graphics.Color(
            ctx.getColor(if (dark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600),
        )
        palette = palette.copy(
            tint = accent,
            yellow = androidx.compose.ui.graphics.Color(ctx.getColor(android.R.color.system_accent1_200)),
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(LocalExtendedColors provides palette) {
        MaterialTheme(
            colorScheme = materialScheme(palette),
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

object IntelliNoteTheme {
    val colors: ExtendedColors
        @Composable @ReadOnlyComposable
        get() = LocalExtendedColors.current
}
