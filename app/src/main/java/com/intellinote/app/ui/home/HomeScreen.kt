package com.intellinote.app.ui.home

import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.ui.unit.sp
import com.intellinote.app.ui.theme.GeistSerif
import com.intellinote.app.ui.theme.Typo
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intellinote.app.data.Pad
import com.intellinote.app.ui.components.GlassCapsuleItem
import com.intellinote.app.ui.components.toolGlass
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
import com.intellinote.app.ui.components.glass
import com.intellinote.app.ui.components.glassBlur
import com.intellinote.app.ui.components.glassSource
import com.intellinote.app.ui.components.highlight
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import com.intellinote.app.update.UpdateState
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.launch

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
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderId by viewModel.folder.collectAsStateWithLifecycle()
    val currentFolder = folders.find { it.id == folderId }
    var showFolders by remember { mutableStateOf(false) }
    var moveNote by remember { mutableStateOf<Pad?>(null) }
    if (showFolders || moveNote != null) {
        FolderSheet(viewModel, folders, folderId, moveNote) {
            showFolders = false
            moveNote = null
        }
    }

    var searchFocused by remember { mutableStateOf(false) }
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
    val density = LocalDensity.current
    val titleVisible by remember(density) {
        val threshold = with(density) { 44.dp.roundToPx() }
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > threshold }
    }
    LaunchedEffect(query, folderId) {
        listState.scrollToItem(0)
    }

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
                .background(colors.groupedBackground),
        ) {
            // Content: scrolls underneath the floating glass chrome.
            Box(Modifier.fillMaxSize().glassSource().background(colors.groupedBackground).imePadding()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = statusTop + 28.dp,
                        bottom = navBottom + 96.dp,
                    ),
                ) {
                    item(key = "title") {
                        TitleRow(if (searching) "Results" else "Inteli Note", pads.size)
                        Row(
                            Modifier.padding(start = 12.dp).clip(RoundedCornerShape(16.dp))
                                .clickable { showFolders = true }.padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(currentFolder?.name ?: "All notes", style = IosType.callout,
                                color = colors.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false))
                            Icon(Icons.Rounded.ExpandMore, "Folders", tint = colors.secondaryLabel, modifier = Modifier.size(20.dp))
                        }
                    }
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
                            item(key = "gap") { Spacer(Modifier.height(18.dp)) }
                            item(key = "results") {
                                NoteGroup(
                                    pads = pads,
                                    query = query,
                                    today = today,
                                    is24h = is24h,
                                    modifier = Modifier.animateItem(),
                                    onOpen = { onOpenPad(it.id) },
                                    onTogglePin = viewModel::togglePin,
                                    onMove = { moveNote = it },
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
                                    onMove = { moveNote = it },
                                    onDuplicate = viewModel::duplicate,
                                    onDelete = ::deletePad,
                                )
                            }
                        }
                    }

                    if (loaded && pads.isEmpty() && !searching) {
                        item(key = "empty-folder") {
                            IosEmptyState(
                                title = "No notes yet",
                                message = "Tap compose to start writing.",
                            )
                        }
                    }
                    if (loaded && pads.isEmpty() && searching) {
                        item(key = "empty") {
                            IosEmptyState(
                                title = "No matches",
                                message = "Try a different word or check the spelling.",
                                icon = Icons.Rounded.Search,
                            )
                        }
                    }
                }
            }

            if (titleVisible) {
                Box(Modifier.fillMaxWidth().height(statusTop + 48.dp).glassBlur().padding(top = statusTop),
                    contentAlignment = Alignment.Center) {
                    Text(currentFolder?.name ?: if (searching) "Results" else "Inteli Note",
                        style = IosType.headline, color = colors.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Bottom overlay: scroll-edge fade, search field, compose / cancel, and the snackbar.
            ScrollEdgeFade(top = false, height = navBottom + 96.dp, modifier = Modifier.align(Alignment.BottomCenter))
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .toolGlass().padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!searchFocused && query.isEmpty()) {
                    GlassCapsuleItem(Icons.Outlined.Settings, "Settings", onOpenSettings, tint = colors.tint)
                }
                GlassSearchField(query, viewModel::onQueryChange, { searchFocused = it }, Modifier.weight(1f))
                if (searchFocused || query.isNotEmpty()) {
                    Text(
                        "Cancel", style = IosType.headline, color = colors.tint,
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .clickable {
                                viewModel.onQueryChange("")
                                focusManager.clearFocus()
                            }
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                    )
                } else {
                    GlassPrimaryButton(
                        icon = SquareAndPencil,
                        contentDescription = "New note",
                        onClick = onNewPad,
                        size = 48.dp,
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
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
    onMove: (Pad) -> Unit,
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
                    onMove = { onMove(pad) },
                    onDuplicate = { onDuplicate(pad) },
                    onDelete = { onDelete(pad) },
                )
            }
            if (index < pads.lastIndex) Hairline(inset = 18.dp)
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
    onMove: () -> Unit,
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
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        highlight(pad.title.ifEmpty { "New Note" }, query, colors.tint),
                        style = IosType.headline, color = colors.label, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                    )
                    Text(rowDate(pad.updatedAt, today, is24h), style = IosType.caption1, color = colors.secondaryLabel)
                }
                Text(
                    highlight(pad.preview.ifEmpty { "No additional text" }, query, colors.tint),
                    style = IosType.subheadline, color = colors.secondaryLabel,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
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
                        title = "Move to folder",
                        icon = Icons.Outlined.Folder,
                        onClick = onMove,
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


@Composable
private fun TitleRow(title: String, total: Int) {
    val c = IntelliNoteTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
        Text(
            title, style = IosType.largeTitle.copy(fontFamily = GeistSerif, fontSize = 40.sp, lineHeight = 48.sp),
            color = c.label, modifier = Modifier.weight(1f).alignByBaseline().semantics { heading() },
        )
        Row(
            Modifier.alignByBaseline().clearAndSetSemantics { contentDescription = if (total == 1) "1 note" else "$total notes" },
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(total.toString(), style = Typo.display, color = c.secondaryLabel, modifier = Modifier.alignByBaseline())
            Text(if (total == 1) "note" else "notes", style = IosType.footnote,
                color = c.secondaryLabel, modifier = Modifier.alignByBaseline())
        }
    }
}
