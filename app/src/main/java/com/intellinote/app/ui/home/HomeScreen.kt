package com.intellinote.app.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarData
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intellinote.app.data.Pad
import com.intellinote.app.ui.components.GlassCircleButton
import com.intellinote.app.ui.components.GlassPrimaryButton
import com.intellinote.app.ui.components.GlassSearchField
import com.intellinote.app.ui.components.Hairline
import com.intellinote.app.ui.components.Ios
import com.intellinote.app.ui.components.IosEmptyState
import com.intellinote.app.ui.components.IosInsetGroup
import com.intellinote.app.ui.components.IosMenu
import com.intellinote.app.ui.components.IosMenuItem
import com.intellinote.app.ui.components.IosSectionHeader
import com.intellinote.app.ui.components.ProvideGlass
import com.intellinote.app.ui.components.ScrollEdgeFade
import com.intellinote.app.ui.components.SquareAndPencil
import com.intellinote.app.ui.components.UpdateBanner
import com.intellinote.app.update.UpdateState
import com.intellinote.app.ui.components.glass
import com.intellinote.app.ui.components.glassSource
import com.intellinote.app.ui.components.highlight
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val DAY_MS = 86_400_000L


@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenPad: (Long) -> Unit,
    onNewPad: () -> Unit,
    onOpenSettings: () -> Unit,
    update: UpdateState = UpdateState(),
    onUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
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
    // One list, most recently edited first; pinned notes stay on top (also by date).
    val notes = remember(pads) {
        pads.sortedWith(compareByDescending<Pad> { it.pinned }.thenByDescending { it.updatedAt })
    }

    val focusManager = LocalFocusManager.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val listState = rememberLazyListState()
    val titleVisible by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }
    val inlineTitleAlpha by animateFloatAsState(if (titleVisible) 1f else 0f, tween(160), label = "inlineTitle")

    // Search collapses to a glass circle while the user scrolls down, and expands on scroll up.
    val scrollingDown = remember { mutableStateOf(false) }
    val nestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -6f) scrollingDown.value = true
                else if (available.y > 6f) scrollingDown.value = false
                return Offset.Zero
            }
        }
    }
    // Always expanded at the top of the list or while a query is being typed.
    val searchCollapsed = scrollingDown.value && query.isEmpty() && listState.canScrollBackward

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

    ProvideGlass {
        Box(
            Modifier
                .fillMaxSize()
                .nestedScroll(nestedScroll)
                .background(colors.groupedBackground),
        ) {
            // Content: scrolls underneath the floating glass chrome.
            Box(Modifier.fillMaxSize().glassSource().background(colors.groupedBackground)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = statusTop + 56.dp,
                        bottom = navBottom + 96.dp,
                    ),
                ) {
                    item(key = "title") { TitleRow(total) }
                    if (update.available != null && !update.dismissed && !searching) {
                        item(key = "update") {
                            UpdateBanner(
                                state = update,
                                onUpdate = onUpdate,
                                onDismiss = onDismissUpdate,
                                modifier = Modifier.padding(top = 8.dp).animateItem(),
                            )
                        }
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
                        groupByDate(notes, today).forEach { section ->
                            item(key = "hdr-${section.title}") { IosSectionHeader(section.title) }
                            item(key = "grp-${section.title}") {
                                NoteGroup(
                                    pads = section.pads,
                                    query = query,
                                    today = today,
                                    is24h = is24h,
                                    modifier = Modifier.padding(bottom = 4.dp).animateItem(),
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

            // Top overlay: scroll-edge fade, inline title once the large title scrolls away, Settings.
            ScrollEdgeFade(top = true, height = statusTop + 64.dp, modifier = Modifier.align(Alignment.TopCenter))
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = statusTop)
                    .padding(horizontal = 16.dp)
                    .height(56.dp),
            ) {
                Text(
                    "IntelliNote",
                    style = IosType.headline,
                    color = colors.label,
                    modifier = Modifier.align(Alignment.Center).alpha(inlineTitleAlpha),
                )
            }

            // Bottom overlay: scroll-edge fade, search field, compose / cancel, and the snackbar.
            ScrollEdgeFade(top = false, height = navBottom + 96.dp, modifier = Modifier.align(Alignment.BottomCenter))
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Settings sits at the bottom, within thumb reach, beside search.
                GlassCircleButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    onClick = onOpenSettings,
                    size = 48.dp,
                )
                GlassSearchField(
                    query = query,
                    onQueryChange = viewModel::onQueryChange,
                    collapsed = searchCollapsed,
                    onExpand = { scrollingDown.value = false },
                    modifier = Modifier.weight(1f, fill = !searchCollapsed),
                )
                if (searchCollapsed) Spacer(Modifier.weight(1f))
                if (query.isNotEmpty()) {
                    GlassCircleButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Cancel search",
                        onClick = {
                            viewModel.onQueryChange("")
                            focusManager.clearFocus()
                        },
                        size = 48.dp,
                    )
                } else {
                    GlassPrimaryButton(
                        icon = SquareAndPencil,
                        contentDescription = "New note",
                        onClick = onNewPad,
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 76.dp),
            ) { data -> GlassSnackbar(data) }
        }
    }
}

/** Liquid Glass snackbar: a floating glass capsule with an accent "Undo" action. */
@Composable
private fun GlassSnackbar(data: SnackbarData) {
    val colors = IntelliNoteTheme.colors
    Box(
        Modifier
            .padding(horizontal = 16.dp)
            .glass(RoundedCornerShape(percent = 50))
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(data.visuals.message, style = IosType.subheadline, color = colors.label)
            data.visuals.actionLabel?.let { label ->
                Text(
                    label,
                    style = IosType.headline,
                    color = colors.tint,
                    modifier = Modifier.clickable { data.performAction() },
                )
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

    // Inside the inset group, so the swipe background is clipped by the rounded card.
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (hasTitle) highlight(pad.title, query, colors.tint) else AnnotatedString("New Note"),
                        style = IosType.headline,
                        color = colors.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (pad.pinned) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = colors.orange,
                            modifier = Modifier.size(15.dp).rotate(45f),
                        )
                    }
                }
                val detail = buildAnnotatedString {
                    // timestamps are numbers → mono
                    withStyle(SpanStyle(fontFamily = com.intellinote.app.ui.theme.GeistMono, fontSize = 14.sp, fontFeatureSettings = "tnum")) {
                        append(rowDate(pad.updatedAt, today, is24h))
                    }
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


/** Epoch day in the device's local time zone. */
private fun localDay(millis: Long): Long =
    Math.floorDiv(millis + TimeZone.getDefault().getOffset(millis), DAY_MS)

/** A heading and the notes under it on the home list. */
internal data class NoteSection(val title: String, val pads: List<Pad>)

/**
 * Groups the (already sorted) notes like iOS Notes: Pinned first, then Today, Yesterday,
 * Previous 7 Days, Previous 30 Days, and one section per month after that.
 */
internal fun groupByDate(pads: List<Pad>, today: Long, locale: Locale = Locale.getDefault()): List<NoteSection> {
    val sections = LinkedHashMap<String, MutableList<Pad>>()
    fun add(title: String, pad: Pad) = sections.getOrPut(title) { mutableListOf() }.add(pad)
    for (pad in pads) {
        when {
            pad.pinned -> add("Pinned", pad)
            else -> {
                val days = today - localDay(pad.updatedAt)
                val title = when {
                    days <= 0 -> "Today"
                    days == 1L -> "Yesterday"
                    days < 7 -> "Previous 7 Days"
                    days < 30 -> "Previous 30 Days"
                    else -> SimpleDateFormat("LLLL yyyy", locale).format(Date(pad.updatedAt))
                }
                add(title, pad)
            }
        }
    }
    return sections.map { (title, list) -> NoteSection(title, list) }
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


/** Large title "IntelliNote" with the note count set on the same baseline, at the trailing edge. */
@Composable
private fun TitleRow(total: Int) {
    val colors = IntelliNoteTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Ios.Margin, end = Ios.Margin + 4.dp, top = 2.dp, bottom = 4.dp),
    ) {
        Text(
            "IntelliNote",
            style = IosType.largeTitle,
            color = colors.label,
            modifier = Modifier.weight(1f).alignByBaseline(),
        )
        Text(
            total.toString(),
            style = com.intellinote.app.ui.theme.Typo.display.copy(fontSize = 30.sp),
            color = colors.secondaryLabel,
            modifier = Modifier.alignByBaseline().semantics { contentDescription = if (total == 1) "1 note" else "$total notes" },
        )
    }
}
