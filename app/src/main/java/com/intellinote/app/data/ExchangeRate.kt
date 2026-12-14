package com.intellinote.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

/** The provider's publication time differs from the time this device last checked. */
@Entity(tableName = "exchange_rates")
data class ExchangeRate(
    @PrimaryKey val code: String,
    val perUsd: Double,
    val publishedAt: Long?,
    val fetchedAt: Long?,
)

@Dao
interface ExchangeRateDao {
    @Query("SELECT * FROM exchange_rates")
    suspend fun all(): List<ExchangeRate>

    /** Room wraps the list in one transaction, retaining prior rows missing from partial updates. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(rows: List<ExchangeRate>)
}
