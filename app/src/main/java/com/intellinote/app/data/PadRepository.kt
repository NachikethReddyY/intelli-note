package com.intellinote.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

private const val DAY_MILLIS = 24L * 60 * 60 * 1000
private const val TRASH_RETENTION_DAYS = 30L
private const val NAME_MAX = 80

/** Default name for a new note. */
const val UNTITLED = "Untitled Note"

class PadRepository(
    private val dao: PadDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    fun observePads(): Flow<List<Pad>> =
        dao.observeActive().map { list -> list.map(PadEntity::toPad) }

    /** Blank query -> observePads(). Otherwise FTS prefix search (AND of terms). */
    fun search(query: String): Flow<List<Pad>> {
        if (query.isBlank()) return observePads()
        val ftsQuery = buildFtsQuery(query) ?: return flowOf(emptyList())
        return dao.search(ftsQuery).map { list -> list.map(PadEntity::toPad) }
    }

    fun observePad(id: Long): Flow<Pad?> =
        dao.observe(id).map { it?.toPad() }

    suspend fun getPad(id: Long): Pad? = dao.get(id)?.toPad()

    suspend fun createPad(body: String = ""): Long {
        val now = clock()
        return dao.insert(PadEntity(body = body, name = nextUntitledName(), createdAt = now, updatedAt = now))
    }

    suspend fun updateBody(id: Long, body: String) {
        dao.updateBody(id, body, clock())
    }

    /** Renames a note. A blank name goes back to the default, "Untitled Note". */
    suspend fun rename(id: Long, name: String) {
        dao.updateName(id, name.trim().take(NAME_MAX).ifEmpty { UNTITLED }, clock())
    }

    /** "Untitled Note", then "Untitled Note 2", "… 3" …: one more than the highest number in use. */
    suspend fun nextUntitledName(): String {
        val used = dao.untitledNames().map { n ->
            if (n == UNTITLED) 1 else n.removePrefix("$UNTITLED ").toIntOrNull() ?: 0
        }
        val next = (used.maxOrNull() ?: 0) + 1
        return if (next == 1) UNTITLED else "$UNTITLED $next"
    }

    suspend fun setPinned(id: Long, pinned: Boolean) {
        dao.setPinned(id, pinned)
    }

    suspend fun moveToTrash(id: Long) {
        dao.setDeletedAt(id, clock())
    }

    suspend fun restore(id: Long) {
        dao.setDeletedAt(id, null)
    }

    suspend fun deletePermanently(id: Long) {
        dao.delete(id)
    }

    suspend fun duplicate(id: Long): Long? {
        val source = dao.get(id) ?: return null
        val now = clock()
        return dao.insert(PadEntity(body = source.body, name = source.name, pinned = false, createdAt = now, updatedAt = now))
    }

    /** Deletes blank pads and pads trashed more than 30 days ago. */
    suspend fun cleanUp() {
        dao.deleteBlank()
        dao.purgeDeletedBefore(clock() - TRASH_RETENTION_DAYS * DAY_MILLIS)
    }
}

/**
 * Converts a user query into an FTS4 MATCH expression: each whitespace-separated term is stripped of
 * non-letter/digit characters and becomes a quoted prefix term, joined with spaces (AND).
 * Returns null when no terms survive.
 */
internal fun buildFtsQuery(query: String): String? {
    val terms = query.split(Regex("\\s+"))
        .map { raw -> raw.filter { it.isLetterOrDigit() } }
        .filter { it.isNotEmpty() }
    if (terms.isEmpty()) return null
    return terms.joinToString(" ") { "\"$it\"*" }
}
