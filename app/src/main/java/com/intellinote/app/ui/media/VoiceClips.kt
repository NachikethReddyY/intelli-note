package com.intellinote.app.ui.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import com.intellinote.app.ui.theme.Typo
import kotlinx.coroutines.delay
import java.io.File
import java.util.Date
import java.util.Locale

private fun duration(ms: Long): String = String.format(Locale.ROOT, "%02d:%02d", ms / 60000L, ms / 1000L % 60L)

@Suppress("DEPRECATION")
private fun recorder(context: Context) =
    if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()

private class Recording(val file: File, val recorder: MediaRecorder, val started: Long)

private fun startRecording(dir: File, context: Context): Recording {
    val draft = dir.draft()
    val recorder = try {
        recorder(context)
    } catch (e: Exception) {
        draft.delete()
        throw e
    }
    return try {
        recorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(96000)
            setOutputFile(draft)
            prepare()
            start()
        }
        Recording(draft, recorder, SystemClock.elapsedRealtime())
    } catch (e: Exception) {
        recorder.release()
        draft.delete()
        throw e
    }
}

@Composable
internal fun RecordingDialog(dir: File, onSave: (File) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = IntelliNoteTheme.colors
    var active by remember { mutableStateOf<Recording?>(null) }
    var pausedAt by remember { mutableLongStateOf(0L) }
    var pausedTime by remember { mutableLongStateOf(0L) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var message by remember { mutableStateOf<String?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val levels = remember(active) { mutableStateListOf<Float>() }

    fun save() {
        val clip = active ?: return
        active = null
        try {
            try {
                clip.recorder.stop()
            } finally {
                clip.recorder.release()
            }
            onSave(clip.file.publish("m4a"))
        } catch (_: Exception) {
            clip.file.delete()
            message = "Couldn’t save audio. Try recording for at least one second."
        }
    }
    fun discard() {
        active?.let {
            it.recorder.release()
            it.file.delete()
            active = null
        }
        onDismiss()
    }
    // Recording is always visibly foregrounded. Save promptly on lock or background.
    val finish by rememberUpdatedState(::save)
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) finish() }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            finish()
        }
    }
    LaunchedEffect(active, pausedAt) {
        if (pausedAt != 0L) return@LaunchedEffect
        val clip = active ?: return@LaunchedEffect
        while (true) {
            elapsed = SystemClock.elapsedRealtime() - clip.started - pausedTime
            val amplitude = runCatching { clip.recorder.maxAmplitude }.getOrDefault(0)
            levels.add(kotlin.math.sqrt((amplitude / 32767f).coerceIn(0f, 1f)))
            if (levels.size > 42) levels.removeAt(0)
            delay(100)
        }
    }
    AlertDialog(
        onDismissRequest = { if (active == null) onDismiss() else save() },
        containerColor = colors.elevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (active != null) Box(Modifier.size(10.dp).background(colors.red, CircleShape))
                Text(if (active == null) "Voice recording" else if (pausedAt != 0L) "Paused" else "Recording", style = IosType.title3, color = colors.label)
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (active != null) {
                    Text(duration(elapsed), style = Typo.code.copy(fontSize = 42.sp, lineHeight = 48.sp, letterSpacing = (-1).sp), color = colors.label)
                    Canvas(Modifier.fillMaxWidth().height(110.dp).background(colors.cell, RoundedCornerShape(18.dp))) {
                        val step = size.width / 84
                        levels.forEachIndexed { i, sample ->
                            val x = center.x - (levels.size - i) * step
                            val h = sample * size.height * .43f
                            drawLine(colors.red, Offset(x, center.y - h), Offset(x, center.y + h),
                                strokeWidth = step * .55f, cap = StrokeCap.Round)
                        }
                        drawLine(colors.yellow, Offset(center.x, 0f), Offset(center.x, size.height), 1.dp.toPx())
                        for (i in 1..19) {
                            val x = i * size.width / 20
                            drawLine(colors.separator, Offset(x, size.height - 6.dp.toPx()), Offset(x, size.height - (if (i%5==0) 15 else 10).dp.toPx()), 1.dp.toPx())
                        }
                    }
                    TextButton(modifier = Modifier.heightIn(min = 48.dp).background(colors.cell, CircleShape), onClick = {
                        val clip = active ?: return@TextButton
                        try {
                            if (pausedAt == 0L) {
                                clip.recorder.pause()
                                pausedAt = SystemClock.elapsedRealtime()
                            } else {
                                clip.recorder.resume()
                                pausedTime += SystemClock.elapsedRealtime() - pausedAt
                                pausedAt = 0L
                            }
                        } catch (_: IllegalStateException) { message = "Recording control unavailable." }
                    }) {
                        Icon(if (pausedAt == 0L) Icons.Rounded.Pause else Icons.Rounded.Mic, null, tint = colors.red)
                        Text(if (pausedAt == 0L) "Pause" else "Resume", color = colors.label)
                    }
                }
                Text(message ?: "Saved only on this device.", color = colors.secondaryLabel, style = IosType.callout)
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = Color.Black, disabledContainerColor = colors.yellow.copy(alpha = .42f), disabledContentColor = colors.label.copy(alpha = .7f)),
                enabled = active == null || elapsed >= 1000L,
                onClick = {
                    if (active != null) save()
                    else {
                        pausedAt = 0L
                        pausedTime = 0L
                        elapsed = 0
                        message = null
                        try {
                            active = startRecording(dir, context)
                        } catch (_: Exception) {
                            message = "Couldn’t start recording. Check microphone access and device storage."
                        }
                    }
                },
            ) {
                Icon(if (active == null) Icons.Rounded.Mic else Icons.Rounded.Stop, null, Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (active == null) "Record" else "Stop and save", style = IosType.subheadline.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
            }
        },
        dismissButton = {
            TextButton(onClick = ::discard) {
                Text(if (active == null) "Cancel" else "Discard", color = colors.secondaryLabel)
            }
        },
    )
}

@Composable
internal fun VoiceClips(files: List<File>, onRemove: (File) -> Unit) {
    val context = LocalContext.current
    val colors = IntelliNoteTheme.colors
    var current by remember { mutableStateOf<File?>(null) }
    var playing by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var position by remember { mutableIntStateOf(0) }
    var length by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val player = remember(current) { if (current != null) MediaPlayer() else null }

    fun stop() {
        current = null
        playing = false
        ready = false
        position = 0
        length = 0
    }
    fun failed() {
        stop()
        Toast.makeText(context, "Couldn’t play this recording.", Toast.LENGTH_LONG).show()
    }
    DisposableEffect(player, lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) stop() }
        lifecycle.addObserver(observer)
        if (player != null) {
            try {
                player.setDataSource(checkNotNull(current).path)
                player.setOnPreparedListener {
                    ready = true
                    length = it.duration
                    it.start()
                    playing = true
                }
                player.setOnCompletionListener { stop() }
                player.setOnErrorListener { _, _, _ -> failed(); true }
                player.prepareAsync()
            } catch (_: Exception) {
                failed()
            }
        }
        onDispose {
            lifecycle.removeObserver(observer)
            player?.setOnPreparedListener(null)
            player?.setOnCompletionListener(null)
            player?.setOnErrorListener(null)
            player?.release()
        }
    }
    LaunchedEffect(player, playing) {
        if (player != null && playing) {
            while (true) {
                position = try {
                    player.currentPosition
                } catch (_: IllegalStateException) {
                    break
                }
                delay(250)
            }
        }
    }
    files.forEach { file ->
        key(file) {
            val selected = current == file
            val active = selected && playing
            val date = remember(file) {
                DateFormat.getMediumDateFormat(context).format(Date(file.lastModified())) +
                    " · " + DateFormat.getTimeFormat(context).format(Date(file.lastModified()))
            }
            val total by produceState(0L, file) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val reader = android.media.MediaMetadataRetriever()
                        try {
                            reader.setDataSource(file.path)
                            reader.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        } finally { reader.release() }
                    }.getOrDefault(0L)
                }
            }
            fun seek(delta: Int) {
                if (!selected || !ready || player == null) return
                position = (position + delta).coerceIn(0, length)
                player.seekTo(position)
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                    .background(colors.cell, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Voice recording", style = IosType.headline, color = colors.label)
                        Text(date, style = IosType.footnote, color = colors.secondaryLabel)
                    }
                    RemoveButton {
                        if (selected) stop()
                        onRemove(file)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val elapsed = if (selected) position.toLong() else 0L
                    val end = if (selected && ready) length.toLong() else total
                    Text(duration(elapsed) + if (end > 0) " / " + duration(end) else "",
                        modifier = Modifier.weight(1f), style = Typo.codeSmall, color = colors.secondaryLabel)
                    SkipButton(false, selected && ready) { seek(-15000) }
                    IconButton(
                        modifier = Modifier.background(colors.yellow, CircleShape),
                        enabled = !selected || ready,
                        onClick = {
                            if (!selected) {
                                stop()
                                current = file
                            } else if (player != null) {
                                if (active) player.pause() else player.start()
                                playing = !active
                            }
                        },
                    ) {
                        Icon(if (active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            if (active) "Pause recording" else "Play recording", tint = Color.Black)
                    }
                    SkipButton(true, selected && ready) { seek(15000) }
                }
                if (selected && ready) {
                    LinearProgressIndicator(
                        progress = { position.toFloat() / length.coerceAtLeast(1) },
                        modifier = Modifier.padding(top = 10.dp).fillMaxWidth(), color = colors.tint, trackColor = colors.fill,
                    )
                }
            }
        }
    }
}

@Composable
private fun SkipButton(forward: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = IntelliNoteTheme.colors
    val tint = if (enabled) colors.label else colors.secondaryLabel
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.semantics {
        contentDescription = if (forward) "Forward 15 seconds" else "Back 15 seconds"
    }) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Replay, null, Modifier.size(34.dp).graphicsLayer { scaleX = if (forward) -1f else 1f }, tint)
            Text("15", style = IosType.caption1.copy(fontSize = 10.sp), color = tint, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
