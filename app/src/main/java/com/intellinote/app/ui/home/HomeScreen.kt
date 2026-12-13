package com.intellinote.app.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intellinote.app.data.Pad
import com.intellinote.app.ui.common.relativeTime
import com.intellinote.app.ui.components.EmptyState
import com.intellinote.app.ui.components.SearchField
import com.intellinote.app.ui.components.SectionLabel
import com.intellinote.app.ui.components.highlight
import com.intellinote.app.ui.theme.AppTypography
import com.intellinote.app.ui.theme.IntelliNoteTheme
import kotlinx.coroutines.launch

private const val WIDE_BREAKPOINT_DP = 600
private val CardShape = RoundedCornerShape(16.dp)
private val FullLine: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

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
    val pinned = remember(pads) { pads.filter { it.pinned } }
    val others = remember(pads) { pads.filterNot { it.pinned } }
    val columns = if (LocalConfiguration.current.screenWidthDp >= WIDE_BREAKPOINT_DP) 2 else 1
    val listState = rememberLazyGridState()
    val fabExpanded by remember { derivedStateOf { !listState.canScrollBackward } }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    fun deletePad(pad: Pad) {
        viewModel.delete(pad)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Pad deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.paper,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewPad,
                expanded = fabExpanded,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New pad", style = AppTypography.labelLarge) },
                containerColor = colors.ink,
                contentColor = colors.paper,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Header: wordmark, count and settings. Stays put while the list scrolls under it.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Intelli Note",
                        style = AppTypography.headlineMedium,
                        color = colors.ink,
                    )
                    Text(
                        text = countLabel(total),
                        style = AppTypography.bodySmall,
                        color = colors.inkMuted,
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = colors.inkMuted,
                    )
                }
            }

            SearchField(
                query = query,
                onQueryChange = { viewModel.onQueryChange(it) },
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (searching) {
                    if (loaded && pads.isNotEmpty()) {
                        item(key = "results-count", span = FullLine) {
                            Text(
                                text = resultsLabel(pads.size),
                                style = AppTypography.labelMedium,
                                color = colors.inkFaint,
                                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                            )
                        }
                    }
                    padItems(
                        pads = pads,
                        query = query,
                        onOpen = { onOpenPad(it.id) },
                        onTogglePin = viewModel::togglePin,
                        onDuplicate = viewModel::duplicate,
                        onDelete = ::deletePad,
                    )
                } else {
                    if (pinned.isNotEmpty()) {
                        item(key = "label-pinned", span = FullLine) {
                            SectionLabel(
                                text = "Pinned",
                                modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                            )
                        }
                        padItems(
                            pads = pinned,
                            query = query,
                            onOpen = { onOpenPad(it.id) },
                            onTogglePin = viewModel::togglePin,
                            onDuplicate = viewModel::duplicate,
                            onDelete = ::deletePad,
                        )
                    }
                    if (others.isNotEmpty()) {
                        item(key = "label-notes", span = FullLine) {
                            SectionLabel(
                                text = "Notes",
                                modifier = Modifier.padding(start = 4.dp, top = if (pinned.isEmpty()) 0.dp else 12.dp),
                            )
                        }
                        padItems(
                            pads = others,
                            query = query,
                            onOpen = { onOpenPad(it.id) },
                            onTogglePin = viewModel::togglePin,
                            onDuplicate = viewModel::duplicate,
                            onDelete = ::deletePad,
                        )
                    }
                }

                if (loaded && pads.isEmpty()) {
                    item(key = "empty", span = FullLine) {
                        if (searching) {
                            EmptyState(
                                title = "No matches",
                                message = "Try another word.",
                                icon = Icons.Rounded.SearchOff,
                            )
                        } else {
                            EmptyState(
                                title = "Nothing here yet",
                                message = "Tap New pad to start a note — every line can do math.",
                                icon = Icons.Rounded.Edit,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LazyGridScope.padItems(
    pads: List<Pad>,
    query: String,
    onOpen: (Pad) -> Unit,
    onTogglePin: (Pad) -> Unit,
    onDuplicate: (Pad) -> Unit,
    onDelete: (Pad) -> Unit,
) {
    items(items = pads, key = { it.id }, contentType = { "pad" }) { pad ->
        SwipeablePadCard(
            pad = pad,
            query = query,
            modifier = Modifier.animateItem(),
            onOpen = { onOpen(pad) },
            onTogglePin = { onTogglePin(pad) },
            onDuplicate = { onDuplicate(pad) },
            onDelete = { onDelete(pad) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeablePadCard(
    pad: Pad,
    query: String,
    modifier: Modifier,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = IntelliNoteTheme.colors
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.error.copy(alpha = 0.12f), CardShape)
                    .padding(end = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete",
                    tint = colors.error,
                )
            }
        },
    ) {
        PadCard(
            pad = pad,
            query = query,
            onOpen = onOpen,
            onTogglePin = onTogglePin,
            onDuplicate = onDuplicate,
            onDelete = onDelete,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PadCard(
    pad: Pad,
    query: String,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = IntelliNoteTheme.colors
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }

    val hasTitle = pad.title.isNotEmpty()
    val titleText: AnnotatedString = if (hasTitle) highlight(pad.title, query, colors.result) else AnnotatedString("Untitled")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceRaised, CardShape)
            .border(1.dp, colors.divider, CardShape)
            .combinedClickable(
                onClick = onOpen,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuOpen = true
                },
            )
            .padding(16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = titleText,
                style = AppTypography.titleMedium,
                color = if (hasTitle) colors.ink else colors.inkFaint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (pad.preview.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = highlight(pad.preview, query, colors.result),
                    style = AppTypography.bodyMedium,
                    color = colors.inkMuted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = relativeTime(pad.updatedAt),
                    style = AppTypography.labelSmall,
                    color = colors.inkFaint,
                )
                Spacer(Modifier.weight(1f))
                if (pad.pinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pinned",
                        tint = colors.pin,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            containerColor = colors.surfaceRaised,
        ) {
            DropdownMenuItem(
                text = { Text(if (pad.pinned) "Unpin" else "Pin", color = colors.ink) },
                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = colors.inkMuted) },
                onClick = {
                    menuOpen = false
                    onTogglePin()
                },
            )
            DropdownMenuItem(
                text = { Text("Duplicate", color = colors.ink) },
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.inkMuted) },
                onClick = {
                    menuOpen = false
                    onDuplicate()
                },
            )
            DropdownMenuItem(
                text = { Text("Delete", color = colors.error) },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.error) },
                onClick = {
                    menuOpen = false
                    onDelete()
                },
            )
        }
    }
}

private fun countLabel(total: Int): String = when (total) {
    0 -> "No pads yet"
    1 -> "1 pad"
    else -> "$total pads"
}

private fun resultsLabel(count: Int): String = if (count == 1) "1 result" else "$count results"
