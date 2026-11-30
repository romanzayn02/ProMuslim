package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SurahEntity::class,
        AyahEntity::class,
        PrayerCacheEntity::class,
        PrayerCompletionEntity::class,
        DailyAmalCompletionEntity::class,
        DailyExcuseDayEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ProMuslimDatabase : RoomDatabase() {

    abstract fun dao(): ProMuslimDao

    companion object {
        @Volatile
        private var INSTANCE: ProMuslimDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `amal_completions` (
                        `dateIso` TEXT NOT NULL,
                        `amalId` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        PRIMARY KEY(`dateIso`, `amalId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_excuse_days` (
                        `dateIso` TEXT NOT NULL,
                        `isExcused` INTEGER NOT NULL,
                        `isRamadanDay` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`dateIso`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ProMuslimDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ProMuslimDatabase::class.java,
                    "pro_muslim_local.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
