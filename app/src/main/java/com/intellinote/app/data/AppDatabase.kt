package com.intellinote.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [PadEntity::class, PadFts::class], version = 2, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {

    abstract fun padDao(): PadDao

    companion object {
        private const val DB_NAME = "intellinote.db"

        /** Adds the note's own title. Existing notes keep an empty name and show their first line. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pads ADD COLUMN name TEXT NOT NULL DEFAULT ''")
            }
        }

        const val WELCOME_PAD = """# Welcome to Intelli Note
Notes that can do math. Type on any line —
answers appear on the right.

// Everyday math
Coffee: 4.50 × 2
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
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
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
