package com.intellinote.app.ui.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.intellinote.app.ui.components.Hairline
import com.intellinote.app.ui.components.Ios
import com.intellinote.app.ui.components.IosBackButton
import com.intellinote.app.ui.components.IosIconButton
import com.intellinote.app.ui.components.IosMenu
import com.intellinote.app.ui.components.IosMenuItem
import com.intellinote.app.ui.components.IosNavBar
import com.intellinote.app.ui.components.IosPressable
import com.intellinote.app.ui.components.IosTextButton
import com.intellinote.app.ui.theme.EditorTextStyle
import com.intellinote.app.ui.theme.ExtendedColors
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import com.intellinote.app.ui.theme.NoteFonts
import com.intellinote.engine.LineKind
import com.intellinote.engine.LineResult
import kotlinx.coroutines.launch
import java.util.Date

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    autoFocus: Boolean,
    onBack: () -> Unit,
    onOpenPad: (Long) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val results by viewModel.results.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val colors = IntelliNoteTheme.colors
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    val family = NoteFonts.resolve(settings.noteFont, settings.noteFontStyle).family
    val bodyStyle = remember(family) { EditorTextStyle.copy(fontFamily = family) }
    val resultStyle = remember(family) { bodyStyle.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum") }

    var field by remember { mutableStateOf(TextFieldValue("")) }
    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(state.loaded) {
        if (state.loaded && !initialized) {
            field = TextFieldValue(state.text, TextRange(if (autoFocus) state.text.length else 0))
            initialized = true
        }
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(initialized) {
        if (initialized && (autoFocus || state.text.isEmpty())) focusRequester.requestFocus()
    }

    fun copy(text: String, what: String = text) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Intelli Note", text))
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("Copied $what") }
    }

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val cursorLine = remember(field.text, field.selection) {
        field.text.substring(0, field.selection.start.coerceIn(0, field.text.length)).count { it == '\n' }
    }
    val currentResult = results.getOrNull(cursorLine)?.takeIf { it.hasResult && it.kind != LineKind.ERROR }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    shape = RoundedCornerShape(14.dp),
                    containerColor = colors.elevated,
                    contentColor = colors.label,
                    modifier = Modifier.padding(horizontal = 16.dp).shadow(12.dp, RoundedCornerShape(14.dp)),
                ) { Text(data.visuals.message, style = IosType.subheadline, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        },
        topBar = {
            IosNavBar(
                background = colors.background,
                scrolled = scroll.value > 0,
                leading = { IosBackButton("Notes", onBack) },
                trailing = {
                    if (imeVisible) {
                        IosTextButton("Done", onClick = { focusManager.clearFocus() }, bold = true)
                    } else {
                        IosIconButton(Icons.Outlined.IosShare, "Share", onClick = { share(context, field.text, results) })
                        Box {
                            IosPressable(onClick = { menuOpen = true }, contentDescription = "More") {
                                Box(
                                    Modifier.size(24.dp).border(1.6.dp, colors.tint, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Outlined.MoreHoriz, null, tint = colors.tint, modifier = Modifier.size(18.dp)) }
                            }
                            IosMenu(
                                expanded = menuOpen,
                                onDismiss = { menuOpen = false },
                                items = listOf(
                                    IosMenuItem(if (state.pinned) "Unpin Note" else "Pin Note", Icons.Outlined.PushPin) { viewModel.togglePin() },
                                    IosMenuItem("Copy with Results", Icons.Outlined.Notes) { copy(withResults(field.text, results), "note") },
                                    IosMenuItem("Duplicate", Icons.Outlined.ContentCopy) { viewModel.duplicate(onOpenPad) },
                                    IosMenuItem("Delete", Icons.Outlined.Delete, destructive = true) { viewModel.delete(); onBack() },
                                ),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().imePadding()) {
                AnimatedVisibility(
                    visible = imeVisible && currentResult != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                ) {
                    currentResult?.let { r -> ResultBar(r.display!!, resultStyle, onCopy = { copy(r.display!!) }) }
                }
                AnimatedVisibility(visible = imeVisible) {
                    KeyboardAccessory(onInsert = { snippet -> field = insert(field, snippet) })
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(scroll),
        ) {
            Text(
                formatEditedDate(context, state.updatedAt),
                style = IosType.footnote,
                color = colors.secondaryLabel,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp),
            )
            PadEditor(
                value = field,
                onValueChange = {
                    field = it
                    viewModel.onTextChange(it.text)
                },
                results = results,
                colors = colors,
                bodyStyle = bodyStyle,
                resultStyle = resultStyle,
                focusRequester = focusRequester,
                onCopy = { copy(it) },
            )
        }
    }
}

@Composable
private fun PadEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    results: List<LineResult>,
    colors: ExtendedColors,
    bodyStyle: TextStyle,
    resultStyle: TextStyle,
    focusRequester: FocusRequester,
    onCopy: (String) -> Unit,
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var widthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    // Results get about a third of the width; text wraps before them so nothing overlaps.
    val resultWidth = with(density) { (widthPx * 0.34f).toDp() }.coerceIn(92.dp, 240.dp)
    val highlighter = remember(colors) { NoteHighlighter(colors) }

    Box(
        Modifier
            .fillMaxWidth()
            .onSizeChanged { widthPx = it.width }
            .clickable(remember { MutableInteractionSource() }, indication = null) { focusRequester.requestFocus() },
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = bodyStyle.copy(color = colors.label),
            cursorBrush = SolidColor(colors.tint),
            visualTransformation = highlighter,
            onTextLayout = { layout = it },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrectEnabled = false),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 480.dp)
                .padding(start = 20.dp, end = 20.dp + resultWidth + 8.dp, bottom = 200.dp)
                .focusRequester(focusRequester),
            decorationBox = { inner ->
                Box {
                    if (value.text.isEmpty()) {
                        Text(
                            "Start typing — every line can do math.\n12 × 4\n$40 in EUR\ntoday + 2 weeks",
                            style = bodyStyle.copy(color = colors.tertiaryLabel),
                        )
                    }
                    inner()
                }
            },
        )

        // Results: each sits in a box exactly as tall as its paragraph's first visual line,
        // vertically centred, so it shares the line's baseline whatever the font.
        val l = layout ?: return@Box
        val text = value.text
        val laidOut = l.layoutInput.text.length
        var lineStart = 0
        results.forEachIndexed { _, r ->
            val start = lineStart
            lineStart = text.indexOf('\n', start).let { if (it < 0) text.length else it + 1 }
            val display = r.display ?: return@forEachIndexed
            if (r.kind == LineKind.ERROR || start > laidOut) return@forEachIndexed
            val line = l.getLineForOffset(start)
            val top = l.getLineTop(line)
            val height = with(density) { (l.getLineBottom(line) - top).toDp() }
            ResultCell(
                text = display,
                muted = r.kind == LineKind.ASSIGNMENT,
                style = resultStyle,
                colors = colors,
                onClick = { onCopy(display) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, top.toInt() + 2.dp.roundToPx()) }
                    .padding(end = 12.dp)
                    .width(resultWidth)
                    .height(height),
            )
        }
    }
}

@Composable
private fun ResultCell(text: String, muted: Boolean, style: TextStyle, colors: ExtendedColors, onClick: () -> Unit, modifier: Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        Text(
            text = text,
            style = style,
            color = if (muted) colors.secondaryLabel else colors.tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (pressed) colors.fill else androidx.compose.ui.graphics.Color.Transparent)
                .clickable(source, indication = null, onClick = onClick)
                .padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun ResultBar(display: String, style: TextStyle, onCopy: () -> Unit) {
    val c = IntelliNoteTheme.colors
    Column(Modifier.background(c.bar)) {
        Hairline()
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Ios.RowHeight)
                .padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("=", style = style, color = c.tertiaryLabel)
            Spacer(Modifier.width(10.dp))
            Text(
                display,
                style = style.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                color = c.tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IosTextButton("Copy", onClick = onCopy)
        }
    }
}

private val KEYS = listOf("+", "−", "×", "÷", "%", "^", "(", ")", "=", "$", "in", "sum", "prev", "#", "//")

/** Accessory row styled like iOS keyboard keys: keyboard-grey bar, rounded keys with a 1pt shadow. */
@Composable
private fun KeyboardAccessory(onInsert: (String) -> Unit) {
    val c = IntelliNoteTheme.colors
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.keyboard)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KEYS.forEach { key ->
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            Box(
                Modifier
                    .height(38.dp)
                    .widthIn(min = 40.dp)
                    .shadow(1.dp, RoundedCornerShape(6.dp), clip = false)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (pressed) c.fill else c.key)
                    .clickable(source, indication = null) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onInsert(
                            when (key) {
                                "−" -> " - "; "×" -> " × "; "÷" -> " / "; "+" -> " + "; "=" -> " = "
                                "in" -> " in "; "#" -> "# "; "//" -> "// "
                                else -> key
                            },
                        )
                    }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(key, style = IosType.body.copy(fontSize = 19.sp), color = c.label)
            }
        }
    }
}

private fun insert(field: TextFieldValue, snippet: String): TextFieldValue {
    val start = field.selection.min
    val end = field.selection.max
    var s = snippet
    if (s.startsWith(" ") && start > 0 && field.text[start - 1] == ' ') s = s.trimStart()
    val text = field.text.substring(0, start) + s + field.text.substring(end)
    return field.copy(text = text, selection = TextRange(start + s.length))
}

/**
 * Notes-style styling without changing offsets: `# headings` become large and bold with a
 * faint marker, comments and labels recede into the secondary label colour.
 */
private class NoteHighlighter(private val colors: ExtendedColors) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val styled = buildAnnotatedString {
            append(raw)
            var start = 0
            while (start <= raw.length) {
                val end = raw.indexOf('\n', start).let { if (it < 0) raw.length else it }
                val line = raw.substring(start, end)
                val lead = line.length - line.trimStart().length
                val trimmed = line.trimStart()
                when {
                    trimmed.startsWith("#") -> {
                        val hashes = trimmed.takeWhile { it == '#' }.length
                        val size = if (hashes == 1) 22.sp else 19.sp
                        addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = size, color = colors.label), start, end)
                        addStyle(SpanStyle(color = colors.tertiaryLabel), start + lead, start + lead + hashes)
                    }
                    trimmed.startsWith("//") -> addStyle(SpanStyle(color = colors.secondaryLabel), start, end)
                    else -> {
                        val slash = line.indexOf("//")
                        if (slash > 0) addStyle(SpanStyle(color = colors.secondaryLabel), start + slash, end)
                        val colon = line.indexOf(':')
                        if (colon > 0 && line.substring(0, colon).any { it.isLetter() }) {
                            addStyle(SpanStyle(color = colors.secondaryLabel), start, start + colon + 1)
                        }
                    }
                }
                start = end + 1
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }

    override fun equals(other: Any?) = other is NoteHighlighter && other.colors == colors
    override fun hashCode() = colors.hashCode()
}

private fun formatEditedDate(context: Context, millis: Long): String {
    if (millis == 0L) return ""
    val date = DateFormat.getLongDateFormat(context).format(Date(millis))
    val time = DateFormat.getTimeFormat(context).format(Date(millis))
    return "$date at $time"
}

private fun withResults(text: String, results: List<LineResult>): String =
    text.split('\n').mapIndexed { i, line ->
        val r = results.getOrNull(i)?.takeIf { it.hasResult && it.kind != LineKind.ERROR }?.display
        if (r != null && line.isNotBlank()) "$line = $r" else line
    }.joinToString("\n")

private fun share(context: Context, text: String, results: List<LineResult>) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, withResults(text, results))
    }
    context.startActivity(Intent.createChooser(send, null))
}

