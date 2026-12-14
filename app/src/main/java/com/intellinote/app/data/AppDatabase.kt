package com.intellinote.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.intellinote.engine.currency.CurrencyCatalog

@Database(
    entities = [PadEntity::class, PadFts::class, FolderEntity::class, ExchangeRate::class],
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun padDao(): PadDao
    abstract fun exchangeRateDao(): ExchangeRateDao

    companion object {
        private const val DB_NAME = "intellinote.db"

        /** Adds the note's own title. Existing notes keep an empty name and show their first line. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pads ADD COLUMN name TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE folders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)")
                db.execSQL("ALTER TABLE pads ADD COLUMN folderId INTEGER")
                db.execSQL(
                    "CREATE TABLE exchange_rates (code TEXT NOT NULL PRIMARY KEY, perUsd REAL NOT NULL, " +
                        "publishedAt INTEGER, fetchedAt INTEGER)",
                )
                seedRates(db)
            }
        }

        private fun seedRates(db: SupportSQLiteDatabase) {
            CurrencyCatalog.defaultRatesPerUsd.forEach { (code, value) ->
                db.execSQL("INSERT INTO exchange_rates (code, perUsd) VALUES (?, ?)", arrayOf(code, value))
            }
        }

        const val WELCOME_PAD = """# Welcome to Inteli Note
Type a calculation on any line. Add = to see the answer beside it.

// Everyday math
Coffee: $4.50 × 2 =
Lunch: $12.80
Tip: 18% of prev
Total: sum

// Conversions
5 km in miles
72 °F to °C
3 GB in MB
$120 in EUR

// Variables
rent = 1450
rent × 12

// Dates & time
today + 3 weeks
time in Tokyo"""

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DB_NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        seedRates(db)
                        val now = System.currentTimeMillis()
                        db.execSQL(
                            "INSERT INTO pads (body, pinned, createdAt, updatedAt, deletedAt) VALUES (?, 0, ?, ?, NULL)",
                            arrayOf<Any>(WELCOME_PAD, now, now),
                        )
                    }
                })
                .build()
    }
}
