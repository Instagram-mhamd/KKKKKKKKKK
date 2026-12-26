package com.abdulrahmandawood.quran.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.abdulrahmandawood.quran.data.local.entity.AyahEntity
import com.abdulrahmandawood.quran.data.local.entity.BookmarkEntity
import com.abdulrahmandawood.quran.data.local.entity.JuzEntity
import com.abdulrahmandawood.quran.data.local.entity.KhatmahPlanEntity
import com.abdulrahmandawood.quran.data.local.entity.NoteEntity
import com.abdulrahmandawood.quran.data.local.entity.QuranPageEntity
import com.abdulrahmandawood.quran.data.local.entity.SurahEntity
import com.abdulrahmandawood.quran.data.local.entity.TasbeehEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {

    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun getSurahCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun observeSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surahs WHERE number = :surahNumber LIMIT 1")
    suspend fun getSurahByNumber(surahNumber: Int): SurahEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJuzs(juzs: List<JuzEntity>)

    @Query("SELECT * FROM juzs ORDER BY number ASC")
    fun observeJuzs(): Flow<List<JuzEntity>>

    @Query("SELECT COUNT(*) FROM quran_pages")
    fun observeCachedPageCount(): Flow<Int>

    @Query("SELECT * FROM quran_pages WHERE pageNumber = :pageNumber LIMIT 1")
    suspend fun getPage(pageNumber: Int): QuranPageEntity?

    @Query("SELECT * FROM ayahs WHERE page = :pageNumber ORDER BY surah ASC, ayah ASC")
    suspend fun getAyahsForPage(pageNumber: Int): List<AyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPage(page: QuranPageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Transaction
    suspend fun saveFullPage(page: QuranPageEntity, ayahs: List<AyahEntity>) {
        insertPage(page)
        insertAyahs(ayahs)
    }

    @Query("SELECT * FROM ayahs WHERE normalizedText LIKE '%' || :normalizedQuery || '%' ORDER BY surah ASC, ayah ASC LIMIT 200")
    suspend fun searchAyahsNormalized(normalizedQuery: String): List<AyahEntity>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE categoryName = 'KHATMAH' ORDER BY createdAt DESC LIMIT 1")
    fun observeKhatmahBookmark(): Flow<BookmarkEntity?>

    @Query("DELETE FROM bookmarks WHERE categoryName = 'KHATMAH'")
    suspend fun clearKhatmahBookmark()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Long)

    @Query("DELETE FROM bookmarks WHERE categoryName = :categoryName AND surah = :surah AND ayah = :ayah")
    suspend fun deleteBookmarkByCategoryAndAyah(categoryName: String, surah: Int, ayah: Int)

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE surah = :surah AND ayah = :ayah LIMIT 1")
    suspend fun getNoteForAyah(surah: Int, ayah: Int): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    @Query("SELECT * FROM khatmah_plan WHERE id = 1 LIMIT 1")
    fun observeKhatmahPlan(): Flow<KhatmahPlanEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKhatmahPlan(plan: KhatmahPlanEntity)

    @Query("SELECT count FROM tasbeeh_counters WHERE dhikrKey = :dhikrKey LIMIT 1")
    fun observeTasbeehCount(dhikrKey: String): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasbeehCount(entity: TasbeehEntity)

    @Query("SELECT * FROM khatmah_history ORDER BY completedAtMillis DESC")
    fun observeKhatmahHistory(): Flow<List<com.abdulrahmandawood.quran.data.local.entity.KhatmahHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKhatmahHistory(entity: com.abdulrahmandawood.quran.data.local.entity.KhatmahHistoryEntity)

    @Query("DELETE FROM khatmah_history WHERE id = :id")
    suspend fun deleteKhatmahHistory(id: Long)

    @Query("SELECT * FROM tasbeeh_sessions ORDER BY savedAtMillis DESC")
    fun observeTasbeehSessions(): Flow<List<com.abdulrahmandawood.quran.data.local.entity.TasbeehSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasbeehSession(entity: com.abdulrahmandawood.quran.data.local.entity.TasbeehSessionEntity)

    @Query("DELETE FROM tasbeeh_sessions WHERE id = :id")
    suspend fun deleteTasbeehSession(id: Long)

    @Query("SELECT * FROM daily_activity ORDER BY dateKey DESC")
    fun observeDailyActivities(): Flow<List<com.abdulrahmandawood.quran.data.local.entity.DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyActivity(dateKey: String): com.abdulrahmandawood.quran.data.local.entity.DailyActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyActivity(entity: com.abdulrahmandawood.quran.data.local.entity.DailyActivityEntity)
}

