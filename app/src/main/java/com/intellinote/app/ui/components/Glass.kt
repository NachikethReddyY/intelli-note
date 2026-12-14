package com.intellinote.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.intellinote.app.ui.theme.ExtendedColors
import com.intellinote.app.ui.theme.IntelliNoteTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

/*
 * Liquid Glass (iOS 26 HIG) for Compose.
 *
 * Controls float above content on a translucent, blurred "glass" material with a bright
 * specular rim and a soft shadow. Content scrolls *underneath* the controls:
 *
 *   ProvideGlass {                         // creates the shared HazeState
 *       LazyColumn(Modifier.glassSource())  // what the glass refracts
 *       GlassCircleButton(...)              // floating controls
 *   }
 *
 * Real backdrop blur needs Android 12+ (RenderEffect); older devices get a frosted tint.
 */

val LocalGlassState = staticCompositionLocalOf<HazeState?> { null }

/** Creates the backdrop that every glass element in [content] samples. */
@Composable
fun ProvideGlass(content: @Composable () -> Unit) {
    val state = remember { HazeState() }
    CompositionLocalProvider(LocalGlassState provides state, content = content)
}

/** Marks the content glass elements blur (the scrolling list / page). */
@Composable
fun Modifier.glassSource(): Modifier {
    val state = LocalGlassState.current ?: return this
    return this.haze(state)
}

private fun glassStyle(c: ExtendedColors) = HazeStyle(
    backgroundColor = c.background,
    tints = listOf(HazeTint(if (c.dark) Color(0xAB292823) else Color(0x9FFFFFFF))),
    blurRadius = 22.dp,
    noiseFactor = 0f,
    fallbackTint = HazeTint(if (c.dark) Color(0xF0282724) else Color(0xF5FFFFFF)),
)

/** Specular rim: brighter at the top-left, fading — reads as a lit glass edge. */
private fun rim(c: ExtendedColors) = Brush.linearGradient(
    if (c.dark) listOf(Color(0x59FFFFFF), Color(0x14FFFFFF), Color(0x2EFFFFFF))
    else listOf(Color(0x12423E34), Color(0x0E423E34), Color(0x16423E34)),
)

// Cache the soft outer shadow separately from the clipped blur surface. Android's
// elevation shadow can vanish at the edge of a hardware layer on white backgrounds.
private fun Modifier.softShadow(shape: Shape, elevation: Dp) = drawWithCache {
    val radius = elevation.toPx()
    val inset = kotlin.math.ceil(radius * 2f).toInt()
    val outline = shape.createOutline(size, layoutDirection, this)
    val corner = (outline as? androidx.compose.ui.graphics.Outline.Rounded)?.roundRect?.topLeftCornerRadius?.x ?: 0f
    if (radius <= 0f || size.minDimension <= 0f) return@drawWithCache onDrawBehind {}
    val bitmap = android.graphics.Bitmap.createBitmap(
        size.width.toInt() + 2 * inset, size.height.toInt() + 2 * inset, android.graphics.Bitmap.Config.ARGB_8888)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        setShadowLayer(radius, 0f, radius * .2f, 0x18000000)
    }
    val rect = android.graphics.RectF(0f, 0f, size.width, size.height)
    android.graphics.Canvas(bitmap).apply {
        translate(inset.toFloat(), inset.toFloat())
        drawRoundRect(rect, corner, corner, paint)
        paint.clearShadowLayer()
        paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        drawRoundRect(rect, corner, corner, paint)
    }
    val shadowImage = bitmap.asImageBitmap()
    onDrawBehind { drawImage(shadowImage, dstOffset = IntOffset(-inset, -inset)) }
}

/** Applies the glass material (shadow, blur, tint, rim) in [shape]. */
@Composable
fun Modifier.glass(shape: Shape = CircleShape, elevation: Dp = 10.dp): Modifier {
    val c = IntelliNoteTheme.colors
    val state = LocalGlassState.current
    return this
        .then(if (c.dark) Modifier.shadow(elevation, shape) else Modifier.softShadow(shape, elevation))
        .clip(shape)
        .then(if (state != null) Modifier.hazeChild(state, style = glassStyle(c)) else Modifier)
        .border(if (c.dark) 0.6.dp else 0.8.dp, rim(c), shape)
}

/** A warm edge and translucent wash distinguish the bottom tools from navigation. */
@Composable
fun Modifier.toolGlass(): Modifier {
    val c = IntelliNoteTheme.colors
    val wash = Brush.verticalGradient(if (c.dark) listOf(Color(0x0CFFFFFF), Color.Transparent) else listOf(Color(0x70FFFFFF), c.yellow.copy(alpha = .05f)))
    return glass(CircleShape).background(wash).border(1.dp, c.yellow.copy(alpha = if (c.dark) .12f else .18f), CircleShape)
}

/** Backdrop blur only (no rim or shadow): a frosted strip behind bars such as the editor's title. */
@Composable
fun Modifier.glassBlur(): Modifier {
    val c = IntelliNoteTheme.colors
    val state = LocalGlassState.current ?: return this
    // A light blur: enough to keep text readable under the bar without looking heavy.
    val style = HazeStyle(
        backgroundColor = c.background,
        tints = listOf(HazeTint(if (c.dark) Color(0xAB292823) else Color(0x9FFFFFFF))),
        blurRadius = 10.dp,
        noiseFactor = 0f,
        fallbackTint = HazeTint(if (c.dark) Color(0xF0282724) else Color(0xF5FFFFFF)),
    )
    return this.hazeChild(state, style = style)
}

/** Glass surface with arbitrary content. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(percent = 50),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.glass(shape), contentAlignment = contentAlignment, content = content)
}

/** Pressed glass "swells" slightly (springy scale), as in iOS 26. */
@Composable
private fun Modifier.glassPress(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 1.08f else 1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow), label = "press")
    return scale(s)
}

/** Circular glass button with a 48dp touch target. */
@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = IntelliNoteTheme.colors.label,
    size: Dp = 48.dp,
    /** Optical nudge for left-heavy glyphs such as the back chevron. */
    iconOffset: Dp = 0.dp,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .glassPress(source)
            .size(size)
            .glass(CircleShape)
            .clickable(source, indication = null, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = tint, modifier = Modifier.offset(x = iconOffset).size(22.dp)) }
}

/** A tinted (accent-filled) circular glass button — the primary action, e.g. compose. */
@Composable
fun GlassPrimaryButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val c = IntelliNoteTheme.colors
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .glassPress(source)
            .size(size)
            .shadow(12.dp, CircleShape, spotColor = c.yellow.copy(alpha = 0.62f))
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(c.yellow.copy(alpha = 0.82f), c.yellow)))
            .border(0.8.dp, Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x1AFFFFFF))), CircleShape)
            .clickable(source, indication = null, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = Color(0xFF231B0C), modifier = Modifier.size(25.dp)) }
}

/** A capsule grouping several glass buttons (e.g. share + more), 44pt tall. */
@Composable
fun GlassCapsule(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.height(48.dp).glass(RoundedCornerShape(percent = 50)).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

/** Icon button for use inside a [GlassCapsule]. */
@Composable
fun GlassCapsuleItem(icon: ImageVector, contentDescription: String, onClick: () -> Unit, tint: Color = IntelliNoteTheme.colors.label) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (pressed) IntelliNoteTheme.colors.fill else Color.Transparent)
            .clickable(source, indication = null, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(22.dp)) }
}

/**
 * Scroll-edge effect: content softly dissolves into the background where floating glass
 * controls sit (replaces the opaque bar of earlier iOS versions).
 */
@Composable
fun ScrollEdgeFade(top: Boolean, height: Dp, modifier: Modifier = Modifier, color: Color = IntelliNoteTheme.colors.groupedBackground) {
    val clear = color.copy(alpha = 0f)
    val stops = if (top) listOf(color.copy(alpha = 0.94f), color.copy(alpha = 0.7f), clear)
    else listOf(clear, color.copy(alpha = 0.7f), color.copy(alpha = 0.94f))
    Box(modifier.fillMaxWidth().height(height).background(Brush.verticalGradient(stops)))
}

/** Persistent search field in the floating bottom toolbar. */
@Composable
fun GlassSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = IntelliNoteTheme.colors
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val requester = remember { androidx.compose.ui.focus.FocusRequester() }
    Row(
        modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(c.background.copy(alpha = .6f))
            .clickable(remember { MutableInteractionSource() }, indication = null) { requester.requestFocus() }
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Rounded.Search, null, tint = c.tint, modifier = Modifier.size(23.dp))
        androidx.compose.foundation.text.BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = com.intellinote.app.ui.theme.IosType.body.copy(color = c.label),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(c.tint),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier.weight(1f).focusRequester(requester)
                .onFocusChanged { onFocusChange(it.isFocused) }
                .semantics { contentDescription = "Search notes" },
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) androidx.compose.material3.Text("Search notes", style = com.intellinote.app.ui.theme.IosType.body, color = c.secondaryLabel, maxLines = 1)
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            Icon(
                Icons.Rounded.Cancel, "Clear search", tint = c.secondaryLabel,
                modifier = Modifier.size(48.dp).clip(CircleShape).clickable { onQueryChange("") }.padding(13.dp),
            )
        }
    }
}
