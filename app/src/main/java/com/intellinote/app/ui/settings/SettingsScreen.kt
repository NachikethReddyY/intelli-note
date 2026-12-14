package com.intellinote.app.ui.settings

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intellinote.app.BuildConfig
import com.intellinote.app.rates.RatesState
import com.intellinote.app.settings.NoteFont
import com.intellinote.app.settings.ThemeMode
import com.intellinote.app.ui.common.relativeTime
import androidx.compose.material3.Icon
import com.intellinote.app.ui.components.Hairline
import com.intellinote.app.ui.components.Ios
import com.intellinote.app.ui.components.IosInsetGroup
import com.intellinote.app.ui.components.IosLargeTitle
import com.intellinote.app.ui.components.IosPressable
import com.intellinote.app.ui.components.IosRow
import com.intellinote.app.ui.components.IosSectionHeader
import com.intellinote.app.ui.components.IosSegmentedControl
import com.intellinote.app.ui.components.ProvideGlass
import com.intellinote.app.ui.components.ScrollEdgeFade
import com.intellinote.app.ui.components.UpdateButton
import com.intellinote.app.ui.components.glass
import com.intellinote.app.ui.components.glassBlur
import com.intellinote.app.ui.components.glassSource
import com.intellinote.app.ui.components.updateStatusLine
import com.intellinote.app.ui.theme.GeistMono
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import com.intellinote.app.ui.theme.NoteFonts
import com.intellinote.app.update.UpdateState
import java.math.BigDecimal
import java.math.RoundingMode

private const val MIN_DECIMAL_PLACES = 0
private const val MAX_DECIMAL_PLACES = 10

private val TileShape = RoundedCornerShape(16.dp)
private val StepperShape = RoundedCornerShape(24.dp)

private val SyntaxExamples = listOf(
    "12 × 4 =" to "Inline result",
    "William + $20/6" to "Split expense",
    "20% of 50" to "Percentages",
    "5 km in miles" to "Units",
    "\$30 in EUR" to "Currency",
    "today + 2 weeks" to "Dates",
    "time in Tokyo" to "Time zones",
    "x = 4" to "Variables",
    "sum · avg · prev" to "Totals",
    "# Title" to "Headings",
    "// note" to "Comments",
)

private val FontChoices = listOf(
    NoteFont.SANS to "Sans",
    NoteFont.SERIF to "Serif",
    NoteFont.MONO to "Mono",
    NoteFont.PIXEL to "Pixel",
)

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val colors = IntelliNoteTheme.colors
    val urls = androidx.compose.ui.platform.LocalUriHandler.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val rates by viewModel.rates.collectAsStateWithLifecycle()
    val update by viewModel.update.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val thresholdPx = with(density) { 40.dp.toPx() }
    // The large title is item 0; the inline title fades in once it has scrolled away.
    val showBarTitle by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > thresholdPx }
    }
    val titleAlpha by animateFloatAsState(if (showBarTitle) 1f else 0f, tween(160), label = "title")
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    ProvideGlass {
        Box(Modifier.fillMaxSize()) {
            // Scrolling content: the glass controls above refract it.
            Box(Modifier.fillMaxSize().glassSource().background(colors.groupedBackground)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = statusTop + 58.dp, bottom = navBottom + 32.dp),
                ) {
                    item { IosLargeTitle("Settings") }

                    // Appearance
                    item { IosSectionHeader("Appearance") }
                    item {
                        AppearanceGroup(
                            themeMode = settings.themeMode,
                            onThemeMode = viewModel::setThemeMode,
                            dynamicColor = settings.dynamicColor,
                            onDynamicColor = viewModel::setDynamicColor,
                        )
                    }

                    // Note Font
                    item { IosSectionHeader("Note font") }
                    item {
                        NoteFontGroup(
                            font = settings.noteFont,
                            style = settings.noteFontStyle,
                            onSelect = viewModel::setNoteFont,
                        )
                    }

                    // Calculations
                    item { IosSectionHeader("Calculations") }
                    item {
                        IosInsetGroup {
                            IosRow(
                                title = "Decimal places",
                                value = settings.decimalPlaces.toString(),
                                trailing = {
                                    DecimalStepper(
                                        places = settings.decimalPlaces,
                                        onChange = viewModel::setDecimalPlaces,
                                    )
                                },
                            )
                            IosRow(
                                title = "Example",
                                trailing = {
                                    Text(
                                        text = "1 ÷ 3 = ${exampleFraction(settings.decimalPlaces)}",
                                        style = IosType.subheadline.copy(fontFamily = GeistMono),
                                        color = colors.secondaryLabel,
                                    )
                                },
                            )
                            IosRow(
                                title = "Thousands separator",
                                subtitle = if (settings.thousandsSeparator) "1,234,567" else "1234567",
                                showSeparator = false,
                                onClick = { viewModel.setThousandsSeparator(!settings.thousandsSeparator) },
                                checked = settings.thousandsSeparator,
                            )
                        }
                    }

                    // Currency
                    item { IosSectionHeader("Currency") }
                    item {
                        IosInsetGroup {
                            IosRow(
                                title = "Automatic updates",
                                onClick = { viewModel.setAutoUpdateRates(!settings.autoUpdateRates) },
                                checked = settings.autoUpdateRates,
                            )
                            IosRow(
                                title = "Exchange rates",
                                subtitle = ratesValue(rates.updatedAtMillis),
                                showSeparator = false,
                                trailing = {
                                    RatesAction(
                                        refreshing = rates.refreshing,
                                        onRefresh = viewModel::refreshRates,
                                    )
                                },
                            )
                        }
                    }
                    item { RatesFooter(rates) }

                    // Syntax
                    item { IosSectionHeader("Syntax") }
                    item {
                        IosInsetGroup {
                            SyntaxExamples.forEachIndexed { index, (code, description) ->
                                SyntaxRow(
                                    code = code,
                                    description = description,
                                    showSeparator = index < SyntaxExamples.lastIndex,
                                )
                            }
                        }
                    }

                    if (BuildConfig.GITHUB_UPDATES) {
                        // Software Update
                        item { IosSectionHeader("Software update") }
                        item {
                            UpdateGroup(
                                update = update,
                                installedVersion = viewModel.installedVersion,
                                autoCheck = settings.autoCheckUpdates,
                                onAutoCheck = viewModel::setAutoCheckUpdates,
                                onCheck = viewModel::checkForUpdates,
                                onUpdate = viewModel::installUpdate,
                            )
                        }
                        item {
                            Text(
                                text = update.error ?: "New versions come from the app's GitHub releases. Android asks you to confirm each update.",
                                style = IosType.footnote,
                                color = if (update.error != null) colors.red else colors.secondaryLabel,
                                modifier = Modifier.padding(start = Ios.Margin * 2, end = Ios.Margin * 2, top = 7.dp),
                            )
                        }
                    }

                    // About
                    item { IosSectionHeader("About") }
                    item {
                        IosInsetGroup {
                            IosRow(
                                title = "Version",
                                trailing = { Text(BuildConfig.VERSION_NAME, style = com.intellinote.app.ui.theme.Typo.code, color = colors.secondaryLabel) },
                            )
                            IosRow(title = "Privacy policy", showChevron = true, onClick = {
                                urls.openUri("https://nachikethreddyy.github.io/intelli-note/privacy/")
                            })
                            IosRow(title = "Inspired by", value = "Numi")
                            IosRow(title = "Fonts", value = "Geist · OFL 1.1", showSeparator = false)
                        }
                    }
                }
            }

            // Top edge: content dissolves under the floating controls.
            if (listState.canScrollBackward) {
                Box(Modifier.fillMaxWidth().height(statusTop + 60.dp).glassBlur().background(colors.background.copy(alpha = .96f)))
                ScrollEdgeFade(top = true, height = statusTop + 104.dp)
            }

            // Floating glass controls: back chevron, and the inline title once the large title is gone.
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = statusTop)
                    .height(60.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    Modifier.align(Alignment.CenterStart).height(48.dp).glass()
                        .clickable(role = Role.Button, onClick = onBack).padding(start = 13.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, "Back", Modifier.size(18.dp), tint = colors.tint)
                    Text("Notes", color = colors.tint, style = IosType.headline)
                }
                Text(
                    "Settings",
                    style = IosType.title3.copy(fontFamily = com.intellinote.app.ui.theme.GeistSerif),
                    color = colors.label,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.Center).alpha(titleAlpha),
                )
            }
        }
    }
}


// region Appearance

@Composable
private fun AppearanceGroup(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColor: (Boolean) -> Unit,
) {
    val modes = ThemeMode.entries
    val showAccent = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    IosInsetGroup {
        Box(Modifier.fillMaxWidth().padding(horizontal = Ios.Margin, vertical = 12.dp)) {
            IosSegmentedControl(
                options = modes.map { it.label() },
                selectedIndex = modes.indexOf(themeMode),
                onSelect = { onThemeMode(modes[it]) },
            )
        }
        if (showAccent) {
            Hairline(inset = Ios.Margin)
            IosRow(
                title = "System accent",
                showSeparator = false,
                onClick = { onDynamicColor(!dynamicColor) },
                checked = dynamicColor,
            )
        }
    }
}

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.SYSTEM -> "System"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

// endregion

// region Note font

@Composable
private fun NoteFontGroup(
    font: NoteFont,
    style: String,
    onSelect: (NoteFont, String) -> Unit,
) {
    val colors = IntelliNoteTheme.colors
    val chosen = NoteFonts.resolve(font, style)
    val variants = NoteFonts.styles.getValue(font)
    IosInsetGroup {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Ios.Margin, vertical = 12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontChoices.forEach { (choice, label) ->
                    val selected = choice == font
                    FontTile(
                        label = label,
                        family = if (selected) chosen.family else NoteFonts.styles.getValue(choice).first().family,
                        selected = selected,
                        onClick = { if (!selected) onSelect(choice, "") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (variants.size > 1) {
                Spacer(Modifier.height(12.dp))
                IosSegmentedControl(
                    options = variants.map { it.label },
                    selectedIndex = variants.indexOfFirst { it.style == chosen.style },
                    onSelect = { onSelect(font, variants[it].style) },
                )
            }
        }
        Hairline(inset = Ios.Margin)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Ios.RowHeight)
                .padding(horizontal = Ios.Margin, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Coffee: 4.50 × 2",
                style = IosType.body.copy(fontFamily = chosen.family),
                color = colors.label,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "9",
                style = com.intellinote.app.ui.theme.ResultTextStyle,
                color = colors.tint,
            )
        }
    }
}

@Composable
private fun FontTile(
    label: String,
    family: FontFamily,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IntelliNoteTheme.colors
    Column(
        modifier
            .heightIn(min = 86.dp)
            .clip(TileShape)
            .background(if (selected) colors.tint.copy(alpha = .08f) else colors.fill.copy(alpha = .07f))
            .border(1.5.dp, if (selected) colors.tint else Color.Transparent, TileShape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Aa",
            style = IosType.title1.copy(fontFamily = family, fontWeight = FontWeight.Medium),
            color = colors.label,
        )
        Text(text = label, style = IosType.caption1, color = if (selected) colors.tint else colors.secondaryLabel)
    }
}

// endregion

// region Calculations

@Composable
private fun DecimalStepper(places: Int, onChange: (Int) -> Unit) {
    val colors = IntelliNoteTheme.colors
    Row(
        Modifier
            .size(width = 100.dp, height = 48.dp)
            .clip(StepperShape)
            .background(colors.fill),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepperSegment(
            glyph = "−",
            enabled = places > MIN_DECIMAL_PLACES,
            modifier = Modifier.weight(1f),
            onClick = { onChange(places - 1) },
        )
        Box(
            Modifier
                .width(Ios.Hairline)
                .fillMaxHeight()
                .background(colors.separator),
        )
        StepperSegment(
            glyph = "+",
            enabled = places < MAX_DECIMAL_PLACES,
            modifier = Modifier.weight(1f),
            onClick = { onChange(places + 1) },
        )
    }
}

@Composable
private fun StepperSegment(
    glyph: String,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = IntelliNoteTheme.colors
    Box(
        modifier
            .fillMaxHeight()
            .semantics { contentDescription = if (glyph == "+") "Increase decimal places" else "Decrease decimal places" }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .alpha(if (enabled) 1f else 0.35f),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            style = IosType.title3.copy(fontWeight = FontWeight.Medium),
            color = colors.tint,
        )
    }
}

private fun exampleFraction(places: Int): String =
    BigDecimal.ONE.divide(BigDecimal(3), places, RoundingMode.HALF_UP).toPlainString()

// endregion

// region Currency

@Composable
private fun RatesAction(refreshing: Boolean, onRefresh: () -> Unit) {
    val colors = IntelliNoteTheme.colors
    if (refreshing) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            color = colors.secondaryLabel,
            strokeWidth = 2.dp,
        )
    } else {
        IosPressable(onClick = onRefresh, contentDescription = "Refresh exchange rates") {
            Text(text = "Refresh", style = IosType.body, color = colors.tint)
        }
    }
}

@Composable
private fun RatesFooter(rates: RatesState) {
    val colors = IntelliNoteTheme.colors
    val error = rates.error
    Text(
        text = error ?: "Rates from open.er-api.com. Conversions use built-in rates when offline.",
        style = IosType.footnote,
        color = if (error != null) colors.red else colors.secondaryLabel,
        modifier = Modifier.padding(start = Ios.Margin * 2, end = Ios.Margin * 2, top = 7.dp),
    )
}

private fun ratesValue(updatedAtMillis: Long?): String {
    if (updatedAtMillis == null) return "Built-in"
    val relative = relativeTime(updatedAtMillis)
    // Mid-sentence, "Just now" and "Yesterday" read better lowercased; dates stay as they are.
    val phrase = if (relative == "Just now" || relative == "Yesterday") relative.lowercase() else relative
    return "Updated $phrase"
}

// endregion

// region Syntax

@Composable
private fun SyntaxRow(code: String, description: String, showSeparator: Boolean) {
    val colors = IntelliNoteTheme.colors
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Ios.RowHeight)
                .padding(horizontal = Ios.Margin, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = code,
                style = IosType.subheadline.copy(fontFamily = GeistMono),
                color = colors.label,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Text(text = description, style = IosType.body, color = colors.secondaryLabel, maxLines = 1)
        }
        if (showSeparator) {
            Hairline(Modifier.align(Alignment.BottomStart), inset = Ios.Margin)
        }
    }
}

// endregion


// region Software Update

@Composable
private fun UpdateGroup(
    update: UpdateState,
    installedVersion: String,
    autoCheck: Boolean,
    onAutoCheck: (Boolean) -> Unit,
    onCheck: () -> Unit,
    onUpdate: () -> Unit,
) {
    val colors = IntelliNoteTheme.colors
    IosInsetGroup {
        IosRow(
            title = "Check automatically",
            onClick = { onAutoCheck(!autoCheck) },
            checked = autoCheck,
        )
        val available = update.available
        if (available != null) {
            IosRow(
                title = "Inteli Note ${available.version}",
                subtitle = updateStatusLine(update).takeIf { update.progress != null || update.downloaded != null }
                    ?: "Installed: $installedVersion",
                showSeparator = false,
                trailing = { UpdateButton(update, onUpdate) },
            )
        } else {
            IosRow(
                title = "Installed version",
                subtitle = when {
                    update.checking -> "Checking for updates…"
                    update.upToDate -> "Inteli Note is up to date"
                    else -> update.lastCheckedMillis?.let { "Last checked ${relativeTime(it).let { r -> if (r == "Just now" || r == "Yesterday") r.lowercase() else r }}" }
                },
                showSeparator = false,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(installedVersion, style = com.intellinote.app.ui.theme.Typo.code, color = colors.secondaryLabel)
                        Spacer(Modifier.width(12.dp))
                        if (update.checking) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = colors.secondaryLabel, strokeWidth = 2.dp)
                        } else {
                            IosPressable(onClick = onCheck, contentDescription = "Check for updates") {
                                Text("Check", style = IosType.body, color = colors.tint)
                            }
                        }
                    }
                },
            )
        }
    }
}

// endregion
