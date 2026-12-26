package com.abdulrahmandawood.quran.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
        TasbeehEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        @Volatile
        private var INSTANCE: QuranDatabase? = null

        fun getInstance(context: Context): QuranDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuranDatabase::class.java,
                    "quran_offline.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
