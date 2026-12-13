package com.intellinote.app

import android.app.Application
import android.content.Context
import com.intellinote.app.data.AppDatabase
import com.intellinote.app.data.PadRepository
import com.intellinote.app.rates.RatesRepository
import com.intellinote.app.settings.SettingsRepository
import com.intellinote.app.update.UpdateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers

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
    val padRepository: PadRepository by lazy { PadRepository(database.padDao()) }
    val settingsRepository = SettingsRepository(context)
    val ratesRepository = RatesRepository(context, appScope)
    val updateRepository = UpdateRepository(context, appScope)
}

val Context.container: AppContainer get() = (applicationContext as IntelliNoteApp).container
