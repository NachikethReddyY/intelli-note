package com.intellinote.app.data

import androidx.room.Entity
import androidx.room.Fts4

@Fts4(contentEntity = PadEntity::class)
@Entity(tableName = "pads_fts")
data class PadFts(val body: String)
