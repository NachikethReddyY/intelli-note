package com.intellinote.app.ui.media

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.ui.graphics.drawscope.translate
import com.intellinote.app.ui.components.*
import com.intellinote.app.ui.theme.IntelliNoteTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val paper = Color.White
private val inks = listOf("Graphite" to Color(0xFF292722), "Teal" to Color(0xFF166B61), "Rust" to Color(0xFFAE4031),
    "Gold" to Color(0xFFD38C00), "Indigo" to Color(0xFF55409A))
private val weights = listOf("Fine" to 1.25.dp, "Medium" to 2.5.dp, "Broad" to 5.dp)

internal class Ink(val start: Offset, val color: Color, val width: Float) {
    val path = Path().apply { moveTo(start.x, start.y) }
    var isDot = true

    fun extend(point: Offset) {
        path.lineTo(point.x, point.y)
        isDot = false
    }
}

private fun DrawScope.drawInk(ink: Ink) {
    val blend = if (ink.color == Color.Transparent) BlendMode.Clear else BlendMode.SrcOver
    if (ink.isDot) drawCircle(ink.color, ink.width / 2, ink.start, blendMode = blend)
    else drawPath(ink.path, ink.color, blendMode = blend, style = Stroke(width = ink.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Save strokes at twice the display resolution, without the writing guides or toolbar. */
private fun File.saveDrawing(strokes: List<Ink>, width: Int, height: Int): File {
    val file = draft()
    val scale = minOf(2f, 3000f / maxOf(width, height))
    val bitmap = Bitmap.createBitmap((width * scale).toInt(), (height * scale).toInt(), Bitmap.Config.ARGB_8888)
    try {
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(paper.toArgb())
        canvas.scale(scale, scale)
        val brush = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeJoin = android.graphics.Paint.Join.ROUND
        }
        for (ink in strokes) {
            brush.color = (if (ink.color == Color.Transparent) paper else ink.color).toArgb()
            brush.strokeWidth = ink.width
            if (ink.isDot) canvas.drawPoint(ink.start.x, ink.start.y, brush)
            else canvas.drawPath(ink.path.asAndroidPath(), brush)
        }
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        return file.publish("png")
    } finally {
        bitmap.recycle()
        file.delete()
    }
}

/** Keep ink out of Binder state bundles while preserving unsaved strokes during rotation. */
internal class DrawingState : ViewModel() {
    val strokes = mutableStateListOf<Ink>()
    val redo = mutableStateListOf<Ink>()
    var width by mutableIntStateOf(0)
    var height by mutableIntStateOf(0)
    var penInk by mutableIntStateOf(0)
    var markerInk by mutableIntStateOf(3)
    var selected: Int
        get() = if (tool == Pen.Marker) markerInk else penInk
        set(value) { if (tool == Pen.Marker) markerInk = value else penInk = value }
    var weight by mutableIntStateOf(1)
    var tool by mutableStateOf(Pen.Ink)

    fun reset() {
        tool = Pen.Ink
        strokes.clear()
        redo.clear()
        width = 0
        height = 0
    }
}

@Composable
internal fun DrawingScreen(dir: File, onSave: (File) -> Unit, onDismiss: () -> Unit) {
    val colors = IntelliNoteTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = viewModel<DrawingState>(key = "drawing-${dir.name}")
    val strokes = state.strokes
    val redo = state.redo
    var revision by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }

    fun dismiss() {
        if (saving) return
        if (strokes.isEmpty()) {
            state.reset()
            onDismiss()
        } else confirmDiscard = true
    }

    BackHandler(onBack = ::dismiss)
    var options by remember { mutableStateOf(false) }
    var palette by remember { mutableStateOf(false) }
    var ruled by remember { mutableStateOf(true) }
    ProvideGlass {
        Column(
            Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassCircleButton(Icons.AutoMirrored.Rounded.ArrowBackIos, "Cancel", ::dismiss)
                Spacer(Modifier.weight(1f))
                GlassCapsule {
                    IconButton(onClick = { redo.add(strokes.removeAt(strokes.lastIndex)) }, enabled = strokes.isNotEmpty() && !saving) {
                        HistoryArrow(false)
                    }
                    IconButton(onClick = { strokes.add(redo.removeAt(redo.lastIndex)) }, enabled = redo.isNotEmpty() && !saving) {
                        HistoryArrow(true)
                    }
                    Box {
                        GlassCapsuleItem(Icons.Rounded.MoreHoriz, "Drawing options", { options = true })
                        IosMenu(options, { options = false }, listOf(
                            IosMenuItem(if (ruled) "Hide lines" else "Show lines") { ruled = !ruled },
                            IosMenuItem("Discard drawing", destructive = true) { dismiss() },
                        ))
                    }
                }
                Spacer(Modifier.width(12.dp))
                IconButton(
                    modifier = Modifier.background(colors.yellow, CircleShape),
                    enabled = !saving,
                    onClick = {
                        if (strokes.isEmpty()) {
                            dismiss()
                            return@IconButton
                        }
                        saving = true
                        val copy = strokes.toList()
                        val width = state.width
                        val height = state.height
                        scope.launch {
                            try {
                                val saved = withContext(Dispatchers.IO) { dir.saveDrawing(copy, width, height) }
                                state.reset()
                                onSave(saved)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                saving = false
                                Toast.makeText(context, "Couldn’t save your drawing. Check available storage.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                ) { Icon(Icons.Rounded.Check, if (strokes.isEmpty()) "Done" else "Save drawing", tint = Color.Black) }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Canvas(
                    Modifier.then(
                        if (state.height == 0) Modifier.fillMaxSize()
                        else Modifier.aspectRatio(state.width.toFloat() / state.height)
                    ).clip(RoundedCornerShape(20.dp)).background(paper)
                        .semantics { contentDescription = "Write or sketch with a finger or stylus" }
                        .pointerInput(state.selected, state.weight, state.tool, saving) {
                            if (saving) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                if (state.height == 0) {
                                    state.width = size.width
                                    state.height = size.height
                                }
                                val ratio = state.width.toFloat() / size.width
                                down.consume()
                                val ink = inks[state.selected].second
                                val color = when (state.tool) {
                                    Pen.Eraser -> Color.Transparent
                                    Pen.Marker -> ink.copy(alpha = .36f)
                                    Pen.Pencil -> ink.copy(alpha = .65f)
                                    else -> ink
                                }
                                val width = weights[state.weight].second.toPx() * state.tool.factor
                                val stroke = Ink(down.position * ratio, color, width * ratio)
                                if (state.tool == Pen.Eraser && strokes.isEmpty()) return@awaitEachGesture
                                strokes.add(stroke)
                                redo.clear()
                                while (true) {
                                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    change.consume()
                                    if (!change.pressed) break
                                    if (state.tool == Pen.Line) {
                                        stroke.path.reset()
                                        stroke.path.moveTo(stroke.start.x, stroke.start.y)
                                    }
                                    stroke.extend(change.position * ratio)
                                    revision++
                                }
                            }
                        },
                ) {
                    val spacing = 36.dp.toPx()
                    if (ruled) for (line in 1..(size.height / spacing).toInt()) {
                        val y = (line - .18f) * spacing
                        drawLine(Color(0xFFEFEFEF), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    }
                    // Reading revision invalidates only the canvas as a stroke grows.
                    @Suppress("UNUSED_EXPRESSION")
                    revision
                    if (state.width > 0) {
                        // Erase only the ink layer, preserving the paper guides.
                        val canvas = drawContext.canvas
                        canvas.saveLayer(androidx.compose.ui.geometry.Rect(Offset.Zero, size), Paint())
                        scale(size.width / state.width, Offset.Zero) { strokes.forEach { drawInk(it) } }
                        canvas.restore()
                    }
                }
            }
            if (palette) {
                Row(Modifier.align(Alignment.CenterHorizontally).glass().horizontalScroll(rememberScrollState()).padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    inks.forEachIndexed { index, (name, color) ->
                        Box(Modifier.size(48.dp).clip(CircleShape).selectable(state.selected == index,
                            role = Role.RadioButton, onClick = {
                                state.selected = index
                                if (state.tool == Pen.Eraser) state.tool = Pen.Ink
                            }).semantics { contentDescription = "$name ink" }.padding(6.dp)
                            .border(2.dp, if (state.selected == index) colors.label else Color.Transparent, CircleShape)
                            .padding(5.dp).background(color, CircleShape))
                    }
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val slot = ((maxWidth - 16.dp) / 8).coerceIn(44.dp, 52.dp)
                Row(Modifier.align(Alignment.Center).widthIn(max = 432.dp).fillMaxWidth().glass(RoundedCornerShape(42.dp), elevation = 11.dp)
                    .background(colors.fill.copy(alpha = .015f))
                    .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                        Pen.entries.forEach { pen ->
                            PenButton(pen, state.tool == pen, inks[if (pen == Pen.Marker) state.markerInk else state.penInk].second, slot, weights[state.weight].second.value) {
                                state.tool = pen
                                palette = false
                            }
                        }
                    }
                    IconToggleButton(modifier = Modifier.width(slot), checked = palette, onCheckedChange = { palette = it }) {
                        Box(Modifier.size(33.dp).border(2.dp, Brush.sweepGradient(
                            listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                        ), CircleShape).padding(5.dp).background(inks[state.selected].second, CircleShape)
                            .semantics { contentDescription = "Ink colour" })
                    }
                    Box {
                        var showWeights by remember { mutableStateOf(false) }
                        IconButton(modifier = Modifier.width(slot), onClick = { showWeights = true }) {
                            Box(Modifier.size(34.dp).background(colors.fill, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, "Stroke width", Modifier.size(23.dp), tint = colors.label)
                            }
                        }
                        DropdownMenu(expanded = showWeights, onDismissRequest = { showWeights = false }, containerColor = colors.elevated) {
                            Text("Stroke width", Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = colors.secondaryLabel, style = com.intellinote.app.ui.theme.IosType.footnote)
                            weights.forEachIndexed { index, (name, width) ->
                                DropdownMenuItem(text = { Text(name, color = if (state.weight == index) colors.tint else colors.label) }, trailingIcon = {
                                    Box(Modifier.size(30.dp, width).background(colors.label, CircleShape))
                                }, modifier = Modifier.semantics { contentDescription = "$name stroke" }, onClick = {
                                    state.weight = index
                                    showWeights = false
                                })
                            }
                        }
                    }
                }
            }
        }
    }
    if (confirmDiscard) {
        AlertDialog(
            title = { Text("Discard drawing?") },
            onDismissRequest = { confirmDiscard = false },
            confirmButton = { TextButton(onClick = { state.reset(); onDismiss() }) { Text("Discard", color = colors.red) } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Keep drawing") } },
        )
    }
}

internal enum class Pen(val label: String, val factor: Float) {
    Ink("Pen", 1f), Fine("Fineliner", .42f), Marker("Highlighter", 6f), Eraser("Eraser", 7f), Pencil("Pencil", .65f), Line("Straight line", 1f)
}

@Composable
private fun PenButton(pen: Pen, selected: Boolean, ink: Color, slot: androidx.compose.ui.unit.Dp, width: Float, onSelect: () -> Unit) {
    val lift by androidx.compose.animation.core.animateFloatAsState(if (selected) 0f else 15f, label = "Pen lift")
    val widthLabel = String.format(java.util.Locale.ROOT, "%.1f", pen.factor * width).removeSuffix(".0")
    Box(Modifier.size(slot, 82.dp).selectable(selected, role = Role.RadioButton, onClick = onSelect)
        .semantics { contentDescription = pen.label; stateDescription = "$widthLabel dp" }) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / 48, size.height / 82, Offset.Zero) {
                translate(24f, lift + 8) {
                    val barrel = Brush.horizontalGradient(listOf(Color(0xFFAEAFB3), Color(0xFFE4E4E5), Color.White, Color(0xFFF8F8F8), Color(0xFFE5E5E6), Color(0xFFBCBCC0)), -10f, 10f)
                    val w = when (pen) { Pen.Eraser, Pen.Marker -> 10f; Pen.Line -> 8f; else -> 8.5f }
                    val y = when (pen) { Pen.Eraser, Pen.Line -> 3f; Pen.Marker -> 18f; Pen.Fine -> 22f; else -> 29f }
                    drawRoundRect(barrel, Offset(-w, y), Size(w * 2, 80f), androidx.compose.ui.geometry.CornerRadius(3f))
                    when (pen) {
                        Pen.Eraser -> drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFBA777A),Color(0xFFEDAFAC), Color(0xFFBE7878)), -w,w), Offset(-w, 2f), Size(w*2, 15f), androidx.compose.ui.geometry.CornerRadius(3f))
                        Pen.Fine -> {
                            drawRect(ink, Offset(-1f, 1f), Size(2f, 14f))
                            drawRect(barrel, Offset(-3f, 6f), Size(6f, 7f))
                            drawRoundRect(barrel, Offset(-6f, 12f), Size(12f, 13f), androidx.compose.ui.geometry.CornerRadius(2f))
                            drawRect(Color.Gray, Offset(-w, 23f), Size(w*2, 1.3f))
                        }
                        Pen.Line -> for (i in 0..12) drawLine(Color.DarkGray, Offset(-w, 7f+i*5), Offset(if (i%3==0) 0f else -4f, 7f+i*5), .75f)
                        Pen.Marker -> {
                            drawPath(Path().apply { moveTo(-5f, 22f); lineTo(-5f, 8f); lineTo(5f, 3f); lineTo(5f, 22f); close() }, ink)
                            drawRoundRect(barrel, Offset(-7f,14f), Size(14f,14f), androidx.compose.ui.geometry.CornerRadius(2f))
                        }
                        else -> {
                            val wood = if (pen == Pen.Pencil) Color(0xFFE4C3A1) else Color(0xFFE8E8E8)
                            drawPath(Path().apply { moveTo(-w, 30f); lineTo(0f, 0f); lineTo(w, 30f); close() },
                                Brush.horizontalGradient(listOf(Color.LightGray, wood, Color.Gray), -w,w))
                            drawLine(ink, Offset.Zero, Offset(0f,6f), 2f, StrokeCap.Round)
                            if (pen == Pen.Pencil) for (i in 0..6) {
                                drawLine(Color(0xFFADAFB3), Offset(-w, 43f + i*5), Offset(w, 29f + i*5), 2f)
                            }
                        }
                    }
                    if (pen == Pen.Ink || pen == Pen.Fine || pen == Pen.Marker) {
                        val thickness = if (pen == Pen.Marker) 9f else if (pen == Pen.Fine) 2f else 5f
                        drawRect(ink, Offset(-w, if (pen == Pen.Fine) 44f else 35f), Size(w*2, thickness))
                    }
                }
            }
        }
        if (selected && pen != Pen.Line && pen != Pen.Pencil) {
            Text(widthLabel, color = Color(0xFF4E4B45), fontSize = 9.sp, lineHeight = 11.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp))
        }
    }
}

@Composable
private fun HistoryArrow(redo: Boolean) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(23.dp).semantics { contentDescription = if (redo) "Redo stroke" else "Undo stroke" }) {
        val unit = size.width / 24f
        scale(if (redo) -unit else unit, unit, Offset.Zero) {
            if (redo) translate(-24f, 0f) { drawArrow(color) } else drawArrow(color)
        }
    }
}

private fun DrawScope.drawArrow(color: Color) {
    val arrow = Path().apply {
        moveTo(9f, 3.5f)
        lineTo(3f, 9.5f)
        lineTo(9f, 15.5f)
        moveTo(3f, 9.5f)
        lineTo(15f, 9.5f)
        cubicTo(23f, 9.5f, 23f, 21f, 15f, 21f)
        lineTo(12f, 21f)
    }
    drawPath(arrow, color, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
