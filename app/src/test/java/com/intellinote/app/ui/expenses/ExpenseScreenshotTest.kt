package com.intellinote.app.ui.expenses

import android.graphics.Bitmap
import android.graphics.Canvas
import org.robolectric.shadows.ShadowDialog
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.intellinote.app.IntelliNoteApp
import com.intellinote.app.container
import com.intellinote.app.settings.ThemeMode
import com.intellinote.app.ui.editor.EditorScreen
import com.intellinote.app.ui.editor.EditorViewModel
import com.intellinote.app.ui.theme.IntelliNoteTheme
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = IntelliNoteApp::class)
class ExpenseScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun tripBalancesAndDailyPayments() {
        val app = ApplicationProvider.getApplicationContext<IntelliNoteApp>().container
        val text = """
            People: William, Shaun, Asha, Kai, Lea, Dev

            # 17 December
            William + $20/6
            - Taxi ride
            Shaun + $170 / 6
            - Lunch

            # 18 December
            William + $50/6
            - Hotel
        """.trimIndent()
        val id = runBlocking { app.padRepository.createPad(text, "China trip expenses") }
        val vm = EditorViewModel(id, app.padRepository, app.settingsRepository.settings, app.ratesRepository.rates, app.appScope)
        rule.runOnUiThread { rule.activity.actionBar?.hide() }
        rule.setContent {
            IntelliNoteTheme(themeMode = ThemeMode.DARK) {
                EditorScreen(vm, autoFocus = false, onBack = {}, onOpenPad = {})
            }
        }
        awaitText("Shared expenses")
        awaitText("$28.33")
        rule.onNodeWithText("$240.00").assertIsDisplayed()
        save("editor")
        rule.onNodeWithText("Shared expenses").performClick()
        awaitText("Gets back $130.00")
        save("people")
        rule.onNodeWithText("Payments (3)").performClick()
        awaitText("Hotel")
        save("payments")
    }

    private fun awaitText(label: String) {
        rule.waitUntil(5_000) { rule.onAllNodes(hasText(label)).fetchSemanticsNodes().isNotEmpty() }
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
    }

    private fun save(name: String) {
        // A modal bottom sheet has its own full-screen dialog window over the activity.
        val image = rule.runOnIdle {
            val decor = rule.activity.window.decorView
            val result = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            decor.draw(canvas)
            if (name != "editor") {
                val sheet = ShadowDialog.getLatestDialog().window!!.decorView
                sheet.draw(canvas)
            }
            result
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "expenses_$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
