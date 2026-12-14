package com.intellinote.app.rates

import android.content.Context
import android.database.sqlite.SQLiteException
import com.intellinote.app.data.ExchangeRate
import com.intellinote.app.data.ExchangeRateDao
import com.intellinote.engine.currency.CurrencyCatalog
import com.intellinote.engine.currency.RatesSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

internal const val RATE_INTERVAL_MS = 12 * 60 * 60 * 1000L

data class RatesState(val updatedAtMillis: Long?, val refreshing: Boolean = false, val error: String? = null)

/** Serve built-in values immediately, then the last successful Room snapshot even when offline. */
class RatesRepository(
    context: Context,
    private val scope: CoroutineScope,
    private val dao: ExchangeRateDao,
    private val download: () -> RatesSnapshot = ::downloadRates,
) {
    private val _state = MutableStateFlow(RatesState(updatedAtMillis = null))
    val state: StateFlow<RatesState> = _state.asStateFlow()

    private val _rates = MutableStateFlow(CurrencyCatalog.defaultRatesPerUsd)
    val rates: StateFlow<Map<String, Double>> = _rates.asStateFlow()

    private val refreshLock = Mutex()
    private var lastCheck: Long? = null
    private val initialLoad = scope.launch(Dispatchers.IO) {
        try {
            apply(dao.all())
            // Retain the legacy cache until its values have been written to Room.
            val file = File(context.filesDir, "rates.json")
            if (lastCheck == null && file.isFile) {
                val cached = runCatching { CurrencyCatalog.parseOpenErApi(file.readText()) }.getOrNull()
                if (cached != null && save(cached, file.lastModified())) file.delete()
            }
        } catch (_: SQLiteException) {
            _state.update { it.copy(error = "Couldn’t load saved rates. Using built-in values.") }
        }
    }

    fun refreshIfStale(maxAgeMillis: Long = RATE_INTERVAL_MS) {
        scope.launch { updateIfNeeded(maxAgeMillis) }
    }

    fun refresh() {
        scope.launch { updateIfNeeded(maxAgeMillis = 0) }
    }

    /** Both the foreground and JobScheduler wait for disk loading before checking cache age. */
    internal suspend fun updateIfNeeded(maxAgeMillis: Long = RATE_INTERVAL_MS) {
        initialLoad.join()
        if (!refreshLock.tryLock()) return
        try {
            val age = lastCheck?.let { System.currentTimeMillis() - it }
            if (age != null && age in 0 until maxAgeMillis) return
            _state.update { it.copy(refreshing = true, error = null) }
            val snapshot = withContext(Dispatchers.IO) { download() }
            check(save(snapshot, System.currentTimeMillis()))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _state.update { it.copy(error = "Couldn’t update rates. Using saved values.") }
        } finally {
            _state.update { it.copy(refreshing = false) }
            refreshLock.unlock()
        }
    }

    private suspend fun save(snapshot: RatesSnapshot, fetchedAt: Long): Boolean {
        if (snapshot.updatedAtEpochSeconds !in 1..Long.MAX_VALUE / 1_000) return false
        val publishedAt = snapshot.updatedAtEpochSeconds * 1_000
        if (publishedAt < (_state.value.updatedAtMillis ?: 0)) return false
        val rows = snapshot.ratesPerUsd.mapNotNull { (code, rate) ->
            if (code !in CurrencyCatalog.defaultRatesPerUsd || rate <= 0 || !rate.isFinite()) return@mapNotNull null
            ExchangeRate(code, if (code == "USD") 1.0 else rate, publishedAt, fetchedAt)
        }
        if (rows.none { it.code != "USD" }) return false
        dao.save(rows)
        apply(rows)
        return true
    }

    private fun apply(rows: List<ExchangeRate>) {
        _rates.value = _rates.value + rows.associate { it.code to it.perUsd }
        lastCheck = rows.mapNotNull { it.fetchedAt }.maxOrNull()
        _state.update { it.copy(updatedAtMillis = rows.mapNotNull { row -> row.publishedAt }.maxOrNull()) }
    }
}

private fun downloadRates(): RatesSnapshot {
    val conn = URL("https://open.er-api.com/v6/latest/USD").openConnection() as HttpURLConnection
    conn.connectTimeout = 10_000
    conn.readTimeout = 10_000
    conn.setRequestProperty("Accept", "application/json")
    try {
        if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
        val json = conn.inputStream.bufferedReader().use { it.readText() }
        return CurrencyCatalog.parseOpenErApi(json) ?: error("Bad response")
    } finally {
        conn.disconnect()
    }
}
