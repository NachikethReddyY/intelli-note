package com.intellinote.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.intellinote.app.data.Pad
import com.intellinote.app.data.PadRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MS = 150L

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class HomeViewModel(private val repo: PadRepository) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _loaded = MutableStateFlow(false)

    /** True once the first result set has arrived, so the UI can tell "loading" from "empty". */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    /** Number of active (not trashed) pads, regardless of the current query. */
    val totalCount: StateFlow<Int> = repo.observePads()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Pads matching the query. Blank query shows everything; otherwise debounced FTS search. */
    val pads: StateFlow<List<Pad>> = _query
        .debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
        .distinctUntilChanged()
        .flatMapLatest { repo.search(it) }
        .onEach { _loaded.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var lastDeletedId: Long? = null

    init {
        viewModelScope.launch { repo.cleanUp() }
    }

    fun onQueryChange(q: String) {
        _query.value = q
    }

    suspend fun createPad(): Long = repo.createPad()

    fun togglePin(pad: Pad) {
        viewModelScope.launch { repo.setPinned(pad.id, !pad.pinned) }
    }

    fun delete(pad: Pad) {
        lastDeletedId = pad.id
        viewModelScope.launch { repo.moveToTrash(pad.id) }
    }

    fun undoDelete() {
        val id = lastDeletedId ?: return
        lastDeletedId = null
        viewModelScope.launch { repo.restore(id) }
    }

    fun duplicate(pad: Pad) {
        viewModelScope.launch { repo.duplicate(pad.id) }
    }

    companion object {
        fun factory(repo: PadRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(repo) }
        }
    }
}
