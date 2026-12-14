package com.intellinote.app.screenshots

import android.Manifest
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.intellinote.app.IntelliNoteApp
import com.intellinote.app.settings.ThemeMode
import com.intellinote.app.ui.media.*
import com.intellinote.app.ui.theme.IntelliNoteTheme
import com.intellinote.app.container
import com.intellinote.app.ui.editor.EditorScreen
import com.intellinote.app.ui.editor.EditorViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowSystemClock
import java.io.File
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = IntelliNoteApp::class)
class MediaScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private var id = 8842L
    private val dir get() = noteDirectory(rule.activity, id)

    @After fun clean() { dir.deleteRecursively() }

    private fun save(view: View, name: String) {
        rule.waitForIdle()
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bmp)) }
        val output = File("build/screenshots").apply { mkdirs() }
        File(output, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun gallery() {
        val c = rule.activity.container
        id = runBlocking { c.padRepository.createPad("Ideas for the next collection\nPrints: 12 × $24", "Field notes") }
        // A self-contained illustration as an image-picker fixture.
        val image = Bitmap.createBitmap(640, 500, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for ((i, ink) in listOf("#B4582F", "#296458").withIndex()) {
            canvas.drawColor(Color.parseColor(if (i == 0) "#FAE7CE" else "#E4EDDA"))
            paint.color = Color.parseColor(ink)
            canvas.drawCircle(320f, 250f, 165f, paint)
            paint.color = Color.parseColor(if (i == 0) "#F2B458" else "#87B4A3")
            canvas.drawCircle(250f, 250f, 110f, paint)
            val source = File.createTempFile("gallery", ".png", rule.activity.cacheDir)
            source.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            dir.addImage(rule.activity, Uri.fromFile(source))
            source.delete()
        }
        dir.draft().publish("m4a")
        rule.runOnUiThread { rule.activity.actionBar?.hide() }
        val vm = EditorViewModel(id, c.padRepository, c.settingsRepository.settings, c.ratesRepository.rates, c.appScope)
        rule.setContent {
            IntelliNoteTheme(ThemeMode.LIGHT) {
                EditorScreen(vm, autoFocus = false, onBack = {}, onOpenPad = {})
            }
        }
        rule.waitUntil(5000) { rule.onAllNodesWithContentDescription("Photo").fetchSemanticsNodes().size == 2 }
        rule.onNodeWithText("Voice recording").assertIsDisplayed()
        save(rule.activity.window.decorView, "media_gallery")
        rule.onNodeWithContentDescription("Remove attachment").performClick()
        rule.onNodeWithText("Remove").performClick()
        rule.waitUntil(5000) { dir.attachments().size == 2 }
    }

    private fun start(action: MediaAction) {
        rule.setContent {
            IntelliNoteTheme(ThemeMode.LIGHT) {
                var requested by remember { mutableStateOf<MediaAction?>(action) }
                NoteMedia(id, requested, { requested = null })
            }
        }
    }

    @Test fun recorder() {
        shadowOf(rule.activity.application).grantPermissions(Manifest.permission.RECORD_AUDIO)
        start(MediaAction.RECORD)
        rule.onNodeWithText("Record").performClick()
        ShadowSystemClock.advanceBy(Duration.ofSeconds(2))
        rule.mainClock.advanceTimeBy(1500)
        rule.onNodeWithText("Stop and save").assertIsDisplayed().assertIsEnabled()
        save(ShadowDialog.getLatestDialog().window!!.decorView, "media_recording")
        rule.onNodeWithText("Pause").performClick()
        rule.onNodeWithText("Resume").performClick()
        rule.onNodeWithText("Discard").performClick()
        rule.onNodeWithText("Stop and save").assertDoesNotExist()
        assertEquals(0, dir.listFiles().orEmpty().size)
    }

    @Test fun handwriting() {
        val c = rule.activity.container
        id = runBlocking { c.padRepository.createPad("Drawing test") }
        val vm = EditorViewModel(id, c.padRepository, c.settingsRepository.settings, c.ratesRepository.rates, c.appScope)
        rule.runOnUiThread { rule.activity.actionBar?.hide() }
        rule.setContent {
            IntelliNoteTheme(ThemeMode.LIGHT) { EditorScreen(vm, false, {}, {}) }
        }
        rule.onNodeWithContentDescription("Handwriting").performClick()
        val paper = rule.onNodeWithContentDescription("Write or sketch with a finger or stylus")
        fun stroke(vararg points: Pair<Float, Float>) = paper.performTouchInput {
            val offsets = points.map { Offset(it.first * width, it.second * height) }
            down(offsets.first())
            offsets.drop(1).forEach { moveTo(it) }
            up()
        }
        stroke(.14f to .31f, .42f to .16f, .61f to .25f)
        rule.onNodeWithContentDescription("Undo stroke").performClick()
        rule.onNodeWithContentDescription("Done").assertIsEnabled()
        rule.onNodeWithContentDescription("Redo stroke").performClick()
        rule.onNodeWithContentDescription("Eraser").performClick()
        rule.onNodeWithContentDescription("Stroke width").performClick()
        rule.onNodeWithContentDescription("Broad stroke").performClick()
        stroke(.4f to .1f, .4f to .25f)
        rule.onNodeWithContentDescription("Undo stroke").performClick()
        rule.onNodeWithContentDescription("Stroke width").performClick()
        rule.onNodeWithContentDescription("Medium stroke").performClick()
        rule.onNodeWithContentDescription("Ink colour").performClick()
        rule.onNodeWithContentDescription("Graphite ink").performClick()
        stroke(.2f to .28f, .2f to .44f, .82f to .44f, .82f to .28f)
        stroke(.57f to .27f, .69f to .21f, .88f to .30f)
        stroke(.43f to .44f, .43f to .33f, .56f to .33f, .56f to .44f)
        rule.onNodeWithContentDescription("Teal ink").performClick()
        rule.onNodeWithContentDescription("Teal ink").assertIsSelected()
        stroke(.09f to .46f, .33f to .45f, .61f to .46f, .92f to .45f)
        rule.onNodeWithContentDescription("Ink colour").performClick()
        rule.mainClock.advanceTimeBy(1000)
        save(rule.activity.window.decorView, "media_handwriting")
        rule.onNodeWithContentDescription("Save drawing").performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithContentDescription("Handwriting").fetchSemanticsNodes().isNotEmpty() }
        assertEquals("png", dir.attachments().single().extension)
    }
}
