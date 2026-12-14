package com.intellinote.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.intellinote.app.data.FolderEntity
import com.intellinote.app.data.Pad
import com.intellinote.app.ui.components.IosMenu
import com.intellinote.app.ui.components.IosMenuItem
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FolderSheet(
    model: HomeViewModel,
    folders: List<FolderEntity>,
    selected: Long?,
    note: Pad?,
    close: () -> Unit,
) {
    val c = IntelliNoteTheme.colors
    var editing by remember { mutableStateOf<FolderEntity?>(null) }
    var deleting by remember { mutableStateOf<FolderEntity?>(null) }
    val current = if (note == null) selected else note.folderId
    fun select(id: Long?) {
        if (note == null) model.selectFolder(id) else model.move(note.id, id)
        close()
    }
    ModalBottomSheet(onDismissRequest = close, containerColor = c.cell) {
        Column(Modifier.padding(horizontal = 22.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
            Text(if (note == null) "Folders" else "Move note", style = IosType.title1, color = c.label)
            Spacer(Modifier.height(16.dp))
            LazyColumn(Modifier.weight(1f, fill = false)) {
                item {
                    FolderChoice(if (note == null) "All notes" else "No folder", current == null) { select(null) }
                }
                items(folders, key = { it.id }) { folder ->
                    var menu by remember { mutableStateOf(false) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            FolderChoice(folder.name, current == folder.id) { select(folder.id) }
                        }
                        if (note == null) Box {
                            IconButton(onClick = { menu = true }) {
                                Icon(Icons.Outlined.MoreHoriz, "Manage ${folder.name}", tint = c.secondaryLabel)
                            }
                            IosMenu(menu, { menu = false }, listOf(
                                IosMenuItem("Rename") { editing = folder },
                                IosMenuItem("Delete folder", destructive = true) { deleting = folder },
                            ))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().clickable { editing = FolderEntity(name = "") }.heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.CreateNewFolder, null, tint = c.tint)
                Text("New folder", style = IosType.headline, color = c.tint)
            }
        }
    }
    editing?.let { folder ->
        var name by remember(folder) { mutableStateOf(folder.name) }
        val valid = name.isNotBlank() && folders.none { it.id != folder.id && it.name.equals(name.trim(), true) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (folder.id == 0L) "New folder" else "Rename folder") },
            text = {
                OutlinedTextField(name, { name = it.take(64) }, singleLine = true,
                    label = { Text("Folder name") }, isError = name.isNotBlank() && !valid)
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = {
                    model.saveFolder(folder.id.takeUnless { it == 0L }, name, note?.id)
                    close()
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }
    deleting?.let { folder ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${folder.name}?") },
            text = { Text("Your notes will stay in All notes.") },
            confirmButton = { TextButton(onClick = { model.deleteFolder(folder.id); deleting = null }) { Text("Delete folder", color = c.red) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun FolderChoice(name: String, selected: Boolean, onSelect: () -> Unit) {
    val c = IntelliNoteTheme.colors
    Row(Modifier.fillMaxWidth().clickable(onClick = onSelect).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = if (selected) IosType.headline else IosType.body, color = c.label, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Rounded.Check, "Selected", tint = c.tint)
    }
}
