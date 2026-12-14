package com.intellinote.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PadDao {
    @Query("SELECT * FROM folders ORDER BY name COLLATE NOCASE")
    fun folders(): Flow<List<FolderEntity>>

    @Insert
    suspend fun insertFolder(folder: FolderEntity): Long

    @Query("UPDATE folders SET name = :name WHERE id = :id")
    suspend fun renameFolder(id: Long, name: String)

    @Query("UPDATE pads SET folderId = :folderId WHERE id = :id")
    suspend fun move(id: Long, folderId: Long?)

    @Query("UPDATE pads SET folderId = NULL WHERE folderId = :id")
    suspend fun unfile(id: Long)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun removeFolder(id: Long)

    @Transaction
    suspend fun deleteFolder(id: Long) {
        unfile(id)
        removeFolder(id)
    }


    @Query(
        "SELECT * FROM pads WHERE deletedAt IS NULL " +
            "ORDER BY pinned DESC, updatedAt DESC"
    )
    fun observeActive(): Flow<List<PadEntity>>

    @Query(
        "SELECT pads.* FROM pads " +
            "WHERE deletedAt IS NULL AND (instr(lower(name), lower(:titleQuery)) > 0 " +
            "OR id IN (SELECT rowid FROM pads_fts WHERE pads_fts MATCH :ftsQuery)) " +
            "ORDER BY pads.pinned DESC, pads.updatedAt DESC"
    )
    fun search(ftsQuery: String, titleQuery: String): Flow<List<PadEntity>>

    @Query("SELECT * FROM pads WHERE id = :id")
    fun observe(id: Long): Flow<PadEntity?>

    @Query("SELECT * FROM pads WHERE id = :id")
    suspend fun get(id: Long): PadEntity?

    @Insert
    suspend fun insert(entity: PadEntity): Long

    @Query("UPDATE pads SET body = :body, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateBody(id: Long, body: String, updatedAt: Long)

    @Query("UPDATE pads SET name = :name, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateName(id: Long, name: String, updatedAt: Long)

    @Query("UPDATE pads SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE pads SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun setDeletedAt(id: Long, deletedAt: Long?)

    @Query("DELETE FROM pads WHERE id = :id")
    suspend fun delete(id: Long)

    /** Blank means only whitespace (spaces, tabs, CR, LF, FF, VT), matching String.isBlank(). */
    @Query("SELECT id FROM pads WHERE name = '' AND trim(body, ' ' || char(9, 10, 11, 12, 13)) = ''")
    suspend fun blankIds(): List<Long>

    @Query("SELECT id FROM pads WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun expiredIds(cutoff: Long): List<Long>
}
