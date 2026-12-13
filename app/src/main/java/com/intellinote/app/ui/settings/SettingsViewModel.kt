package com.intellinote.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.intellinote.app.rates.RatesRepository
import com.intellinote.app.rates.RatesState
import com.intellinote.app.settings.AppSettings
import com.intellinote.app.settings.NoteFont
import com.intellinote.app.settings.SettingsRepository
import com.intellinote.app.settings.ThemeMode
import com.intellinote.app.update.UpdateRepository
import com.intellinote.app.update.UpdateState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepo: SettingsRepository,
    private val ratesRepo: RatesRepository,
    private val updateRepo: UpdateRepository,
) : ViewModel() {

    val update: StateFlow<UpdateState> = updateRepo.state
    val installedVersion: String get() = updateRepo.installedVersion

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoCheckUpdates(enabled) }
    }

    fun checkForUpdates() = updateRepo.check()

    fun installUpdate() = updateRepo.update()

    val settings: StateFlow<AppSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val rates: StateFlow<RatesState> = ratesRepo.state

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDynamicColor(enabled) }
    }

    fun setDecimalPlaces(places: Int) {
        viewModelScope.launch { settingsRepo.setDecimalPlaces(places) }
    }

    fun setThousandsSeparator(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setThousandsSeparator(enabled) }
    }

    fun setAutoUpdateRates(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoUpdateRates(enabled) }
    }

    fun setNoteFont(font: NoteFont, style: String) {
        viewModelScope.launch { settingsRepo.setNoteFont(font, style) }
    }

    fun refreshRates() {
        ratesRepo.refresh()
    }

    companion object {
        fun factory(
            settingsRepo: SettingsRepository,
            ratesRepo: RatesRepository,
            updateRepo: UpdateRepository,
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { SettingsViewModel(settingsRepo, ratesRepo, updateRepo) }
            }
    }
}
