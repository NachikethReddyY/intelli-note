package com.intellinote.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic colours modelled on Apple's Human Interface Guidelines (UIKit dynamic system colours).
 * Always use these roles, never raw hex values, so light and dark stay correct.
 */
@Immutable
data class ExtendedColors(
    /** Plain screens (the editor): systemBackground. */
    val background: Color,
    /** Grouped screens (lists, settings): systemGroupedBackground. */
    val groupedBackground: Color,
    /** Cells inside grouped lists: secondarySystemGroupedBackground. */
    val cell: Color,
    /** Raised elements on a cell, menus: tertiarySystemGroupedBackground. */
    val elevated: Color,
    /** Bars (nav bar, toolbar) — translucent material. */
    val bar: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val quaternaryLabel: Color,
    /** Hairline separators. */
    val separator: Color,
    /** Search fields, segmented control track: tertiarySystemFill. */
    val fill: Color,
    /** Selected segment thumb. */
    val fillSelected: Color,
    /** App tint (systemBlue): buttons, links, calculation results. */
    val tint: Color,
    val red: Color,
    val orange: Color,
    val yellow: Color,
    val green: Color,
    val gray: Color,
    /** Keyboard accessory bar background and keys. */
    val keyboard: Color,
    val key: Color,
    val dark: Boolean,
    /** Code-style colours for the note editor (numbers, units, variables, …). */
    val syntax: SyntaxPalette,
) {
    // Roles used by the editor
    val result: Color get() = tint
    val header: Color get() = label
    val comment: Color get() = secondaryLabel
}

/** Syntax colours for calculation lines, modelled on the system colours above. */
@Immutable
data class SyntaxPalette(
    val number: Color,
    val operator: Color,
    val variable: Color,
    val unit: Color,
    val function: Color,
    val keyword: Color,
    val total: Color,
    val constant: Color,
    val error: Color,
    /** The answer shown after a trailing "=", e.g. `2+2=` → 4. */
    val answer: Color,
)

internal val LightSyntax = SyntaxPalette(
    number = Color(0xFFFF9500),
    operator = Color(0xFFAF52DE),
    variable = Color(0xFF1C9CB0),
    unit = Color(0xFF248A3D),
    function = Color(0xFF5856D6),
    keyword = Color(0xFFD70F4B),
    total = Color(0xFFD70F4B),
    constant = Color(0xFF9A6B2F),
    error = Color(0xFFFF3B30),
    answer = Color(0xFFC79100),
)

internal val DarkSyntax = SyntaxPalette(
    number = Color(0xFFFF9F0A),
    operator = Color(0xFFBF5AF2),
    variable = Color(0xFF40C8E0),
    unit = Color(0xFF30D158),
    function = Color(0xFF7D7AFF),
    keyword = Color(0xFFFF375F),
    total = Color(0xFFFF375F),
    constant = Color(0xFFD4A574),
    error = Color(0xFFFF453A),
    answer = Color(0xFFFFD60A),
)

internal val LightPalette = ExtendedColors(
    background = Color(0xFFFFFFFF),
    groupedBackground = Color(0xFFF2F2F7),
    cell = Color(0xFFFFFFFF),
    elevated = Color(0xFFFFFFFF),
    bar = Color(0xF0F9F9F9),
    label = Color(0xFF000000),
    secondaryLabel = Color(0x993C3C43),
    tertiaryLabel = Color(0x4D3C3C43),
    quaternaryLabel = Color(0x2E3C3C43),
    separator = Color(0x4A3C3C43),
    fill = Color(0x1F767680),
    fillSelected = Color(0xFFFFFFFF),
    tint = Color(0xFF007AFF),
    red = Color(0xFFFF3B30),
    orange = Color(0xFFFF9500),
    yellow = Color(0xFFFFCC00),
    green = Color(0xFF34C759),
    gray = Color(0xFF8E8E93),
    keyboard = Color(0xFFD1D3D9),
    key = Color(0xFFFFFFFF),
    dark = false,
    syntax = LightSyntax,
)

internal val DarkPalette = ExtendedColors(
    background = Color(0xFF000000),
    groupedBackground = Color(0xFF000000),
    cell = Color(0xFF1C1C1E),
    elevated = Color(0xFF2C2C2E),
    bar = Color(0xF01C1C1E),
    label = Color(0xFFFFFFFF),
    secondaryLabel = Color(0x99EBEBF5),
    tertiaryLabel = Color(0x4DEBEBF5),
    quaternaryLabel = Color(0x29EBEBF5),
    separator = Color(0xA6545458),
    fill = Color(0x3D767680),
    fillSelected = Color(0xFF636366),
    tint = Color(0xFF0A84FF),
    red = Color(0xFFFF453A),
    orange = Color(0xFFFF9F0A),
    yellow = Color(0xFFFFD60A),
    green = Color(0xFF30D158),
    gray = Color(0xFF8E8E93),
    keyboard = Color(0xFF2B2B2D),
    key = Color(0xFF4A4A4D),
    dark = true,
    syntax = DarkSyntax,
)

val LocalExtendedColors: ProvidableCompositionLocal<ExtendedColors> = staticCompositionLocalOf { LightPalette }
