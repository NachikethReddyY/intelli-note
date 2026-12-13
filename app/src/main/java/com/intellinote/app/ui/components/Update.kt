package com.intellinote.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.ui.theme.IosType
import com.intellinote.app.ui.theme.Typo
import com.intellinote.app.update.UpdateState

/**
 * App Store-style action for an available update: an "Update" capsule, a progress ring while the
 * APK downloads, or "Retry" after a failure.
 */
@Composable
fun UpdateButton(state: UpdateState, onUpdate: () -> Unit, modifier: Modifier = Modifier) {
    val c = IntelliNoteTheme.colors
    val progress = state.progress
    AnimatedContent(
        targetState = progress != null,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        contentAlignment = Alignment.Center,
        modifier = modifier,
        label = "updateButton",
    ) { downloading ->
        if (downloading) {
            Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                val p = state.progress
                if (p == null || p < 0f) {
                    CircularProgressIndicator(Modifier.size(26.dp), color = c.tint, strokeWidth = 2.5.dp, trackColor = c.fill)
                } else {
                    CircularProgressIndicator(
                        progress = { p },
                        modifier = Modifier.size(26.dp),
                        color = c.tint,
                        strokeWidth = 2.5.dp,
                        trackColor = c.fill,
                    )
                }
            }
        } else {
            IosPressable(onClick = onUpdate, contentDescription = "Update IntelliNote") {
                Box(
                    Modifier
                        .height(30.dp)
                        .clip(CircleShape)
                        .background(c.tint)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (state.error != null) "Retry" else "Update",
                        style = IosType.subheadline.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

/** One line describing where the update stands, for under a title. */
fun updateStatusLine(state: UpdateState): String {
    val p = state.progress
    val version = state.available?.version
    return when {
        state.error != null -> state.error
        p != null && p >= 0f -> "Downloading… ${(p * 100).toInt()}%"
        p != null -> "Downloading…"
        state.downloaded != null -> "Ready to install · $version"
        else -> "v$version"
    }
}

/** Card shown at the top of the notes list when a newer release is out. */
@Composable
fun UpdateBanner(state: UpdateState, onUpdate: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val c = IntelliNoteTheme.colors
    IosInsetGroup(modifier) {
        Row(
            Modifier.padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(c.tint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text("Update Available", style = IosType.headline, color = c.label, maxLines = 1)
                Text(
                    updateStatusLine(state),
                    style = Typo.codeSmall,
                    color = if (state.error != null) c.red else c.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            UpdateButton(state, onUpdate)
            if (state.progress == null) {
                Spacer(Modifier.width(8.dp))
                IosPressable(onClick = onDismiss, contentDescription = "Not now") {
                    Box(
                        Modifier.size(24.dp).clip(CircleShape).background(c.fill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = c.secondaryLabel, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

