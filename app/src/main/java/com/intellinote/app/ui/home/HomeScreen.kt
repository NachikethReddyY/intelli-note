package com.intellinote.app.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intellinote.app.data.Pad
import com.intellinote.app.ui.components.Hairline
import com.intellinote.app.ui.components.IosEmptyState
import com.intellinote.app.ui.components.IosIconButton
import com.intellinote.app.ui.components.IosInsetGroup
import com.intellinote.app.ui.components.IosLargeTitle
import com.intellinote.app.ui.components.IosMenu
import com.intellinote.app.ui.components.IosMenuItem
import com.intellinote.app.ui.components.IosNavBar
import com.intellinote.app.ui.components.IosProminentHeader
import com.intellinote.app.ui.components.IosSearchField
import com.intellinote.app.ui.components.IosSectionHeader
import com.intellinote.app.ui.components.IosToolbar
import com.intellinote.app.ui.components.SquareAndPencil
import com.intellinote.app.ui.components.highlight
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val DAY_MS = 86_400_000L

private class NoteSection(val key: String, val title: String, val pads: List<Pad>)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenPad: (Long) -> Unit,
    onNewPad: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = IntelliNoteTheme.colors
    val query by viewModel.query.collectAsStateWithLifecycle()
    val pads by viewModel.pads.collectAsStateWithLifecycle()
    val loaded by viewModel.loaded.collectAsStateWithLifecycle()
    val total by viewModel.totalCount.collectAsStateWithLifecycle()

    val searching = query.isNotBlank()
    val now = System.currentTimeMillis()
    val today = localDay(now)
    val is24h = android.text.format.DateFormat.is24HourFormat(LocalContext.current)
    val sections = remember(pads, today) { buildSections(pads, now) }

    val listState = rememberLazyListState()
    val titleVisible by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }
    val scrolled by remember { derivedStateOf { listState.canScrollBackward } }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun deletePad(pad: Pad) {
        viewModel.delete(pad)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Note deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.groupedBackground,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            IosNavBar(
                title = "Notes",
                titleVisible = titleVisible,
                scrolled = scrolled,
                trailing = {
                    IosIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                    )
                },
            )
        },
        bottomBar = {
            IosToolbar(
                center = {
                    Text(
                        text = countLabel(total),
                        style = IosType.caption1,
                        color = colors.label,
                    )
                },
                trailing = {
                    IosIconButton(
                        icon = SquareAndPencil,
                        contentDescription = "New note",
                        onClick = onNewPad,
                    )
                },
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(14.dp),
                    containerColor = colors.label,
                    contentColor = colors.background,
                    actionContentColor = colors.tint,
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            ),
        ) {
            item(key = "title") { IosLargeTitle("Notes") }
            item(key = "search") {
                IosSearchField(
                    query = query,
                    onQueryChange = viewModel::onQueryChange,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            if (searching) {
                if (pads.isNotEmpty()) {
                    item(key = "top-hits") { IosSectionHeader("Top Hits") }
                    item(key = "results") {
                        NoteGroup(
                            pads = pads,
                            query = query,
                            today = today,
                            is24h = is24h,
                            modifier = Modifier.animateItem(),
                            onOpen = { onOpenPad(it.id) },
                            onTogglePin = viewModel::togglePin,
                            onDuplicate = viewModel::duplicate,
                            onDelete = ::deletePad,
                        )
                    }
                }
            } else {
                sections.forEach { section ->
                    item(key = "header-${section.key}") {
                        IosProminentHeader(section.title)
                    }
                    item(key = "group-${section.key}") {
                        NoteGroup(
                            pads = section.pads,
                            query = query,
                            today = today,
                            is24h = is24h,
                            modifier = Modifier.animateItem(),
                            onOpen = { onOpenPad(it.id) },
                            onTogglePin = viewModel::togglePin,
                            onDuplicate = viewModel::duplicate,
                            onDelete = ::deletePad,
                        )
                    }
                }
            }

            if (loaded && pads.isEmpty()) {
                item(key = "empty") {
                    if (searching) {
                        IosEmptyState(
                            title = "No Results",
                            message = "Check the spelling or try a new search.",
                            icon = Icons.Rounded.Search,
                        )
                    } else {
                        IosEmptyState(
                            title = "No Notes",
                            message = "Tap the compose button to start a note. Every line can do math.",
                            icon = SquareAndPencil,
                        )
                    }
                }
            }
        }
    }
}

/** One inset-grouped card holding a run of rows, with hairlines between them. */
@Composable
private fun NoteGroup(
    pads: List<Pad>,
    query: String,
    today: Long,
    is24h: Boolean,
    modifier: Modifier,
    onOpen: (Pad) -> Unit,
    onTogglePin: (Pad) -> Unit,
    onDuplicate: (Pad) -> Unit,
    onDelete: (Pad) -> Unit,
) {
    IosInsetGroup(modifier = modifier) {
        pads.forEachIndexed { index, pad ->
            key(pad.id) {
                NoteRow(
                    pad = pad,
                    query = query,
                    today = today,
                    is24h = is24h,
                    onOpen = { onOpen(pad) },
                    onTogglePin = { onTogglePin(pad) },
                    onDuplicate = { onDuplicate(pad) },
                    onDelete = { onDelete(pad) },
                )
            }
            if (index < pads.lastIndex) Hairline(inset = 16.dp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun NoteRow(
    pad: Pad,
    query: String,
    today: Long,
    is24h: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = IntelliNoteTheme.colors
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    var menuOpen by remember { mutableStateOf(false) }
    val currentDelete by rememberUpdatedState(onDelete)
    val currentPin by rememberUpdatedState(onTogglePin)

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                // Keep the row dismissed until the ViewModel removes it (Undo restores it).
                SwipeToDismissBoxValue.EndToStart -> {
                    currentDelete()
                    true
                }
                // Pin toggle does not remove the row: snap back.
                SwipeToDismissBoxValue.StartToEnd -> {
                    currentPin()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = Modifier.fillMaxWidth(),
        backgroundContent = { SwipeBackground(dismissState.dismissDirection) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (pressed) colors.fill.compositeOver(colors.cell) else colors.cell)
                .combinedClickable(
                    interactionSource = source,
                    indication = null,
                    onClick = onOpen,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    },
                )
                .padding(horizontal = 16.dp, vertical = 11.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val hasTitle = pad.title.isNotEmpty()
                Text(
                    text = if (hasTitle) highlight(pad.title, query, colors.tint) else AnnotatedString("New Note"),
                    style = IosType.headline,
                    color = colors.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val detail = buildAnnotatedString {
                    append(rowDate(pad.updatedAt, today, is24h))
                    append("  ")
                    if (pad.preview.isEmpty()) {
                        withStyle(SpanStyle(color = colors.tertiaryLabel)) { append("No additional text") }
                    } else {
                        append(highlight(pad.preview, query, colors.tint))
                    }
                }
                Text(
                    text = detail,
                    style = IosType.subheadline,
                    color = colors.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IosMenu(
                expanded = menuOpen,
                onDismiss = { menuOpen = false },
                items = listOf(
                    IosMenuItem(
                        title = if (pad.pinned) "Unpin Note" else "Pin Note",
                        icon = Icons.Outlined.PushPin,
                        onClick = onTogglePin,
                    ),
                    IosMenuItem(
                        title = "Duplicate",
                        icon = Icons.Outlined.ContentCopy,
                        onClick = onDuplicate,
                    ),
                    IosMenuItem(
                        title = "Delete",
                        icon = Icons.Outlined.Delete,
                        destructive = true,
                        onClick = onDelete,
                    ),
                ),
            )
        }
    }
}

/** Coloured swipe action revealed behind a row: red delete (right to left), orange pin (left to right). */
@Composable
private fun SwipeBackground(direction: SwipeToDismissBoxValue) {
    if (direction == SwipeToDismissBoxValue.Settled) return
    val colors = IntelliNoteTheme.colors
    val (color, icon, alignment) = if (direction == SwipeToDismissBoxValue.EndToStart) {
        Triple(colors.red, Icons.Rounded.Delete, Alignment.CenterEnd)
    } else {
        Triple(colors.orange, Icons.Rounded.PushPin, Alignment.CenterStart)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color)
            .padding(horizontal = 20.dp),
        contentAlignment = alignment,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Grouping and formatting

private fun buildSections(pads: List<Pad>, now: Long): List<NoteSection> {
    val sections = mutableListOf<NoteSection>()
    val pinned = pads.filter { it.pinned }
    if (pinned.isNotEmpty()) sections += NoteSection("pinned", "Pinned", pinned)
    pads.filterNot { it.pinned }
        .groupBy { sectionTitle(it.updatedAt, now) }
        .forEach { (title, group) -> sections += NoteSection("date-$title", title, group) }
    return sections
}

/** Epoch day in the device's local time zone. */
private fun localDay(millis: Long): Long =
    Math.floorDiv(millis + TimeZone.getDefault().getOffset(millis), DAY_MS)

private fun sectionTitle(updatedAt: Long, now: Long): String {
    val days = localDay(now) - localDay(updatedAt)
    return when {
        days <= 0 -> "Today"
        days == 1L -> "Yesterday"
        days <= 7 -> "Previous 7 Days"
        days <= 30 -> "Previous 30 Days"
        else -> monthTitle(updatedAt, now)
    }
}

private fun monthTitle(updatedAt: Long, now: Long): String {
    val locale = Locale.getDefault()
    val month = SimpleDateFormat("LLLL", locale)
        .format(Date(updatedAt))
        .replaceFirstChar { it.titlecase(locale) }
    val year = Calendar.getInstance().apply { timeInMillis = updatedAt }.get(Calendar.YEAR)
    val thisYear = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.YEAR)
    return if (year == thisYear) month else "$month $year"
}

/** Row date as in iOS Notes: time today, "Yesterday", weekday within a week, else a short date. */
private fun rowDate(updatedAt: Long, today: Long, is24h: Boolean): String {
    val locale = Locale.getDefault()
    val date = Date(updatedAt)
    val days = today - localDay(updatedAt)
    return when {
        days <= 0 -> SimpleDateFormat(if (is24h) "HH:mm" else "h:mm a", locale).format(date)
        days == 1L -> "Yesterday"
        days < 7 -> SimpleDateFormat("EEEE", locale).format(date)
        else -> DateFormat.getDateInstance(DateFormat.SHORT, locale).format(date)
    }
}

private fun countLabel(total: Int): String = if (total == 1) "1 Note" else "$total Notes"
