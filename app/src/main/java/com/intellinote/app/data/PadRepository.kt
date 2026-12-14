package com.intellinote.app.data

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    private val mediaRoot: File? = null,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    fun folders() = dao.folders()
    suspend fun createFolder(name: String) = dao.insertFolder(FolderEntity(name = name.trim()))
    suspend fun renameFolder(id: Long, name: String) = dao.renameFolder(id, name.trim())
    suspend fun deleteFolder(id: Long) = dao.deleteFolder(id)
    suspend fun move(id: Long, folderId: Long?) = dao.move(id, folderId)

    fun observePads(): Flow<List<Pad>> =
        dao.observeActive().map { list -> list.map(PadEntity::toPad) }

    /** Blank query -> observePads(). Otherwise FTS prefix search (AND of terms). */
    fun search(query: String): Flow<List<Pad>> {
        if (query.isBlank()) return observePads()
        val ftsQuery = buildFtsQuery(query) ?: return flowOf(emptyList())
        return dao.search(ftsQuery, query.trim()).map { list -> list.map(PadEntity::toPad) }
    }

    fun observePad(id: Long): Flow<Pad?> =
        dao.observe(id).map { it?.toPad() }

    suspend fun getPad(id: Long): Pad? = dao.get(id)?.toPad()

    suspend fun createPad(body: String = "", name: String = "", folderId: Long? = null): Long {
        val now = clock()
        return dao.insert(PadEntity(body = body, folderId = folderId, name = name.trim().take(NAME_MAX), createdAt = now, updatedAt = now))
    }

    suspend fun updateBody(id: Long, body: String) {
        dao.updateBody(id, body, clock())
    }

    /** Renames a note. A blank name uses the first line. */
    suspend fun rename(id: Long, name: String) {
        dao.updateName(id, name.trim().take(NAME_MAX), clock())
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
        withContext(Dispatchers.IO) { mediaRoot?.resolve(id.toString())?.deleteRecursively() }
    }

    suspend fun duplicate(id: Long): Long? {
        val source = dao.get(id) ?: return null
        val now = clock()
        val copy = dao.insert(source.copy(id = 0, pinned = false, createdAt = now, updatedAt = now, deletedAt = null))
        withContext(Dispatchers.IO) {
            val original = mediaRoot?.resolve(id.toString())
            if (original != null && original.isDirectory) {
                original.copyRecursively(mediaRoot.resolve(copy.toString()), onError = { _, _ -> OnErrorAction.SKIP })
            }
        }
        return copy
    }

    /** Deletes blank pads and pads trashed more than 30 days ago. */
    suspend fun cleanUp() {
        dao.expiredIds(clock() - TRASH_RETENTION_DAYS * DAY_MILLIS).forEach { deletePermanently(it) }
        dao.blankIds().forEach { id ->
            if (!hasMedia(id)) deletePermanently(id)
        }
    }

    suspend fun hasMedia(id: Long): Boolean = withContext(Dispatchers.IO) {
        mediaRoot?.resolve(id.toString())?.walkTopDown()?.any { it.isFile && it.length() > 0 } == true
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
