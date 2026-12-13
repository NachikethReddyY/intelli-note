package com.intellinote.app.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.intellinote.app.data.PadRepository
import com.intellinote.app.data.UNTITLED
import com.intellinote.app.settings.AppSettings
import com.intellinote.engine.Engine
import com.intellinote.engine.Formatter
import com.intellinote.engine.LineResult
import com.intellinote.engine.units.UnitRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EditorState(
    val loaded: Boolean = false,
    val text: String = "",
    val title: String = "",
    val pinned: Boolean = false,
    val updatedAt: Long = 0L,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class EditorViewModel(
    private val padId: Long,
    private val repo: PadRepository,
    settings: Flow<AppSettings>,
    rates: Flow<Map<String, Double>>,
    /** Outlives the ViewModel so the final save is never cancelled. */
    private val appScope: CoroutineScope,
) : ViewModel() {

    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state

    private val text = MutableStateFlow<String?>(null)

    val settings: StateFlow<AppSettings> = settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    private var lastSaved: String? = null

    private val registry: Flow<UnitRegistry> = rates
        .distinctUntilChanged()
        .map { UnitRegistry.default().withRates(it) }
        .flowOn(Dispatchers.Default)

    /** One [LineResult] per line of the current text. */
    val results: StateFlow<List<LineResult>> = combine(text.filterNotNull(), settings, registry) { t, s, r -> Triple(t, s, r) }
        .mapLatest { (t, s, r) ->
            Engine(registry = r, formatter = Formatter(s.decimalPlaces, s.thousandsSeparator)).evaluate(t)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            val pad = repo.getPad(padId)
            val body = pad?.body.orEmpty()
            lastSaved = body
            text.value = body
            _state.value = EditorState(
                loaded = true,
                text = body,
                title = pad?.title.orEmpty(),
                pinned = pad?.pinned ?: false,
                updatedAt = pad?.updatedAt ?: System.currentTimeMillis(),
            )
        }
        viewModelScope.launch {
            text.filterNotNull().drop(1).debounce(400).collect { save(it) }
        }
    }

    fun onTextChange(newText: String) {
        if (newText == _state.value.text) return
        _state.value = _state.value.copy(text = newText, updatedAt = System.currentTimeMillis())
        text.value = newText
    }

    /** Renames the note; a blank name becomes "Untitled Note". */
    fun rename(name: String) {
        val clean = name.trim().take(80).ifEmpty { UNTITLED }
        _state.value = _state.value.copy(title = clean, updatedAt = System.currentTimeMillis())
        viewModelScope.launch { repo.rename(padId, clean) }
    }

    fun togglePin() {
        val pinned = !_state.value.pinned
        _state.value = _state.value.copy(pinned = pinned)
        viewModelScope.launch { repo.setPinned(padId, pinned) }
    }

    fun delete() {
        lastSaved = _state.value.text // prevent a save racing the delete
        appScope.launch { repo.moveToTrash(padId) }
    }

    fun duplicate(onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            flush()
            repo.duplicate(padId)?.let(onCreated)
        }
    }

    private suspend fun save(body: String) {
        if (body == lastSaved) return
        lastSaved = body
        repo.updateBody(padId, body)
    }

    private suspend fun flush() = save(_state.value.text)

    override fun onCleared() {
        val body = _state.value.text
        val loaded = _state.value.loaded
        appScope.launch {
            when {
                !loaded -> Unit
                body.isBlank() -> repo.deletePermanently(padId)
                body != lastSaved -> repo.updateBody(padId, body)
            }
        }
    }

    companion object {
        fun factory(
            padId: Long,
            repo: PadRepository,
            settings: Flow<AppSettings>,
            rates: Flow<Map<String, Double>>,
            appScope: CoroutineScope,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { EditorViewModel(padId, repo, settings, rates, appScope) }
        }
    }
}
