package com.intellinote.app.ui.media

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun NoteMedia(
    padId: Long,
    action: MediaAction?,
    onActionConsumed: () -> Unit,
    modifier: Modifier = Modifier,
    onMediaChanged: (Boolean) -> Unit = {},
) = key(padId) {
    val context = LocalContext.current
    val colors = IntelliNoteTheme.colors
    val dir = remember { noteDirectory(context, padId) }
    val scope = rememberCoroutineScope()
    var media by remember { mutableStateOf<List<File>>(emptyList()) }
    var open by rememberSaveable { mutableStateOf<MediaAction?>(null) }
    var preview by remember { mutableStateOf<File?>(null) }
    var removing by remember { mutableStateOf<File?>(null) }
    var importing by remember { mutableStateOf(false) }
    val notify by rememberUpdatedState(onMediaChanged)

    fun error(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    fun update(files: List<File>) {
        media = files
        notify(files.isNotEmpty())
    }
    fun added(file: File) {
        open = null
        update((listOf(file) + media).distinct())
    }

    LaunchedEffect(dir) {
        val files = withContext(Dispatchers.IO) { dir.attachments() }
        media = (media + files).distinct()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            importing = true
            try {
                added(withContext(Dispatchers.IO) { dir.addImage(context, uri) })
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error("Couldn’t save this photo. Check the image and available storage.")
            } finally {
                importing = false
            }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) open = MediaAction.RECORD
        else error("Allow microphone access in Settings to record audio.")
    }
    LaunchedEffect(action) {
        when (action) {
            null -> return@LaunchedEffect
            MediaAction.IMAGE -> picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            MediaAction.DRAW -> return@LaunchedEffect
            MediaAction.RECORD -> {
                val mic = Manifest.permission.RECORD_AUDIO
                if (ContextCompat.checkSelfPermission(context, mic) == PackageManager.PERMISSION_GRANTED) open = action
                else permission.launch(mic)
            }
        }
        onActionConsumed()
    }

    if (media.isNotEmpty() || importing) {
        Column(modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val images = media.filterNot { it.extension == "m4a" }
            if (images.isNotEmpty() || importing) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val tileWidth = when (images.size) {
                        1 -> (maxWidth - 40.dp).coerceAtMost(420.dp)
                        2 -> ((maxWidth - 50.dp) / 2).coerceAtMost(260.dp)
                        else -> ((maxWidth - 80.dp) / 2).coerceAtMost(220.dp)
                    }.coerceAtLeast(96.dp)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                    ) {
                        if (importing) item {
                            Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(24.dp), color = colors.tint)
                            }
                        }
                        items(images, key = { it.name }) { file ->
                            MediaImage(file, expanded = false, modifier = Modifier
                                .width(tileWidth).aspectRatio(1.32f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.cell)
                                .clickable(onClickLabel = "View attachment") { preview = file },
                            )
                        }
                    }
                }
            }
            val audio = media.filter { it.extension == "m4a" }
            if (audio.isNotEmpty()) {
                // Release playback before opening the microphone.
                key(open == MediaAction.RECORD) { VoiceClips(audio, onRemove = { removing = it }) }
            }
        }
    }
    when (open) {
        MediaAction.DRAW -> Unit
        MediaAction.RECORD -> RecordingDialog(dir, ::added, onDismiss = { open = null })
        else -> Unit
    }
    preview?.let { file ->
        Dialog(onDismissRequest = { preview = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { preview = null }) { Icon(Icons.Rounded.Close, "Close", tint = colors.label) }
                    Text(if (file.extension == "png") "Drawing" else "Photo", Modifier.weight(1f),
                        style = IosType.headline, color = colors.label)
                    RemoveButton { removing = file }
                }
                MediaImage(file, expanded = true, modifier = Modifier.fillMaxSize().clipToBounds())
            }
        }
    }
    removing?.let { file ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove attachment?", style = IosType.title3) },
            text = { Text("This copy will be permanently removed from the note.") },
            confirmButton = {
                TextButton(onClick = {
                    removing = null
                    scope.launch {
                        if (withContext(Dispatchers.IO) { file.delete() }) {
                            preview = null
                            update(media - file)
                        } else error("Couldn’t remove this attachment.")
                    }
                }) { Text("Remove", color = colors.red) }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
internal fun RemoveButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Outlined.Delete, "Remove attachment", modifier = Modifier.size(19.dp), tint = IntelliNoteTheme.colors.secondaryLabel)
    }
}

@Composable
private fun MediaImage(file: File, expanded: Boolean, modifier: Modifier) {
    val image by produceState<Result<android.graphics.Bitmap>?>(null, file, expanded) {
        value = withContext(Dispatchers.IO) { runCatching { file.decodeImage(if (expanded) 2560 else 512) } }
    }
    val colors = IntelliNoteTheme.colors
    Box(modifier, contentAlignment = Alignment.Center) {
        val bitmap = image?.getOrNull()
        if (bitmap == null) {
            if (image?.isFailure == true) Text("Image unavailable", color = colors.secondaryLabel)
            return@Box
        }
        var zoom by remember { mutableFloatStateOf(1f) }
        var pan by remember { mutableStateOf(Offset.Zero) }
        val transform = rememberTransformableState { scale, delta, _ ->
            zoom = (zoom * scale).coerceIn(1f, 6f)
            pan = if (zoom == 1f) Offset.Zero else pan + delta
        }
        Image(
            bitmap.asImageBitmap(),
            contentDescription = if (file.extension == "png") "Handwriting" else "Photo",
            contentScale = if (expanded || file.extension == "png") ContentScale.Fit else ContentScale.Crop,
            modifier = Modifier.fillMaxSize().then(if (expanded) Modifier
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = pan.x.coerceIn(-size.width * (zoom - 1) / 2, size.width * (zoom - 1) / 2)
                    translationY = pan.y.coerceIn(-size.height * (zoom - 1) / 2, size.height * (zoom - 1) / 2)
                }.transformable(transform) else Modifier),
        )
    }
}
