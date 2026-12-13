package com.intellinote.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PadDao {

    @Query(
        "SELECT * FROM pads WHERE deletedAt IS NULL " +
            "ORDER BY pinned DESC, updatedAt DESC"
    )
    fun observeActive(): Flow<List<PadEntity>>

    @Query(
        "SELECT pads.* FROM pads " +
            "JOIN pads_fts ON pads.rowid = pads_fts.rowid " +
            "WHERE pads_fts MATCH :ftsQuery AND pads.deletedAt IS NULL " +
            "ORDER BY pads.pinned DESC, pads.updatedAt DESC"
    )
    fun search(ftsQuery: String): Flow<List<PadEntity>>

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

    @Query("SELECT name FROM pads WHERE deletedAt IS NULL AND name LIKE 'Untitled Note%'")
    suspend fun untitledNames(): List<String>

    @Query("UPDATE pads SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE pads SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun setDeletedAt(id: Long, deletedAt: Long?)

    @Query("DELETE FROM pads WHERE id = :id")
    suspend fun delete(id: Long)

    /** Blank means only whitespace (spaces, tabs, CR, LF, FF, VT), matching String.isBlank(). */
    @Query("DELETE FROM pads WHERE trim(body, ' ' || char(9, 10, 11, 12, 13)) = ''")
    suspend fun deleteBlank()

    @Query("DELETE FROM pads WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeDeletedBefore(cutoff: Long)
}
