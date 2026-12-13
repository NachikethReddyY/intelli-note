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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Check
import com.intellinote.app.ui.components.GlassCapsule
import com.intellinote.app.ui.components.GlassCapsuleItem
import com.intellinote.app.ui.components.GlassCircleButton
import com.intellinote.app.ui.components.GlassPrimaryButton
import com.intellinote.app.ui.components.ProvideGlass
import com.intellinote.app.ui.components.ScrollEdgeFade
import com.intellinote.app.ui.components.glass
import com.intellinote.app.ui.components.glassSource
import com.intellinote.app.ui.components.Ios
import com.intellinote.app.ui.components.IosBackButton
import com.intellinote.app.ui.components.IosIconButton
import com.intellinote.app.ui.components.IosMenu
import com.intellinote.app.ui.components.IosMenuItem
import com.intellinote.app.ui.components.IosNavBar
import com.intellinote.app.ui.components.IosPressable
import com.intellinote.app.ui.components.IosTextButton
import com.intellinote.app.ui.theme.EditorTextStyle
import com.intellinote.app.ui.theme.GeistMono
import com.intellinote.app.ui.theme.GeistSerif
import com.intellinote.app.data.UNTITLED
import com.intellinote.app.ui.theme.ResultPixelStyle
import com.intellinote.app.ui.theme.Typo
import com.intellinote.app.ui.theme.ExtendedColors
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import com.intellinote.app.ui.theme.NoteFonts
import com.intellinote.engine.Engine
import com.intellinote.engine.LineKind
import com.intellinote.engine.LineResult
import com.intellinote.engine.SyntaxRole
import com.intellinote.engine.SyntaxSpan
import com.intellinote.engine.Suggestion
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
    var renameOpen by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    // One engine for the screen: building a unit registry is costly, and this runs on the main thread.
    val engine = remember { Engine() }

    val family = NoteFonts.resolve(settings.noteFont, settings.noteFontStyle).family
    val bodyStyle = remember(family) { EditorTextStyle.copy(fontFamily = family) }
    // Results are calculations → always Geist Mono, on the body's line metrics.
    val resultStyle = ResultPixelStyle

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
    // Calculations only show once a line has "=", so the rest of the note reads as plain text.
    val currentResult = results.getOrNull(cursorLine)
        ?.takeIf { it.hasResult && it.kind != LineKind.ERROR && lineAt(field.text, cursorLine).contains('=') }
    val suggestions = remember(field.text, field.selection) { engine.suggest(field.text, field.selection.start) }
    fun commit(next: TextFieldValue) {
        field = next
        viewModel.onTextChange(next.text)
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    ProvideGlass {
        Box(Modifier.fillMaxSize().background(colors.background)) {
            // Page content: the glass controls refract this.
            Column(
                Modifier
                    .fillMaxSize()
                    .glassSource()
                    .background(colors.background)
                    .imePadding()
                    .verticalScroll(scroll)
                    .padding(top = statusTop + 60.dp),
            ) {
                Text(
                    formatEditedDate(context, state.updatedAt),
                    style = Typo.codeSmall,
                    color = colors.secondaryLabel,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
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
                    engine = engine,
                    cursorLine = cursorLine,
                )
            }

            // Top: scroll-edge fade + floating glass controls.
            ScrollEdgeFade(top = true, height = statusTop + 64.dp, color = colors.background, modifier = Modifier.align(Alignment.TopCenter))
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = statusTop)
                    .height(60.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(Icons.AutoMirrored.Rounded.ArrowBackIos, "Back", onBack, iconOffset = 3.dp)
                // The note's name: tap to rename.
                Box(
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable { renameOpen = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        state.title.ifEmpty { UNTITLED },
                        style = IosType.headline,
                        color = colors.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                if (renameOpen) {
                    RenameNoteDialog(
                        initial = state.title.ifEmpty { UNTITLED },
                        onConfirm = { viewModel.rename(it); renameOpen = false },
                        onDismiss = { renameOpen = false },
                    )
                }
                if (imeVisible) {
                    GlassPrimaryButton(Icons.Rounded.Check, "Done", onClick = { focusManager.clearFocus() }, size = 44.dp)
                } else {
                    GlassCapsule {
                        GlassCapsuleItem(Icons.Outlined.IosShare, "Share", onClick = { share(context, field.text, results) })
                        Box {
                            GlassCapsuleItem(Icons.Outlined.MoreHoriz, "More", onClick = { menuOpen = true })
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
                }
            }

            // Bottom: while typing, a floating result pill above a glass key bar.
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SnackbarHost(snackbar, modifier = Modifier.align(Alignment.CenterHorizontally)) { data ->
                    Box(
                        Modifier.glass(RoundedCornerShape(percent = 50)).padding(horizontal = 20.dp, vertical = 12.dp),
                    ) { Text(data.visuals.message, style = IosType.subheadline, color = colors.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                AnimatedVisibility(
                    visible = imeVisible && currentResult != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                ) {
                    currentResult?.let { r -> ResultPill(r.display!!, resultStyle, onCopy = { copy(r.display!!) }) }
                }
                AnimatedVisibility(visible = imeVisible && suggestions.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                    SuggestionBar(suggestions, onPick = { commit(accept(field, it)) })
                }
                AnimatedVisibility(visible = imeVisible, enter = fadeIn(), exit = fadeOut()) {
                    KeyboardAccessory(onInsert = { snippet -> commit(insert(field, snippet)) })
                }
            }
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
    engine: Engine,
    cursorLine: Int,
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var widthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    // Results get about a third of the width; text wraps before them so nothing overlaps.
    val resultWidth = with(density) { (widthPx * 0.42f).toDp() }.coerceIn(110.dp, 280.dp)
    val highlighter = remember(colors, cursorLine) { NoteHighlighter(colors, engine, cursorLine) }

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
            // Only lines with "=" show their total; other lines stay plain text.
            val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
            if (!text.substring(start, end).contains('=')) return@forEachIndexed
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
    // Totals sit on a tinted capsule so they stand out from the text they answer.
    val accent = if (muted) colors.syntax.variable else colors.tint
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        Text(
            text = text,
            style = style,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(if (pressed) colors.fill else accent.copy(alpha = if (colors.dark) 0.18f else 0.12f))
                .clickable(source, indication = null, onClick = onClick)
                .padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun ResultPill(display: String, style: TextStyle, onCopy: () -> Unit) {
    val c = IntelliNoteTheme.colors
    Row(
        Modifier
            .height(48.dp)
            .glass(RoundedCornerShape(percent = 50))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onCopy)
            .padding(start = 18.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("=", style = style, color = c.tertiaryLabel)
        Spacer(Modifier.width(10.dp))
        Text(
            display,
            style = Typo.display,
            color = c.tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 260.dp),
        )
        Spacer(Modifier.width(10.dp))
        Icon(Icons.Outlined.ContentCopy, "Copy result", tint = c.secondaryLabel, modifier = Modifier.size(18.dp))
    }
}

private val KEYS = listOf("+", "−", "×", "÷", "%", "^", "(", ")", "=", "$", "in", "sum", "prev", "#", "//")

/** Floating glass key bar: operators the soft keyboard buries. */
@Composable
private fun KeyboardAccessory(onInsert: (String) -> Unit) {
    val c = IntelliNoteTheme.colors
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .glass(RoundedCornerShape(percent = 50))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        KEYS.forEach { key ->
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            Box(
                Modifier
                    .height(40.dp)
                    .widthIn(min = 42.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (pressed) c.fill else androidx.compose.ui.graphics.Color.Transparent)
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
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(key, style = Typo.code.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium), color = c.label)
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
 * Code-style syntax colouring of the note, without changing offsets. Spans come from the engine,
 * so a word is only coloured as a variable once an earlier line has defined it. `# headings`
 * become large and bold with a faint marker; comments and labels recede.
 */
private class NoteHighlighter(
    private val colors: ExtendedColors,
    private val engine: Engine,
    /** Line the cursor is on: its heading markers stay visible, all others are hidden. */
    private val cursorLine: Int,
) : VisualTransformation {
    private var cachedText: String? = null
    private var cachedSpans: List<SyntaxSpan> = emptyList()

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw != cachedText) {
            cachedSpans = try { engine.highlight(raw) } catch (_: Exception) { emptyList() }
            cachedText = raw
        }
        val syntax = colors.syntax
        val styled = buildAnnotatedString {
            append(raw)
            for (span in cachedSpans) {
                if (span.end > raw.length) continue
                val plain = span.role == SyntaxRole.HEADER || span.role == SyntaxRole.COMMENT || span.role == SyntaxRole.LABEL
                val lineStart = raw.lastIndexOf('\n', span.start - 1) + 1
                val lineEnd = raw.indexOf('\n', span.start).let { if (it < 0) raw.length else it }
                // Calculation colours only apply to lines with "=", so the rest reads as normal text.
                if (!plain && !raw.substring(lineStart, lineEnd).contains('=')) continue
                when (span.role) {
                    SyntaxRole.HEADER -> {
                        val hashes = raw.substring(span.start, span.end).takeWhile { it == '#' }.length
                        val size = if (hashes == 1) 26.sp else 21.sp
                        addStyle(SpanStyle(fontFamily = GeistSerif, fontWeight = FontWeight.Bold, fontSize = size, letterSpacing = (-0.3).sp, color = colors.label), span.start, span.end)
                        val headerLine = raw.substring(0, span.start).count { it == '\n' }
                        val marker = if (headerLine == cursorLine) {
                            SpanStyle(color = colors.tertiaryLabel)
                        } else {
                            // Hidden: near-zero size and fully transparent, so the layout stays put.
                            SpanStyle(color = androidx.compose.ui.graphics.Color.Transparent, fontSize = 0.1.sp)
                        }
                        addStyle(marker, span.start, span.start + hashes)
                    }
                    SyntaxRole.COMMENT, SyntaxRole.LABEL -> addStyle(SpanStyle(color = colors.secondaryLabel), span.start, span.end)
                    SyntaxRole.NUMBER -> addStyle(SpanStyle(color = syntax.number), span.start, span.end)
                    SyntaxRole.OPERATOR -> addStyle(SpanStyle(color = syntax.operator), span.start, span.end)
                    SyntaxRole.VARIABLE -> addStyle(SpanStyle(color = syntax.variable), span.start, span.end)
                    SyntaxRole.DEFINITION -> addStyle(SpanStyle(color = syntax.variable, fontWeight = FontWeight.Bold), span.start, span.end)
                    SyntaxRole.UNIT -> addStyle(SpanStyle(color = syntax.unit), span.start, span.end)
                    SyntaxRole.FUNCTION -> addStyle(SpanStyle(color = syntax.function), span.start, span.end)
                    SyntaxRole.KEYWORD -> addStyle(SpanStyle(color = syntax.keyword), span.start, span.end)
                    SyntaxRole.TOTAL -> addStyle(SpanStyle(color = syntax.total, fontWeight = FontWeight.Bold), span.start, span.end)
                    SyntaxRole.CONSTANT -> addStyle(SpanStyle(color = syntax.constant), span.start, span.end)
                }
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }

    override fun equals(other: Any?) = other is NoteHighlighter && other.colors == colors && other.cursorLine == cursorLine
    override fun hashCode() = 31 * colors.hashCode() + cursorLine
}

private fun lineAt(text: String, index: Int): String = text.split('\n').getOrElse(index) { "" }

/** Asks for a new name for the note. Confirm saves it; a blank name becomes "Untitled Note". */
@Composable
private fun RenameNoteDialog(initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    val c = IntelliNoteTheme.colors
    var name by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.elevated,
        title = { Text("Note Name", style = IosType.headline, color = c.label) },
        text = {
            TextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(UNTITLED, color = c.tertiaryLabel) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = c.fill,
                    unfocusedContainerColor = c.fill,
                    focusedTextColor = c.label,
                    unfocusedTextColor = c.label,
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.text) }) { Text("Done", color = c.tint, style = IosType.headline) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = c.label, style = IosType.body) }
        },
    )
}

/** The text after replacing what the suggestion covers, with the cursor placed after it. */
private fun accept(field: TextFieldValue, s: Suggestion): TextFieldValue {
    val from = s.replaceStart.coerceIn(0, field.text.length)
    val to = field.selection.max.coerceIn(from, field.text.length)
    val text = field.text.substring(0, from) + s.text + field.text.substring(to)
    return field.copy(text = text, selection = TextRange(from + s.text.length))
}

/** Completions above the key bar: tap to insert the name, with its value when it has one. */
@Composable
private fun SuggestionBar(suggestions: List<Suggestion>, onPick: (Suggestion) -> Unit) {
    val c = IntelliNoteTheme.colors
    Row(
        Modifier
            .height(44.dp)
            .glass(RoundedCornerShape(percent = 50))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        suggestions.forEach { s ->
            Row(
                Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .clickable(remember { MutableInteractionSource() }, indication = null) { onPick(s) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(s.text.trim(), style = Typo.code.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = c.label)
                s.preview?.let { value ->
                    Spacer(Modifier.width(8.dp))
                    Text(value, style = ResultPixelStyle.copy(fontSize = 14.sp), color = c.syntax.variable)
                }
            }
        }
    }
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

