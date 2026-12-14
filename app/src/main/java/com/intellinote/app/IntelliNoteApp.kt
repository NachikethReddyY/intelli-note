package com.intellinote.app

import android.app.Application
import android.content.Context
import com.intellinote.app.data.AppDatabase
import com.intellinote.app.data.PadRepository
import com.intellinote.app.rates.RatesRepository
import com.intellinote.app.rates.RatesRefreshService
import com.intellinote.app.settings.SettingsRepository
import com.intellinote.app.update.UpdateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

class IntelliNoteApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Manual dependency container; one instance per process. */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val database: AppDatabase by lazy { AppDatabase.create(context) }
    val padRepository: PadRepository by lazy {
        PadRepository(database.padDao(), mediaRoot = File(context.noBackupFilesDir, "notes"))
    }
    val settingsRepository = SettingsRepository(context)
    val ratesRepository = RatesRepository(context, appScope, database.exchangeRateDao())
    val updateRepository = UpdateRepository(context, appScope)

    init {
        appScope.launch {
            settingsRepository.settings
                .map { it.autoUpdateRates }
                .distinctUntilChanged()
                .collect { RatesRefreshService.configure(context, it) }
        }
    }
}

val Context.container: AppContainer get() = (applicationContext as IntelliNoteApp).container
