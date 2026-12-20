package com.intellinote.app.screenshots

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.text.TextRange
import androidx.test.core.app.ApplicationProvider
import com.intellinote.app.IntelliNoteApp
import com.intellinote.app.container
import com.intellinote.app.data.AppDatabase.Companion.WELCOME_PAD
import com.intellinote.app.settings.ThemeMode
import com.intellinote.app.ui.editor.EditorScreen
import com.intellinote.app.ui.editor.EditorViewModel
import com.intellinote.app.ui.home.HomeScreen
import com.intellinote.app.ui.home.HomeViewModel
import com.intellinote.app.ui.settings.SettingsScreen
import com.intellinote.app.ui.settings.SettingsViewModel
import com.intellinote.app.ui.theme.IntelliNoteTheme
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.test.performScrollToNode
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders real screens on the JVM (Robolectric native graphics) and writes PNGs to
 * app/build/screenshots. Run: ./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest*'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi", application = IntelliNoteApp::class)
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val c get() = ApplicationProvider.getApplicationContext<IntelliNoteApp>().container

    private fun seed() = runBlocking {
        val repo = c.padRepository
        if (repo.getPad(100) != null) return@runBlocking
        repo.createPad("# Trip to Lisbon\nFlights: $420 × 2\nHotel: €95 × 4 nights\nTotal in USD")
        repo.createPad("Groceries\nMilk 2.40\nBread 3.10\nCoffee beans 14")
        val pinned = repo.createPad("# Monthly budget\nrent = 1450\nutilities = 180\nrent + utilities")
        repo.setPinned(pinned, true)
        repo.createPad("Meeting notes — design review\nShip the new onboarding by Friday\nAsk Sam about icons")
    }

    private fun save(name: String) {
        rule.runOnUiThread { rule.activity.actionBar?.hide() }
        rule.waitForIdle()
        Thread.sleep(300)
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun editorUpdatesGrandTotalWhenAnEarlierPriceChanges() {
        val source = "# Lunch\nNoodles: 24\nTea: 6\ntotal\n\n# Dinner\nRice: 18\ntotal\ngrand total"
        val id = runBlocking { c.padRepository.createPad(source, "Meals") }
        val vm = EditorViewModel(id, c.padRepository, c.settingsRepository.settings, c.ratesRepository.rates, c.appScope)
        rule.setContent {
            IntelliNoteTheme { EditorScreen(vm, autoFocus = false, onBack = {}, onOpenPad = {}) }
        }
        rule.waitUntil(5000) { vm.results.value.source == source }
        rule.waitForIdle()
        rule.onNodeWithText("48").assertIsDisplayed()
        save("grand_total")
        val edited = source.replace("24", "25")
        val input = rule.onNodeWithContentDescription("Note body")
        val price = source.indexOf("24")
        input.performClick()
        input.performTextInputSelection(TextRange(price, price + 2))
        input.performTextInput("25")
        rule.waitForIdle()
        org.junit.Assert.assertEquals(edited, vm.state.value.text)
        rule.waitUntil(5000) { vm.results.value.source == edited }
        rule.waitForIdle()
        rule.onNodeWithText("49").assertIsDisplayed()
        rule.onNodeWithText("48").assertDoesNotExist()
    }

    @Test fun home_light() = home(ThemeMode.LIGHT, "home_light")
    @Test fun home_dark() = home(ThemeMode.DARK, "home_dark")

    private fun home(mode: ThemeMode, name: String) {
        seed()
        rule.setContent {
            IntelliNoteTheme(themeMode = mode) {
                HomeScreen(HomeViewModel(c.padRepository), {}, {}, {})
            }
        }
        rule.mainClock.advanceTimeBy(1000)
        save(name)
    }

    @Test fun home_update() {
        seed()
        val update = com.intellinote.app.update.UpdateState(
            available = com.intellinote.app.update.Release("0.0-beta.2", "https://example.invalid/a.apk", 0, ""),
        )
        rule.setContent {
            IntelliNoteTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(HomeViewModel(c.padRepository), {}, {}, {}, update = update)
            }
        }
        rule.mainClock.advanceTimeBy(1000)
        save("home_update")
    }

    @Test fun settings_updates() {
        rule.setContent {
            IntelliNoteTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(SettingsViewModel(c.settingsRepository, c.ratesRepository, c.updateRepository), onBack = {})
            }
        }
        rule.onNode(androidx.compose.ui.test.hasScrollToNodeAction())
            .performScrollToNode(androidx.compose.ui.test.hasText("Check automatically"))
        rule.mainClock.advanceTimeBy(500)
        save("settings_updates")
    }

    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun formatted_note() {
        val source = "# Shopping list\n- [x] Sketchbook\n- [ ] Pencils\n\n**Budget** for supplies\nPaper: 12 × 4 =\nInk: 5 × 3\nTotal: sum\n\n# Print schedule\n**Friday** · ==Collect the paper==\n**Saturday** · Test the first edition\n\n> Keep a proof for the studio."
        val id = runBlocking { c.padRepository.createPad(source, "Studio essentials") }
        val vm = EditorViewModel(id, c.padRepository, c.settingsRepository.settings, c.ratesRepository.rates, c.appScope)
        rule.setContent {
            IntelliNoteTheme(themeMode = ThemeMode.LIGHT) { EditorScreen(vm, autoFocus = false, onBack = {}, onOpenPad = {}) }
        }
        rule.waitUntil(5000) { vm.results.value.source == source }
        rule.mainClock.advanceTimeBy(1000)
        save("formatted_note")
        rule.onNodeWithContentDescription("Pencils").performClick()
        rule.waitUntil(5000) { "- [x] Pencils" in vm.state.value.text }
        val index = source.indexOf('=') + 1
        val input = rule.onAllNodes(hasSetTextAction())[1]
        input.performClick()
        input.performTextInputSelection(TextRange(index))
        input.performTextInput("\n")
        rule.waitForIdle()
        org.junit.Assert.assertEquals(source.replace("[ ]", "[x]").replaceFirst("=\n", "=\n\n"), vm.state.value.text)
        rule.onNodeWithContentDescription("Undo typing").performClick()
        rule.waitUntil(5000) { vm.state.value.text == source.replace("[ ]", "[x]") }
        input.performTextInputSelection(TextRange(source.indexOf("Ink:"), source.indexOf("Ink:") + 3))
        rule.onNodeWithContentDescription("Format text").performClick()
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithContentDescription("Underline").performClick()
        rule.waitUntil(5000) { "++Ink++" in vm.state.value.text }
    }

    @Test fun editor_light() = editor(ThemeMode.LIGHT, "editor_light")
    @Test fun editor_dark() = editor(ThemeMode.DARK, "editor_dark")

    private fun editor(mode: ThemeMode, name: String) {
        val id = runBlocking { c.padRepository.createPad(WELCOME_PAD) }
        val vm = EditorViewModel(id, c.padRepository, c.settingsRepository.settings, c.ratesRepository.rates, c.appScope)
        rule.setContent {
            IntelliNoteTheme(themeMode = mode) { EditorScreen(vm, autoFocus = false, onBack = {}, onOpenPad = {}) }
        }
        rule.mainClock.advanceTimeBy(1500)
        save(name)
    }

    @Test fun editor_pixel() {
        runBlocking { c.settingsRepository.setNoteFont(com.intellinote.app.settings.NoteFont.PIXEL, "square") }
        try { editor(ThemeMode.LIGHT, "editor_pixel") } finally {
            runBlocking { c.settingsRepository.setNoteFont(com.intellinote.app.settings.NoteFont.SANS) }
        }
    }

    @Test fun settings_dark() {
        rule.setContent {
            IntelliNoteTheme(themeMode = ThemeMode.DARK) {
                SettingsScreen(SettingsViewModel(c.settingsRepository, c.ratesRepository, c.updateRepository), onBack = {})
            }
        }
        save("settings_dark")
    }

    @Test fun settings_light() {
        rule.setContent {
            IntelliNoteTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(SettingsViewModel(c.settingsRepository, c.ratesRepository, c.updateRepository), onBack = {})
            }
        }
        save("settings_light")
    }
}
