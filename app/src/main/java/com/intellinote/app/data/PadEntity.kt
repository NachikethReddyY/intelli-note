package com.intellinote.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pads",
    indices = [
        Index(value = ["updatedAt"]),
        Index(value = ["deletedAt"]),
    ],
)
data class PadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val body: String,
    val pinned: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    /** The note's own title. Empty for older notes, which fall back to their first line. */
    @ColumnInfo(defaultValue = "''") val name: String = "",
    val folderId: Long? = null,
)

fun PadEntity.toPad(): Pad = Pad(
    id = id,
    body = body,
    pinned = pinned,
    createdAt = createdAt,
    updatedAt = updatedAt,
    name = name,
    folderId = folderId,
)
