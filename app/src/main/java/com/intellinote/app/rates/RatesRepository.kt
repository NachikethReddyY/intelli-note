package com.intellinote.app.rates

import android.content.Context
import com.intellinote.engine.currency.CurrencyCatalog
import com.intellinote.engine.currency.RatesSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class RatesState(val updatedAtMillis: Long?, val refreshing: Boolean = false, val error: String? = null)

/**
 * Keeps exchange rates fresh. Rates are cached on disk so currency conversion works offline;
 * if nothing was ever downloaded, the engine's bundled snapshot is used.
 */
class RatesRepository(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val cacheFile = File(context.filesDir, "rates.json")

    private val _state = MutableStateFlow(RatesState(updatedAtMillis = null))
    val state: StateFlow<RatesState> = _state.asStateFlow()

    private val _rates = MutableStateFlow(CurrencyCatalog.defaultRatesPerUsd)
    /** Units of each currency per 1 USD. */
    val rates: StateFlow<Map<String, Double>> = _rates.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            runCatching { cacheFile.takeIf { it.exists() }?.readText() }
                .getOrNull()
                ?.let { CurrencyCatalog.parseOpenErApi(it) }
                ?.let(::apply)
        }
    }

    /** Refresh if the cached rates are older than [maxAgeMillis]. */
    fun refreshIfStale(maxAgeMillis: Long = 12 * 60 * 60 * 1000L) {
        val updated = _state.value.updatedAtMillis
        if (updated == null || System.currentTimeMillis() - updated > maxAgeMillis) refresh()
    }

    fun refresh() {
        if (_state.value.refreshing) return
        _state.update { it.copy(refreshing = true, error = null) }
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { download() } }
            result.onSuccess { (json, snapshot) ->
                withContext(Dispatchers.IO) { runCatching { cacheFile.writeText(json) } }
                apply(snapshot)
                _state.update { it.copy(refreshing = false, error = null) }
            }.onFailure {
                _state.update { it.copy(refreshing = false, error = "Couldn't update rates. Check your connection.") }
            }
        }
    }

    private fun apply(snapshot: RatesSnapshot) {
        _rates.value = CurrencyCatalog.defaultRatesPerUsd + snapshot.ratesPerUsd
        _state.update { it.copy(updatedAtMillis = snapshot.updatedAtEpochSeconds * 1000) }
    }

    private fun download(): Pair<String, RatesSnapshot> {
        val conn = URL(ENDPOINT).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("Accept", "application/json")
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            val json = conn.inputStream.bufferedReader().use { it.readText() }
            val snapshot = CurrencyCatalog.parseOpenErApi(json) ?: error("Bad response")
            return json to snapshot
        } finally {
            conn.disconnect()
        }
    }

    private companion object {
        const val ENDPOINT = "https://open.er-api.com/v6/latest/USD"
    }
}
