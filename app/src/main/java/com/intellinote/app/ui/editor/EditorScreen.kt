package com.intellinote.app.ui.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.intellinote.app.ui.components.glassBlur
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
import kotlin.math.roundToInt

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
    // Title field: follows the saved name unless the user is typing in it.
    var titleField by remember { mutableStateOf(TextFieldValue("")) }
    var titleFocused by remember { mutableStateOf(false) }
    LaunchedEffect(state.title) {
        if (!titleFocused) titleField = TextFieldValue(state.title)
    }
    // Leaving the screen while the title is still being typed in must still keep the name.
    DisposableEffect(Unit) {
        onDispose { if (titleFocused) viewModel.rename(titleField.text) }
    }
    val scroll = rememberScrollState()
    // One engine for the screen: building a unit registry is costly, and this runs on the main thread.
    val engine = remember { Engine() }

    val family = NoteFonts.resolve(settings.noteFont, settings.noteFontStyle).family
    val bodyStyle = remember(family) { EditorTextStyle.copy(fontFamily = family) }

    var field by remember { mutableStateOf(TextFieldValue("")) }
    val metaLine = remember(state.updatedAt) { formatEditedDate(context, state.updatedAt) }
    // Where the title sits on screen, so the bar can take its name once the title scrolls under it.
    var titleBottomPx by remember { mutableStateOf(Float.MAX_VALUE) }
    val density = LocalDensity.current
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

    var bodyFocused by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val cursorLine = remember(field.text, field.selection) {
        field.text.substring(0, field.selection.start.coerceIn(0, field.text.length)).count { it == '\n' }
    }
    val suggestions = remember(field.text, field.selection) { engine.suggest(field.text, field.selection.start) }
    fun commit(next: TextFieldValue) {
        field = next
        viewModel.onTextChange(next.text)
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val barHeight = statusTop + 60.dp
    // 0 while the big title sits below the bar, 1 once it has scrolled fully under it.
    // Drives the crossfade: the large title fades out as the bar's title fades in, with no jump.
    val collapse by remember {
        derivedStateOf {
            val fadeRange = with(density) { 40.dp.toPx() }
            ((with(density) { barHeight.toPx() } - titleBottomPx) / fadeRange).coerceIn(0f, 1f)
        }
    }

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
                    .padding(top = statusTop + 72.dp),
            ) {
                // Header: a large editable title, then the date and the note's size.
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    BasicTextField(
                        value = titleField,
                        onValueChange = { titleField = it },
                        textStyle = IosType.largeTitle.copy(color = colors.label),
                        cursorBrush = SolidColor(colors.tint),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = 1f - collapse }
                            .onGloballyPositioned { titleBottomPx = it.boundsInRoot().bottom }
                            .onFocusChanged { focus ->
                                if (titleFocused && !focus.isFocused) viewModel.rename(titleField.text)
                                titleFocused = focus.isFocused
                            },
                        decorationBox = { inner ->
                            Box {
                                if (titleField.text.isEmpty()) {
                                    Text(UNTITLED, style = IosType.largeTitle, color = colors.tertiaryLabel)
                                }
                                inner()
                            }
                        },
                    )
                    Text(
                        metaLine,
                        style = Typo.codeSmall,
                        color = colors.secondaryLabel,
                        modifier = Modifier.graphicsLayer { alpha = 1f - collapse }.padding(top = 6.dp, bottom = 14.dp),
                    )
                }
                PadEditor(
                    value = field,
                    onValueChange = {
                        field = it
                        viewModel.onTextChange(it.text)
                    },
                    colors = colors,
                    bodyStyle = bodyStyle,
                    focusRequester = focusRequester,
                    engine = engine,
                    // Only a focused editor has a cursor line; otherwise heading markers stay hidden.
                    cursorLine = if (bodyFocused) cursorLine else -1,
                    onFocusChange = { bodyFocused = it },
                )
            }

            // Top: scroll-edge fade + floating glass controls.
            // Frosted strip behind the title bar, shown only once the title has scrolled under it
            // so the text beneath stays readable. Otherwise the page is left unblurred.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusTop + 64.dp)
                    .graphicsLayer { alpha = collapse },
            ) {
                Box(Modifier.fillMaxSize().glassBlur())
                ScrollEdgeFade(top = true, height = statusTop + 64.dp, color = colors.background, modifier = Modifier.align(Alignment.TopCenter))
            }
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = statusTop)
                    .height(60.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(Icons.AutoMirrored.Rounded.ArrowBackIos, "Back", onBack)
                // Once the big title scrolls under the bar, its name takes the bar's centre.
                Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                    Text(
                        state.title.ifEmpty { UNTITLED },
                        style = IosType.headline,
                        color = colors.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer { alpha = collapse },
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
                AnimatedVisibility(visible = imeVisible && suggestions.isNotEmpty(), enter = fadeIn(Motion.enter), exit = fadeOut(Motion.exit)) {
                    SuggestionBar(suggestions, onPick = { commit(accept(field, it)) })
                }
                AnimatedVisibility(visible = imeVisible, enter = fadeIn(Motion.enter), exit = fadeOut(Motion.exit)) {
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
    colors: ExtendedColors,
    bodyStyle: TextStyle,
    focusRequester: FocusRequester,
    engine: Engine,
    cursorLine: Int,
    onFocusChange: (Boolean) -> Unit,
) {
    val highlighter = remember(colors, cursorLine) { NoteHighlighter(colors, engine, cursorLine) }
    // Answers for the right-hand column, and where each logical line starts in the text.
    val sides = remember(value.text) { engine.sideResults(value.text) }
    val starts = remember(value.text) { lineStarts(value.text) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    Box(
        Modifier
            .fillMaxWidth()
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
                // Right gutter keeps the side column clear of long lines.
                .padding(start = 20.dp, end = SideGutter)
                .padding(bottom = 200.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { onFocusChange(it.isFocused) },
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

        // Answers sit level with their line, in the right-hand column. Positions come from the layout,
        // so wrapped lines stay aligned. The layout can lag one edit behind, so offsets past its end are skipped.
        val lay = layout
        if (lay != null) {
            sides.forEach { (line, answer) ->
                val offset = starts.getOrNull(line) ?: return@forEach
                if (offset > lay.layoutInput.text.length) return@forEach
                val top = lay.getLineTop(lay.getLineForOffset(offset))
                Text(
                    answer,
                    style = bodyStyle.copy(fontFamily = GeistMono, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = colors.syntax.answer),
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp)
                        .offset { IntOffset(0, top.roundToInt()) },
                )
            }
        }
    }
}

private val SideGutter = 96.dp

/** One motion curve for the editor's overlays: quick in, a little quicker out, no bounce. */
private object Motion {
    val enter = tween<Float>(durationMillis = 200, easing = FastOutSlowInEasing)
    val exit = tween<Float>(durationMillis = 140, easing = FastOutLinearInEasing)
}

/** Offset where each line of [text] starts, so a line index maps to a text offset. */
private fun lineStarts(text: String): List<Int> {
    val out = arrayListOf(0)
    text.forEachIndexed { i, c -> if (c == '\n') out += i + 1 }
    return out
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
        // Answers are drawn in a side column (see PadEditor), so the text itself is never altered.
        return TransformedText(styled, OffsetMapping.Identity)
    }

    override fun equals(other: Any?) = other is NoteHighlighter && other.colors == colors && other.cursorLine == cursorLine
    override fun hashCode() = 31 * colors.hashCode() + cursorLine
}

private fun lineAt(text: String, index: Int): String = text.split('\n').getOrElse(index) { "" }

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

