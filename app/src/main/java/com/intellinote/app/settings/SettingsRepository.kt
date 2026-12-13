package com.intellinote.app.settings

import android.content.Context
import java.io.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Typeface used for note text (all Geist, bundled). */
enum class NoteFont { SANS, SERIF, MONO, PIXEL }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val decimalPlaces: Int = 4,
    val thousandsSeparator: Boolean = true,
    val autoUpdateRates: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val noteFont: NoteFont = NoteFont.SANS,
    /** Style variant within [noteFont] (e.g. "heart" for Geist Serif, "grid" for Geist Pixel). */
    val noteFontStyle: String = "",
)

private const val MIN_DECIMAL_PLACES = 0
private const val MAX_DECIMAL_PLACES = 10

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> prefs.toAppSettings() }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDecimalPlaces(places: Int) {
        dataStore.edit { it[KEY_DECIMAL_PLACES] = places.coerceIn(MIN_DECIMAL_PLACES, MAX_DECIMAL_PLACES) }
    }

    suspend fun setThousandsSeparator(enabled: Boolean) {
        dataStore.edit { it[KEY_THOUSANDS_SEPARATOR] = enabled }
    }

    suspend fun setAutoUpdateRates(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_UPDATE_RATES] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setNoteFont(font: NoteFont, style: String = "") {
        dataStore.edit {
            it[KEY_NOTE_FONT] = font.name
            it[KEY_NOTE_FONT_STYLE] = style
        }
    }

    private companion object {
        val KEY_NOTE_FONT = stringPreferencesKey("note_font")
        val KEY_NOTE_FONT_STYLE = stringPreferencesKey("note_font_style")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val KEY_DECIMAL_PLACES = intPreferencesKey("decimal_places")
        val KEY_THOUSANDS_SEPARATOR = booleanPreferencesKey("thousands_separator")
        val KEY_AUTO_UPDATE_RATES = booleanPreferencesKey("auto_update_rates")
        val KEY_AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")

        fun Preferences.toAppSettings(): AppSettings {
            val defaults = AppSettings()
            return AppSettings(
                themeMode = this[KEY_THEME_MODE]
                    ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                    ?: defaults.themeMode,
                dynamicColor = this[KEY_DYNAMIC_COLOR] ?: defaults.dynamicColor,
                decimalPlaces = (this[KEY_DECIMAL_PLACES] ?: defaults.decimalPlaces)
                    .coerceIn(MIN_DECIMAL_PLACES, MAX_DECIMAL_PLACES),
                thousandsSeparator = this[KEY_THOUSANDS_SEPARATOR] ?: defaults.thousandsSeparator,
                autoUpdateRates = this[KEY_AUTO_UPDATE_RATES] ?: defaults.autoUpdateRates,
                autoCheckUpdates = this[KEY_AUTO_CHECK_UPDATES] ?: defaults.autoCheckUpdates,
                noteFont = this[KEY_NOTE_FONT]
                    ?.let { name -> NoteFont.entries.firstOrNull { it.name == name } }
                    ?: defaults.noteFont,
                noteFontStyle = this[KEY_NOTE_FONT_STYLE] ?: defaults.noteFontStyle,
            )
        }
    }
}
