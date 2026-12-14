package com.intellinote.app.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.intellinote.app.ui.components.*
import com.intellinote.app.ui.media.MediaAction
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FormatButton(onFormat: (Format) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val c = IntelliNoteTheme.colors
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { open = true }
        .semantics { contentDescription = "Format text" }, contentAlignment = Alignment.Center) {
        Text("Aa", style = IosType.headline, color = c.tint)
    }
    if (!open) return
    fun apply(style: Format) {
        open = false
        onFormat(style)
    }
    ModalBottomSheet(onDismissRequest = { open = false }, containerColor = c.background,
        contentColor = c.label, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Format", style = IosType.headline.copy(fontSize = 22.sp), modifier = Modifier.weight(1f))
                IconButton(onClick = { open = false }, modifier = Modifier.background(c.cell, CircleShape)) {
                    Icon(Icons.Outlined.Close, "Close formatting")
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (style in listOf(Format.Heading, Format.Subheading, Format.Code)) {
                    Text(style.name, style = when (style) {
                        Format.Heading -> IosType.headline.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Format.Code -> com.intellinote.app.ui.theme.Typo.code
                        else -> IosType.headline
                    }, modifier = Modifier.clip(CircleShape).background(c.cell)
                        .clickable(role = Role.Button) { apply(style) }.padding(horizontal = 14.dp, vertical = 14.dp))
                }
            }
            Row(Modifier.fillMaxWidth().background(c.cell, CircleShape).padding(3.dp),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                for ((format, icon) in listOf(Format.Bold to Icons.Outlined.FormatBold,
                    Format.Italic to Icons.Outlined.FormatItalic, Format.Underline to Icons.Outlined.FormatUnderlined,
                    Format.Strike to Icons.Outlined.FormatStrikethrough, Format.Highlight to Icons.Outlined.BorderColor)) {
                    IconButton(onClick = { apply(format) }) {
                        Icon(icon, format.name, tint = if (format == Format.Highlight) c.tint else c.label)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().background(c.cell, CircleShape).padding(3.dp),
                horizontalArrangement = Arrangement.SpaceEvenly) {
                for ((format, icon) in listOf(Format.Bullet to Icons.Outlined.FormatListBulleted,
                    Format.Checklist to Icons.Outlined.Checklist, Format.Quote to Icons.Outlined.FormatQuote)) {
                    IconButton(onClick = { apply(format) }) { Icon(icon, format.name) }
                }
            }
        }
    }
}

@Composable
internal fun AttachmentButton(onMedia: (MediaAction) -> Unit, grouped: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    Box {
        if (grouped) GlassCapsuleItem(Icons.Outlined.AttachFile, "Attach", { open = true })
        else GlassCircleButton(Icons.Outlined.AttachFile, "Attach", { open = true })
        IosMenu(open, { open = false }, listOf(
            IosMenuItem("Photo", Icons.Outlined.Photo) { onMedia(MediaAction.IMAGE) },
            IosMenuItem("Handwriting", Icons.Outlined.Gesture) { onMedia(MediaAction.DRAW) },
            IosMenuItem("Record audio", Icons.Outlined.Mic) { onMedia(MediaAction.RECORD) },
        ))
    }
}

@Composable
internal fun NoteToolbar(onFormat: (Format) -> Unit, onMedia: (MediaAction) -> Unit) {
    Row(
        Modifier.glass(CircleShape).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        GlassCapsuleItem(Icons.Outlined.Checklist, "Checklist", { onFormat(Format.Checklist) })
        AttachmentButton(onMedia, grouped = true)
        GlassCapsuleItem(Icons.Outlined.Draw, "Handwriting", { onMedia(MediaAction.DRAW) })
    }
}
