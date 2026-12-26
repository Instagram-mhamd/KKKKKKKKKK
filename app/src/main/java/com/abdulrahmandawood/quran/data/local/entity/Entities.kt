package com.abdulrahmandawood.quran.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameAr: String,
    val revelationTypeAr: String,
    val ayahCount: Int,
    val startPage: Int
)

@Entity(tableName = "juzs")
data class JuzEntity(
    @PrimaryKey val number: Int,
    val nameAr: String,
    val startPage: Int,
    val startSurahName: String,
    val startAyah: Int,
    val hizbStart: Int
)

@Entity(tableName = "quran_pages")
data class QuranPageEntity(
    @PrimaryKey val pageNumber: Int,
    val juz: Int,
    val hizb: Int,
    val primarySurahNumber: Int,
    val primarySurahName: String,
    val cachedAt: Long
)

@Entity(
    tableName = "ayahs",
    primaryKeys = ["surah", "ayah"],
    indices = [
        Index(value = ["page"]),
        Index(value = ["normalizedText"])
    ]
)
data class AyahEntity(
    val surah: Int,
    val ayah: Int,
    val page: Int,
    val juz: Int,
    val hizb: Int,
    val textUthmani: String,
    val normalizedText: String,
    val tafsirMuyassar: String,
    val isSajda: Boolean,
    val isRubStart: Boolean
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surah: Int,
    val surahName: String,
    val ayah: Int,
    val page: Int,
    val categoryName: String,
    val ayahPreview: String,
    val createdAt: Long
)

@Entity(
    tableName = "notes",
    indices = [Index(value = ["surah", "ayah"], unique = true)]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surah: Int,
    val surahName: String,
    val ayah: Int,
    val page: Int,
    val noteText: String,
    val updatedAt: Long
)

@Entity(tableName = "khatmah_plan")
data class KhatmahPlanEntity(
    @PrimaryKey val id: Int = 1,
    val totalDays: Int,
    val currentPage: Int,
    val pagesPerDay: Int,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val startDateMillis: Long
)

@Entity(tableName = "tasbeeh_counters")
data class TasbeehEntity(
    @PrimaryKey val dhikrKey: String,
    val count: Int,
    val updatedAt: Long
)

@Entity(tableName = "khatmah_history")
data class KhatmahHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val totalDaysPlanned: Int,
    val startedAtMillis: Long,
    val completedAtMillis: Long
)

@Entity(tableName = "tasbeeh_sessions")
data class TasbeehSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dhikrKey: String,
    val count: Int,
    val note: String,
    val savedAtMillis: Long
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val dateKey: String,
    val pagesRead: Int = 0,
    val morningAdhkarDone: Boolean = false,
    val eveningAdhkarDone: Boolean = false,
    val tasbeehTotal: Int = 0
)

