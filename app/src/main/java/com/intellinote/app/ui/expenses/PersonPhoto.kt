package com.intellinote.app.ui.expenses

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.intellinote.app.ui.media.decodeImage
import com.intellinote.app.ui.media.draft
import com.intellinote.app.ui.media.noteDirectory
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

internal class PersonPhotos(val directory: File, val revision: Int, val edit: (String, Boolean) -> Unit)

private fun File.avatar(person: String): File {
    val key = MessageDigest.getInstance("SHA-256").digest(person.lowercase().toByteArray())
    return File(this, key.joinToString("") { "%02x".format(it) } + ".jpg")
}

// Copy just a small thumbnail to private, non-backed-up storage. No ongoing photo access is needed.
private fun File.savePhoto(context: Context, person: String, uri: Uri) {
    val source = draft()
    try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            source.outputStream().use { input.copyTo(it) }
        } ?: error("Unreadable photo")
        val image = source.decodeImage(320)
        source.outputStream().use { check(image.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        check(source.renameTo(avatar(person)))
    } finally {
        source.delete()
    }
}

@Composable
internal fun rememberPersonPhotos(padId: Long): PersonPhotos {
    val context = LocalContext.current
    val directory = remember(context, padId) { File(noteDirectory(context, padId), "people") }
    var revision by remember(padId) { mutableIntStateOf(0) }
    var target by rememberSaveable(padId) { mutableStateOf<String?>(null) }
    var editing by rememberSaveable(padId) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun update(person: String, uri: Uri?) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    if (uri == null) check(directory.avatar(person).delete())
                    else directory.savePhoto(context, person, uri)
                }
            }
            if (result.isSuccess) revision++
            else Toast.makeText(context, "Couldn’t update the photo. Try again.", Toast.LENGTH_SHORT).show()
        }
    }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        val person = target
        target = null
        if (person != null && uri != null) update(person, uri)
    }
    fun pick(person: String) {
        target = person
        picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
    }
    editing?.let { person ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("$person’s photo", style = IosType.title3) },
            confirmButton = {
                TextButton(onClick = { editing = null; pick(person) }) { Text("Replace") }
            },
            dismissButton = {
                TextButton(onClick = { editing = null; update(person, null) }) {
                    Text("Remove", color = IntelliNoteTheme.colors.red)
                }
            },
        )
    }
    return PersonPhotos(directory, revision) { person, exists ->
        if (exists) editing = person else pick(person)
    }
}

@Composable
internal fun PersonPhoto(photos: PersonPhotos, person: String) {
    val c = IntelliNoteTheme.colors
    val image by produceState<Bitmap?>(null, photos.directory, photos.revision, person) {
        value = withContext(Dispatchers.IO) {
            val file = photos.directory.avatar(person)
            if (file.exists()) BitmapFactory.decodeFile(file.path) else null
        }
    }
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(c.yellow.copy(alpha = if (c.dark) .22f else .17f))
            .semantics { contentDescription = "Photo for $person" }
            .clickable(role = Role.Button, onClickLabel = if (image == null) "Add photo" else "Edit photo") {
                photos.edit(person, image != null)
            },
        contentAlignment = Alignment.Center,
    ) {
        val avatar = image
        if (avatar == null) {
            val initials = person.split(' ').take(2).joinToString("") { it.take(1).uppercase() }
            Text(initials, style = IosType.headline, color = c.tint)
        } else {
            Image(avatar.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}
