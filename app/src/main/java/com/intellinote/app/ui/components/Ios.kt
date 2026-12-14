package com.intellinote.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType

// ---------------------------------------------------------------------------------------------
// Layout constants (HIG): 16pt margins, 44pt minimum hit targets, hairline separators.

object Ios {
    val Margin = 16.dp
    val RowHeight = 48.dp
    val NavBarHeight = 44.dp
    val CellRadius = 22.dp
    val Hairline = 0.5.dp
}

/** A hairline separator. [inset] is the leading inset (16 for text rows, 60 with an icon). */
@Composable
fun Hairline(modifier: Modifier = Modifier, inset: Dp = 0.dp) {
    HorizontalDivider(
        modifier = modifier.padding(start = inset),
        thickness = Ios.Hairline,
        color = IntelliNoteTheme.colors.separator,
    )
}

// ---------------------------------------------------------------------------------------------
// Navigation bar

/**
 * Inline navigation bar. Shows [title] centred (fades in once the large title has scrolled away,
 * controlled by [titleVisible]) and a hairline + bar material once content scrolls beneath it.
 */
@Composable
fun IosNavBar(
    modifier: Modifier = Modifier,
    title: String = "",
    titleVisible: Boolean = true,
    scrolled: Boolean = false,
    background: Color = IntelliNoteTheme.colors.groupedBackground,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = IntelliNoteTheme.colors
    val barColor by animateColorAsState(if (scrolled) c.bar else background, tween(180), label = "bar")
    val titleAlpha by animateFloatAsState(if (titleVisible) 1f else 0f, tween(160), label = "title")
    Column(modifier.background(barColor).windowInsetsPadding(WindowInsets.statusBars)) {
        Box(Modifier.fillMaxWidth().height(Ios.NavBarHeight)) {
            Row(
                Modifier.align(Alignment.CenterStart).padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = leading,
            )
            Text(
                title,
                style = IosType.headline,
                color = c.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 96.dp).alpha(titleAlpha),
            )
            Row(
                Modifier.align(Alignment.CenterEnd).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = trailing,
            )
        }
        Hairline(Modifier.alpha(if (scrolled) 1f else 0f))
    }
}

/** 34pt bold large title, placed as the first item of a scrolling list. */
@Composable
fun IosLargeTitle(text: String, modifier: Modifier = Modifier, eyebrow: String? = null) {
    Column(modifier.padding(start = Ios.Margin, end = Ios.Margin, top = 2.dp, bottom = 8.dp)) {
        if (eyebrow != null) {
            Text(eyebrow.uppercase(), style = com.intellinote.app.ui.theme.Typo.eyebrow, color = IntelliNoteTheme.colors.tint)
            Spacer(Modifier.height(6.dp))
        }
        Text(text, style = IosType.largeTitle, color = IntelliNoteTheme.colors.label)
    }
}

/** "‹ Notes" back button in the tint colour. */
@Composable
fun IosBackButton(label: String, onClick: () -> Unit) {
    val c = IntelliNoteTheme.colors
    IosPressable(onClick = onClick, contentDescription = "Back") {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, null, tint = c.tint, modifier = Modifier.size(22.dp).offset(x = 4.dp))
            Text(label, style = IosType.body, color = c.tint)
        }
    }
}

/** Text button in the tint colour ("Done", "Cancel", "Edit"). */
@Composable
fun IosTextButton(text: String, onClick: () -> Unit, bold: Boolean = false, color: Color = IntelliNoteTheme.colors.tint, enabled: Boolean = true) {
    IosPressable(onClick = onClick, enabled = enabled) {
        Text(
            text,
            style = if (bold) IosType.headline else IosType.body,
            color = if (enabled) color else IntelliNoteTheme.colors.tertiaryLabel,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

/** Icon button in the tint colour with a 44pt target. */
@Composable
fun IosIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, tint: Color = IntelliNoteTheme.colors.tint) {
    IosPressable(onClick = onClick, contentDescription = contentDescription) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(24.dp))
    }
}

/** iOS buttons dim while pressed instead of showing a ripple. */
@Composable
fun IosPressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier
            .heightIn(min = Ios.RowHeight)
            .padding(horizontal = 2.dp)
            .clickable(source, indication = null, enabled = enabled, onClickLabel = contentDescription, onClick = onClick)
            .alpha(if (pressed) 0.35f else 1f)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

// ---------------------------------------------------------------------------------------------
// Bottom toolbar

@Composable
fun IosToolbar(
    modifier: Modifier = Modifier,
    leading: @Composable RowScope.() -> Unit = {},
    center: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = IntelliNoteTheme.colors
    Column(modifier.background(c.bar).windowInsetsPadding(WindowInsets.navigationBars)) {
        Hairline()
        Box(Modifier.fillMaxWidth().height(Ios.NavBarHeight)) {
            Row(Modifier.align(Alignment.CenterStart).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically, content = leading)
            Box(Modifier.align(Alignment.Center)) { center() }
            Row(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Search

/** UISearchBar: filled rounded field with a "Cancel" button that appears while focused. */
@Composable
fun IosSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val c = IntelliNoteTheme.colors
    val focusManager = LocalFocusManager.current
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Row(modifier.padding(horizontal = Ios.Margin), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .height(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.fill)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = c.secondaryLabel, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text(placeholder, style = IosType.body, color = c.secondaryLabel, maxLines = 1)
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = IosType.body.copy(color = c.label),
                    cursorBrush = SolidColor(c.tint),
                    interactionSource = source,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    Icons.Rounded.Cancel,
                    contentDescription = "Clear",
                    tint = c.tertiaryLabel,
                    modifier = Modifier.size(18.dp).clip(CircleShape).clickable { onQueryChange("") },
                )
            }
        }
        AnimatedVisibility(
            visible = focused || query.isNotEmpty(),
            enter = expandHorizontally() + fadeIn(),
            exit = shrinkHorizontally() + fadeOut(),
        ) {
            Text(
                "Cancel",
                style = IosType.body,
                color = c.tint,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .clickable(remember { MutableInteractionSource() }, null) {
                        onQueryChange("")
                        focusManager.clearFocus()
                    },
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Inset grouped lists

/** Section header above an inset group (sentence case). */
@Composable
fun IosSectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = IosType.headline,
        color = IntelliNoteTheme.colors.label,
        modifier = modifier.semantics { heading() }.padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 9.dp),
    )
}

/** Large, bold section header used by Notes ("Pinned", "Today"). */
@Composable
fun IosProminentHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = IosType.title3,
        color = IntelliNoteTheme.colors.label,
        modifier = modifier.padding(start = Ios.Margin + 4.dp, end = Ios.Margin, top = 22.dp, bottom = 8.dp),
    )
}

@Composable
fun IosSectionFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = IosType.footnote,
        color = IntelliNoteTheme.colors.secondaryLabel,
        modifier = modifier.padding(start = Ios.Margin * 2, end = Ios.Margin * 2, top = 7.dp),
    )
}

/** Rounded container for rows (UITableView .insetGrouped). */
@Composable
fun IosInsetGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .padding(horizontal = Ios.Margin)
            .fillMaxWidth()
            .clip(RoundedCornerShape(Ios.CellRadius))
            .background(IntelliNoteTheme.colors.cell)
            .border(0.65.dp, IntelliNoteTheme.colors.label.copy(alpha = .075f), RoundedCornerShape(Ios.CellRadius)),
        content = content,
    )
}

/**
 * A settings-style row. Optional coloured rounded-square [icon] (like the Settings app),
 * [value] shown in secondary label, a [trailing] control, and a chevron when [showChevron].
 */
@Composable
fun IosRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconBackground: Color = IntelliNoteTheme.colors.tint,
    value: String? = null,
    titleColor: Color = IntelliNoteTheme.colors.label,
    showChevron: Boolean = false,
    showSeparator: Boolean = true,
    checked: Boolean? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = IntelliNoteTheme.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier
            .fillMaxWidth()
            .background(if (pressed && onClick != null) c.fill else Color.Transparent)
            .then(when {
                onClick == null -> Modifier
                checked != null -> Modifier.toggleable(
                    value = checked, interactionSource = source, indication = null,
                    role = androidx.compose.ui.semantics.Role.Switch, onValueChange = { onClick() },
                )
                else -> Modifier.clickable(source, null, onClick = onClick)
            }),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Ios.RowHeight).padding(start = Ios.Margin, end = Ios.Margin, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    Modifier.size(29.dp).clip(RoundedCornerShape(7.dp)).background(iconBackground),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, tint = c.background, modifier = Modifier.size(18.dp)) }
                Spacer(Modifier.width(15.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = IosType.body, color = titleColor)
                if (subtitle != null) Text(subtitle, style = IosType.footnote, color = c.secondaryLabel)
            }
            if (value != null) {
                Text(value, style = IosType.body, color = c.secondaryLabel, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
            }
            if (checked != null) {
                Spacer(Modifier.width(8.dp))
                IosSwitch(checked)
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp)); trailing()
            }
            if (showChevron) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = c.tertiaryLabel, modifier = Modifier.size(14.dp))
            }
        }
        if (showSeparator) {
            Hairline(Modifier.align(Alignment.BottomStart), inset = if (icon != null) 60.dp else Ios.Margin)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Controls

/** UISwitch: 51×31, accent track, white thumb. */
@Composable
private fun IosSwitch(checked: Boolean) {
    val c = IntelliNoteTheme.colors
    val track by animateColorAsState(if (checked) c.yellow else c.gray, tween(200), label = "track")
    val offset by animateDpAsState(if (checked) 22.dp else 2.dp, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow), label = "thumb")
    Box(
        Modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(track),
    ) {
        Box(
            Modifier
                .offset { androidx.compose.ui.unit.IntOffset(offset.roundToPx(), 2.dp.roundToPx()) }
                .size(27.dp)
                .shadow(3.dp, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

/** UISegmentedControl with a sliding thumb. */
@Composable
fun IosSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = IntelliNoteTheme.colors
    val measurer = rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val selectedStyle = IosType.footnote.copy(fontWeight = FontWeight.SemiBold)
    BoxWithConstraints(modifier.fillMaxWidth().selectableGroup()) {
        val fits = options.all {
            measurer.measure(it, selectedStyle, softWrap = false).size.width + with(density) { 8.dp.roundToPx() } <=
                (constraints.maxWidth - with(density) { 4.dp.roundToPx() }) / options.size
        }
        if (!fits) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                options.forEachIndexed { i, label ->
                    val selected = selectedIndex == i
                    Text(
                        if (selected) "✓  $label" else label,
                        style = IosType.callout,
                        color = if (selected) c.tint else c.label,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (selected) c.tint.copy(alpha = .1f) else Color.Transparent)
                            .selectable(selected, role = androidx.compose.ui.semantics.Role.RadioButton) { onSelect(i) }
                            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 13.dp),
                    )
                }
            }
            return@BoxWithConstraints
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(50)).background(c.fill).padding(2.dp),
        ) {
            val segment = maxWidth / options.size
            val x by animateDpAsState(segment * selectedIndex, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium), label = "seg")
            Box(
                Modifier
                    .offset { androidx.compose.ui.unit.IntOffset(x.roundToPx(), 0) }
                    .width(segment)
                    .fillMaxHeight()
                    .shadow(3.dp, RoundedCornerShape(percent = 50))
                    .background(c.yellow, RoundedCornerShape(percent = 50)),
            )
            Row(Modifier.fillMaxSize()) {
                options.forEachIndexed { i, label ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(selected = i == selectedIndex, role = androidx.compose.ui.semantics.Role.RadioButton) { onSelect(i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = IosType.footnote.copy(fontWeight = if (i == selectedIndex) FontWeight.SemiBold else FontWeight.Medium),
                            color = if (i == selectedIndex) Color.Black else c.label,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Menus

data class IosMenuItem(
    val title: String,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

/** Context-menu style popup: rounded, hairline-separated rows, icons on the trailing side. */
@Composable
fun IosMenu(expanded: Boolean, onDismiss: () -> Unit, items: List<IosMenuItem>) {
    val c = IntelliNoteTheme.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(14.dp),
        containerColor = c.elevated,
        shadowElevation = 16.dp,
        tonalElevation = 0.dp,
        modifier = Modifier.width(250.dp),
    ) {
        items.forEachIndexed { i, item ->
            val color = if (item.destructive) c.red else c.label
            DropdownMenuItem(
                text = { Text(item.title, style = IosType.body, color = color) },
                trailingIcon = item.icon?.let { { Icon(it, null, tint = color, modifier = Modifier.size(20.dp)) } },
                onClick = { onDismiss(); item.onClick() },
                contentPadding = PaddingValues(horizontal = 16.dp),
            )
            if (i < items.lastIndex) Hairline()
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Misc

/** Centred empty state (ContentUnavailableView). */
@Composable
fun IosEmptyState(title: String, message: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val c = IntelliNoteTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = c.secondaryLabel, modifier = Modifier.size(52.dp).padding(bottom = 6.dp))
        Text(title, style = IosType.title2, color = c.label, textAlign = TextAlign.Center)
        Text(message, style = IosType.subheadline, color = c.secondaryLabel, textAlign = TextAlign.Center)
    }
}

/** Bold + tinted occurrences of each search term (case-insensitive). */
fun highlight(text: String, query: String, color: Color): AnnotatedString {
    val terms = query.split(Regex("\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
    if (terms.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        val lower = text.lowercase()
        for (term in terms) {
            val t = term.lowercase()
            var idx = lower.indexOf(t)
            while (idx >= 0) {
                addStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold), idx, idx + t.length)
                idx = lower.indexOf(t, idx + t.length)
            }
        }
    }
}

/** SF Symbol "square.and.pencil" drawn as a stroke icon (compose button). */
val SquareAndPencil: ImageVector by lazy {
    ImageVector.Builder("square.and.pencil", 24.dp, 24.dp, 24f, 24f).apply {
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            // open square
            moveTo(12.5f, 4.5f); lineTo(6.5f, 4.5f)
            curveTo(5.4f, 4.5f, 4.5f, 5.4f, 4.5f, 6.5f)
            lineTo(4.5f, 17.5f)
            curveTo(4.5f, 18.6f, 5.4f, 19.5f, 6.5f, 19.5f)
            lineTo(17.5f, 19.5f)
            curveTo(18.6f, 19.5f, 19.5f, 18.6f, 19.5f, 17.5f)
            lineTo(19.5f, 11.5f)
        }
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            // pencil
            moveTo(18.2f, 3.6f); lineTo(20.4f, 5.8f); lineTo(12.2f, 14.0f); lineTo(9.3f, 14.7f); lineTo(10.0f, 11.8f); close()
        }
    }.build()
}
