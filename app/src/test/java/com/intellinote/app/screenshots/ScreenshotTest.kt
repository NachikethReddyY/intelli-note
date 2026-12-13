package com.intellinote.app.screenshots

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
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
                SettingsScreen(SettingsViewModel(c.settingsRepository, c.ratesRepository), onBack = {})
            }
        }
        save("settings_dark")
    }

    @Test fun settings_light() {
        rule.setContent {
            IntelliNoteTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(SettingsViewModel(c.settingsRepository, c.ratesRepository), onBack = {})
            }
        }
        save("settings_light")
    }
}
