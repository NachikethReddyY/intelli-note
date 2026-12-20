package com.intellinote.app.ui.editor

import com.intellinote.app.ui.expenses.ExpenseSummary
import com.intellinote.app.ui.media.MediaAction
import com.intellinote.app.ui.media.NoteMedia
import com.intellinote.app.ui.theme.GeistMono
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.intellinote.app.data.UNTITLED
import com.intellinote.app.ui.components.GlassCapsule
import com.intellinote.app.ui.components.GlassCapsuleItem
import com.intellinote.app.ui.components.GlassCircleButton
import com.intellinote.app.ui.components.GlassPrimaryButton
import com.intellinote.app.ui.components.IosMenu
import com.intellinote.app.ui.components.IosMenuItem
import com.intellinote.app.ui.components.ProvideGlass
import com.intellinote.app.ui.components.ScrollEdgeFade
import com.intellinote.app.ui.components.toolGlass
import com.intellinote.app.ui.components.glassBlur
import com.intellinote.app.ui.components.glassSource
import com.intellinote.app.ui.theme.EditorTextStyle
import com.intellinote.app.ui.theme.ExtendedColors
import com.intellinote.app.ui.theme.GeistSans
import androidx.compose.material.icons.automirrored.rounded.Undo
import com.intellinote.app.ui.components.SquareAndPencil
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import com.intellinote.app.ui.theme.NoteFonts
import com.intellinote.app.ui.theme.ResultPixelStyle
import com.intellinote.app.ui.theme.ResultTextStyle
import com.intellinote.app.ui.theme.Typo
import com.intellinote.engine.Engine
import com.intellinote.engine.Formatter
import com.intellinote.engine.Suggestion
import com.intellinote.engine.SyntaxRole
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    autoFocus: Boolean,
    onBack: () -> Unit,
    onOpenPad: (Long) -> Unit,
    onNewPad: (Long) -> Unit = onOpenPad,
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
    var mediaAction by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<MediaAction?>(null) }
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
    val units by viewModel.unitRegistry.collectAsState()
    val engine = remember(units, settings.decimalPlaces, settings.thousandsSeparator) {
        Engine(units, Formatter(settings.decimalPlaces, settings.thousandsSeparator))
    }
    val titleRequester = remember { FocusRequester() }
    var renameRequested by remember { mutableStateOf(false) }
    LaunchedEffect(renameRequested) {
        if (renameRequested) {
            scroll.scrollTo(0)
            titleRequester.requestFocus()
            renameRequested = false
        }
    }

    val family = NoteFonts.resolve(settings.noteFont, settings.noteFontStyle).family
    val bodyStyle = remember(family) { EditorTextStyle.copy(fontFamily = family) }

    var field by remember { mutableStateOf(TextFieldValue("")) }
    val history = remember { androidx.compose.runtime.mutableStateListOf<TextFieldValue>() }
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
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    LaunchedEffect(initialized) {
        if (initialized && autoFocus) focusRequester.requestFocus()
    }

    fun copy(text: String, what: String = text) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Inteli Note", text))
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (android.os.Build.VERSION.SDK_INT < 33) scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("Copied $what") }
    }

    var bodyFocused by remember { mutableStateOf(false) }
    val editing = bodyFocused || titleFocused
    val cursorLine = remember(field.text, field.selection) {
        field.text.substring(0, field.selection.start.coerceIn(0, field.text.length)).count { it == '\n' }
    }
    val suggestions = remember(engine, field.text, field.selection, bodyFocused) {
        if (bodyFocused && !field.text.take(field.selection.start).trimEnd().endsWith("="))
            engine.suggest(field.text, field.selection.start) else emptyList()
    }
    val sides = if (results.source == field.text) results.lines else emptyMap()
    fun export(): String = withResults(field.text, if (results.source == field.text) sides else engine.sideResults(field.text))
    fun commit(next: TextFieldValue) {
        if (field.text != next.text) {
            if (history.size >= 40) history.removeAt(0)
            history.add(field.copy(composition = null))
        }
        field = next
        viewModel.onTextChange(next.text)
    }

    fun applyFormat(format: Format) {
        commit(formatText(field, format))
        focusRequester.requestFocus()
        keyboard?.show()
    }
    fun attach(action: MediaAction) {
        focusManager.clearFocus()
        mediaAction = action
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val barHeight = statusTop + 60.dp
    var viewportHeight by remember { mutableStateOf(0) }
    // 0 while the big title sits below the bar, 1 once it has scrolled fully under it.
    // Drives the crossfade: the large title fades out as the bar's title fades in, with no jump.
    val collapse by remember(density, barHeight, state.title, autoFocus) {
        derivedStateOf {
            val fadeRange = with(density) { 32.dp.toPx() }
            if (state.title.isBlank() && !autoFocus) {
                // The title is the first body line, so its separate title container has zero height.
                ((scroll.value - with(density) { 12.dp.toPx() }) / fadeRange).coerceIn(0f, 1f)
            } else ((with(density) { barHeight.toPx() } + fadeRange - titleBottomPx) / fadeRange).coerceIn(0f, 1f)
        }
    }

    if (mediaAction == MediaAction.DRAW) {
        com.intellinote.app.ui.media.DrawingScreen(
            com.intellinote.app.ui.media.noteDirectory(context, viewModel.padId),
            onSave = {
                if (field.text.isBlank() && titleField.text.isBlank()) viewModel.rename("Attachments")
                mediaAction = null
                scope.launch {
                    androidx.compose.runtime.withFrameNanos { }
                    scroll.animateScrollTo(scroll.maxValue)
                }
            },
            onDismiss = { mediaAction = null },
        )
        return
    }
    ProvideGlass {
        Box(Modifier.fillMaxSize().background(colors.background)) {
            // Page content: the glass controls refract this.
            Column(
                Modifier
                    .fillMaxSize()
                    .glassSource()
                    .background(colors.background)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = when {
                        titleFocused -> 0.dp
                        !bodyFocused -> 72.dp
                        suggestions.isEmpty() -> 68.dp
                        else -> 124.dp
                    })
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = "Edit note",
                    ) {
                        focusRequester.requestFocus()
                        keyboard?.show()
                    }
                    .onSizeChanged { viewportHeight = it.height }
                    .verticalScroll(scroll)
                    .padding(top = statusTop + 72.dp),
            ) {
                // A custom title is optional. First-line headings stay in the body.
                Column(Modifier.fillMaxWidth().padding(horizontal = 26.dp)
                    .onGloballyPositioned { titleBottomPx = it.boundsInRoot().bottom }) {
                    if (state.title.isNotBlank() || autoFocus || renameRequested || titleFocused) {
                        BasicTextField(
                            value = titleField,
                            onValueChange = { titleField = it.copy(text = it.text.replace('\n', ' ').take(80)) },
                            textStyle = IosType.title1.copy(fontFamily = GeistSans, color = colors.label),
                            cursorBrush = SolidColor(colors.tint),
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 22.dp)
                                .graphicsLayer { alpha = 1f - collapse }
                                .focusRequester(titleRequester)
                                .semantics { contentDescription = "Note title" }
                                .onFocusChanged { focus ->
                                    if (titleFocused && !focus.isFocused) viewModel.rename(titleField.text)
                                    titleFocused = focus.isFocused
                                },
                            decorationBox = { inner ->
                                Box {
                                    if (titleField.text.isEmpty()) {
                                        Text("Title", style = IosType.title1.copy(fontFamily = GeistSans), color = colors.tertiaryLabel)
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                }
                ExpenseSummary(viewModel.padId, field.text, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                PadEditor(
                    value = field,
                    onValueChange = { commit(continueList(field, it)) },
                    colors = colors,
                    bodyStyle = bodyStyle,
                    focusRequester = focusRequester,
                    engine = engine,
                    sides = sides,
                    viewportHeight = viewportHeight,
                    onCopy = { copy(it) },
                    // Only a focused editor has a cursor line; otherwise heading markers stay hidden.
                    cursorLine = if (bodyFocused) cursorLine else -1,
                    onFocusChange = { bodyFocused = it },
                )
                NoteMedia(viewModel.padId, mediaAction, { mediaAction = null }, onMediaChanged = { hasFiles ->
                    if (hasFiles) {
                        if (field.text.isBlank() && titleField.text.isBlank()) viewModel.rename("Attachments")
                        scope.launch {
                            androidx.compose.runtime.withFrameNanos { }
                            scroll.animateScrollTo(scroll.maxValue)
                        }
                    }
                })
                Spacer(Modifier.height(48.dp))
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
                        state.title.ifEmpty { field.text.substringBefore('\n').trimStart('#', ' ').ifEmpty { UNTITLED } },
                        style = IosType.headline,
                        color = colors.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer { alpha = collapse },
                    )
                }
                if (history.isNotEmpty()) {
                    GlassCircleButton(Icons.AutoMirrored.Rounded.Undo, "Undo typing", {
                        field = history.removeAt(history.lastIndex)
                        viewModel.onTextChange(field.text)
                    })
                    Spacer(Modifier.width(10.dp))
                }
                if (editing) {
                    AttachmentButton(::attach)
                    Spacer(Modifier.width(8.dp))
                    GlassPrimaryButton(Icons.Rounded.Check, "Done", onClick = { focusManager.clearFocus() }, size = 48.dp)
                } else {
                    GlassCapsule {
                        GlassCapsuleItem(Icons.Outlined.IosShare, "Share", onClick = { share(context, export()) })
                        Box {
                            GlassCapsuleItem(Icons.Outlined.MoreHoriz, "More", onClick = { menuOpen = true })
                            IosMenu(
                                expanded = menuOpen,
                                onDismiss = { menuOpen = false },
                                items = listOf(
                                    IosMenuItem("Rename", Icons.Outlined.Edit) { renameRequested = true },
                                    IosMenuItem(if (state.pinned) "Unpin Note" else "Pin Note", Icons.Outlined.PushPin) { viewModel.togglePin() },
                                    IosMenuItem("Copy with Results", Icons.AutoMirrored.Outlined.Notes) { copy(export(), "note") },
                                    IosMenuItem("Duplicate", Icons.Outlined.ContentCopy) { viewModel.duplicate(onOpenPad) },
                                    IosMenuItem("Delete", Icons.Outlined.Delete, destructive = true) { viewModel.delete(); onBack() },
                                ),
                            )
                        }
                    }
                }
            }

            // Keep suggestions and operators above the keyboard.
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
                        Modifier.toolGlass().padding(horizontal = 20.dp, vertical = 12.dp),
                    ) { Text(data.visuals.message, style = IosType.subheadline, color = colors.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                AnimatedVisibility(visible = suggestions.isNotEmpty(), enter = fadeIn(Motion.enter), exit = fadeOut(Motion.exit)) {
                    SuggestionBar(suggestions, onPick = { commit(accept(field, it)) })
                }
                if (bodyFocused) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.toolGlass().padding(4.dp)) { FormatButton(::applyFormat) }
                        KeyboardAccessory(onInsert = { snippet -> commit(insert(field, snippet)) })
                    }
                } else if (!titleFocused) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        NoteToolbar(::applyFormat, ::attach)
                        GlassCircleButton(SquareAndPencil, "New note", { viewModel.newNote(onNewPad) }, size = 54.dp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PadEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    colors: ExtendedColors,
    bodyStyle: TextStyle,
    focusRequester: FocusRequester,
    engine: Engine,
    sides: Map<Int, String>,
    viewportHeight: Int,
    onCopy: (String) -> Unit,
    cursorLine: Int,
    onFocusChange: (Boolean) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val starts = remember(value.text) { lineStarts(value.text) }
    val cursorRequester = remember { BringIntoViewRequester() }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 26.dp)) {
        val available = constraints.maxWidth
        val gap = with(density) { 18.dp.roundToPx() }
        val highlighter = remember(colors, engine, cursorLine, sides, measurer, bodyStyle, available, gap) {
            NoteHighlighter(colors, engine, cursorLine, sides) { expression, answer ->
                val left = measurer.measure(expression, bodyStyle, softWrap = false).size.width
                val right = maxOf(with(density) { 48.dp.roundToPx() }, measurer.measure(answer, ResultTextStyle, softWrap = false).size.width)
                left + gap + right > available
            }
        }
        val transformed = remember(value.text, highlighter) { highlighter.filter(AnnotatedString(value.text)) }
        val transformation = remember(transformed, highlighter) {
            VisualTransformation { input ->
                if (input.text == value.text) transformed else highlighter.filter(input)
            }
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = bodyStyle.copy(color = colors.label),
            cursorBrush = SolidColor(colors.tint),
            visualTransformation = transformation,
            onTextLayout = { layout = it },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrectEnabled = false),
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(cursorRequester)
                .heightIn(min = 68.dp)
                .semantics { contentDescription = "Note body" }
                .padding(bottom = 16.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { onFocusChange(it.isFocused) },
            decorationBox = { inner ->
                Box {
                    if (value.text.isEmpty()) {
                        Text(
                            "Write a note or try 12 × 4",
                            style = bodyStyle.copy(color = colors.tertiaryLabel),
                        )
                    }
                    inner()
                }
            },
        )

        // Place results from the actual transformed layout, including any display-only rows.
        val lay = layout
        val mapping = transformed.offsetMapping as AnswerOffsets
        if (lay != null && lay.layoutInput.text == transformed.text) {
            // A keyboard or suggestion row can shrink the viewport after the first focus event.
            if (cursorLine >= 0 && value.selection.collapsed) {
                val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp
                LaunchedEffect(viewportHeight, value.selection, lay, mapping) {
                    val caret = lay.getCursorRect(mapping.originalToTransformed(value.selection.end))
                    val room = with(density) { topInset.toPx() }
                    val margin = with(density) { 32.dp.toPx() }
                    cursorRequester.bringIntoView(
                        caret.copy(top = caret.top - room.coerceAtMost(viewportHeight * .4f), bottom = caret.bottom + margin),
                    )
                }
            }
            starts.forEachIndexed { line, start ->
                val checked = taskState(value.text, start) ?: return@forEachIndexed
                val row = lay.getLineForOffset(mapping.originalToTransformed(start))
                val y = lay.getLineTop(row).roundToInt()
                val rowHeight = with(density) { (lay.getLineBottom(row) - lay.getLineTop(row)).toDp() }
                Box(
                    Modifier.offset { IntOffset(0, y) }.size(32.dp, rowHeight)
                        .toggleable(checked, role = Role.Checkbox) {
                            val toggled = value.text.replaceRange(start + 3, start + 4, if (it) "x" else " ")
                            onValueChange(value.copy(text = toggled))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (checked) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        value.text.substring(start + 6, starts.getOrNull(line + 1)?.minus(1) ?: value.text.length).ifEmpty { "Task" },
                        tint = if (checked) colors.tint else colors.secondaryLabel, modifier = Modifier.size(22.dp))
                }
            }
            sides.forEach { (line, answer) ->
                val start = starts.getOrNull(line) ?: return@forEach
                val end = (starts.getOrNull(line + 1) ?: (value.text.length + 1)) - 1
                if (mapping.isInline(end)) return@forEach
                val offset = mapping.answerOffset(start, end)
                val measuredAnswer = measurer.measure(answer, ResultTextStyle, softWrap = false)
                val top = lay.getLineBaseline(lay.getLineForOffset(offset)) - measuredAnswer.firstBaseline
                Text(
                    answer,
                    style = ResultTextStyle,
                    color = colors.result,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset { IntOffset(0, top.roundToInt()) }
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (measuredAnswer.size.width > available)
                                Modifier.horizontalScroll(rememberScrollState()) else Modifier
                        )
                        .clickable(onClickLabel = "Copy result") { onCopy(answer) }
                        .widthIn(min = 48.dp),
                )
            }
        }
    }
}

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

private val KEYS = listOf("+", "−", "×", "÷", "=", "%", "^", "(", ")", "$", "in", "sum", "grand total", "prev", "#", "//")

/** Floating glass key bar: operators the soft keyboard buries. */
@Composable
private fun KeyboardAccessory(onInsert: (String) -> Unit) {
    val c = IntelliNoteTheme.colors
    val haptics = LocalHapticFeedback.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val visibleKeys = ((maxWidth - 16.dp) / 48.dp).toInt().coerceAtLeast(1)
        val keyWidth = (maxWidth - 16.dp) / visibleKeys
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .toolGlass()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KEYS.forEach { key ->
                val source = remember { MutableInteractionSource() }
                val pressed by source.collectIsPressedAsState()
                Box(
                    Modifier
                        .height(48.dp)
                        .widthIn(min = keyWidth)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (pressed) c.fill else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable(source, indication = null) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onInsert(
                                when (key) {
                                    "−" -> " - "; "×" -> " × "; "÷" -> " / "; "+" -> " + "; "=" -> " ="
                                    "in" -> " in "; "#" -> "# "; "//" -> "// "
                                    else -> key
                                },
                            )
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(key, style = Typo.code.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium), color = if (key in listOf("+", "−", "×", "÷", "=")) c.tint else c.label)
                }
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
    return TextFieldValue(text, selection = TextRange(start + s.length))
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
    private val sides: Map<Int, String>,
    private val needsRow: (AnnotatedString, String) -> Boolean,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val spans = try { engine.highlight(raw) } catch (_: Exception) { emptyList() }
        val syntax = colors.syntax
        val styled = buildAnnotatedString {
            append(raw)
            var line = 0
            var previous = 0
            for (span in spans) {
                if (span.end > raw.length) continue
                when (span.role) {
                    SyntaxRole.HEADER -> {
                        val hashes = raw.substring(span.start, span.end).takeWhile { it == '#' }.length
                        val size = if (hashes == 1) 21.sp else 18.sp
                        addStyle(SpanStyle(fontFamily = GeistSans, fontWeight = FontWeight.Bold, fontSize = size, letterSpacing = (-0.3).sp, color = colors.label), span.start, span.end)
                        for (i in previous until span.start) if (raw[i] == '\n') line++
                        previous = span.start
                        val headerLine = line
                        val marker = if (headerLine == cursorLine) {
                            SpanStyle(color = colors.tertiaryLabel)
                        } else {
                            // Hidden: near-zero size and fully transparent, so the layout stays put.
                            SpanStyle(color = androidx.compose.ui.graphics.Color.Transparent, fontSize = 0.1.sp)
                        }
                        addStyle(marker, span.start, span.start + hashes + if (headerLine != cursorLine && raw.getOrNull(span.start + hashes) == ' ') 1 else 0)
                    }
                    SyntaxRole.COMMENT -> addStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.label), span.start, span.end)
                    SyntaxRole.LABEL -> addStyle(SpanStyle(color = colors.secondaryLabel), span.start, span.end)
                    SyntaxRole.VARIABLE -> addStyle(SpanStyle(color = syntax.variable), span.start, span.end)
                    SyntaxRole.DEFINITION -> addStyle(SpanStyle(color = syntax.variable, fontWeight = FontWeight.Bold), span.start, span.end)
                    else -> Unit
                }
            }
            applyMarkdown(raw, cursorLine, colors)
        }
        val starts = lineStarts(raw)
        val inserts = sides.mapNotNull { (line, answer) ->
            val start = starts.getOrNull(line) ?: return@mapNotNull null
            val end = (starts.getOrNull(line + 1) ?: (raw.length + 1)) - 1
            val source = raw.substring(start, end)
            when {
                source.trimEnd().endsWith("=") -> end to (if (source.endsWith("=")) " $answer" else answer)
                needsRow(styled.subSequence(start, end), answer) -> end to "\n"
                else -> null
            }
        }.sortedBy { it.first }
        val mapping = AnswerOffsets(inserts.map { it.first }, inserts.map { it.second })
        val display = if (inserts.isEmpty()) styled else buildAnnotatedString {
            var from = 0
            for ((end, extra) in inserts) {
                append(styled.subSequence(from, end))
                if (extra == "\n") append(extra) else {
                    pushStyle(ResultTextStyle.toSpanStyle().copy(color = colors.result))
                    append(extra)
                    pop()
                }
                from = end
            }
            append(styled.subSequence(from, raw.length))
        }
        return TransformedText(display, mapping)
    }
}

/** Generated answers belong to the preceding equals sign. Enter, Backspace and selection
 * still operate on the user's source. Display-only line breaks leave the caret before them. */
internal class AnswerOffsets(
    private val ends: List<Int>,
    private val extras: List<String> = ends.map { "\n" },
) : OffsetMapping {
    private val added = extras.runningFold(0) { count, extra -> count + extra.length }
    private val positions = ends.mapIndexed { i, end -> end + added[i] }
    fun isInline(end: Int) = ends.binarySearch(end).let { it >= 0 && extras[it] != "\n" }

    override fun originalToTransformed(offset: Int): Int {
        val i = ends.binarySearch(offset)
        val count = when {
            i < 0 -> -i - 1
            extras[i] == "\n" -> i
            else -> i + 1
        }
        return offset + added[count]
    }

    override fun transformedToOriginal(offset: Int): Int {
        val i = positions.binarySearch(offset)
        if (i >= 0) return ends[i]
        val count = -i - 1
        return maxOf(offset - added[count], ends.getOrNull(count - 1) ?: 0)
    }
    fun answerOffset(start: Int, end: Int) =
        if (ends.binarySearch(end) >= 0) originalToTransformed(end) + 1 else originalToTransformed(start)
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
            .height(48.dp)
            .toolGlass()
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

internal fun withResults(text: String, results: Map<Int, String>): String =
    text.split('\n').mapIndexed { i, line ->
        val answer = results[i] ?: return@mapIndexed line
        val expression = line.trimEnd()
        if (expression.endsWith("=")) "$expression $answer" else "$expression = $answer"
    }.joinToString("\n")

private fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, null))
}
