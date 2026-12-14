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
import kotlinx.coroutines.flow.combine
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

    val folders = repo.folders().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val selected = MutableStateFlow<Long?>(null)
    val folder = selected.asStateFlow()

    fun selectFolder(id: Long?) {
        _query.value = ""
        selected.value = id
    }

    fun saveFolder(id: Long?, name: String, moveId: Long? = null) {
        viewModelScope.launch {
            if (id == null) {
                val created = repo.createFolder(name)
                if (moveId != null) repo.move(moveId, created) else selectFolder(created)
            } else repo.renameFolder(id, name)
        }
    }

    fun deleteFolder(id: Long) {
        viewModelScope.launch {
            repo.deleteFolder(id)
            if (selected.value == id) selectFolder(null)
        }
    }

    fun move(id: Long, folderId: Long?) {
        viewModelScope.launch { repo.move(id, folderId) }
    }

    /** Pads matching the query. Blank query shows everything; otherwise debounced FTS search. */
    val pads: StateFlow<List<Pad>> = _query
        .debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
        .distinctUntilChanged()
        .flatMapLatest { repo.search(it) }
        .combine(selected) { notes, id -> if (id == null) notes else notes.filter { it.folderId == id } }
        .onEach { _loaded.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var lastDeletedId: Long? = null

    init {
        viewModelScope.launch { repo.cleanUp() }
    }

    fun onQueryChange(q: String) {
        _query.value = q
    }

    suspend fun createPad(): Long = repo.createPad(folderId = selected.value)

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
