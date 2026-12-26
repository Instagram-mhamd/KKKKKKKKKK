package com.abdulrahmandawood.quran.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.abdulrahmandawood.quran.data.local.dao.QuranDao
import com.abdulrahmandawood.quran.data.local.entity.AyahEntity
import com.abdulrahmandawood.quran.data.local.entity.BookmarkEntity
import com.abdulrahmandawood.quran.data.local.entity.JuzEntity
import com.abdulrahmandawood.quran.data.local.entity.KhatmahHistoryEntity
import com.abdulrahmandawood.quran.data.local.entity.KhatmahPlanEntity
import com.abdulrahmandawood.quran.data.local.entity.NoteEntity
import com.abdulrahmandawood.quran.data.local.entity.QuranPageEntity
import com.abdulrahmandawood.quran.data.local.entity.SurahEntity
import com.abdulrahmandawood.quran.data.local.entity.TasbeehEntity
import com.abdulrahmandawood.quran.data.local.entity.DailyActivityEntity
import com.abdulrahmandawood.quran.data.local.entity.TasbeehSessionEntity

@Database(
    entities = [
        SurahEntity::class,
        JuzEntity::class,
        QuranPageEntity::class,
        AyahEntity::class,
        BookmarkEntity::class,
        NoteEntity::class,
        KhatmahPlanEntity::class,
        KhatmahHistoryEntity::class,
        TasbeehEntity::class,
        TasbeehSessionEntity::class,
        DailyActivityEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        @Volatile
        private var INSTANCE: QuranDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `khatmah_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `totalDaysPlanned` INTEGER NOT NULL,
                        `startedAtMillis` INTEGER NOT NULL,
                        `completedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tasbeeh_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dhikrKey` TEXT NOT NULL,
                        `count` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `savedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_activity` (
                        `dateKey` TEXT NOT NULL PRIMARY KEY,
                        `pagesRead` INTEGER NOT NULL,
                        `morningAdhkarDone` INTEGER NOT NULL,
                        `eveningAdhkarDone` INTEGER NOT NULL,
                        `tasbeehTotal` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): QuranDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuranDatabase::class.java,
                    "quran_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

