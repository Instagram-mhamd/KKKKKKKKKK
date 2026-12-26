package com.abdulrahmandawood.quran.domain.repository

import com.abdulrahmandawood.quran.domain.model.Ayah
import com.abdulrahmandawood.quran.domain.model.AyahNote
import com.abdulrahmandawood.quran.domain.model.Bookmark
import com.abdulrahmandawood.quran.domain.model.BookmarkCategory
import com.abdulrahmandawood.quran.domain.model.DownloadProgress
import com.abdulrahmandawood.quran.domain.model.JuzInfo
import com.abdulrahmandawood.quran.domain.model.KhatmahHistoryItem
import com.abdulrahmandawood.quran.domain.model.KhatmahPlan
import com.abdulrahmandawood.quran.domain.model.QuranPage
import com.abdulrahmandawood.quran.domain.model.Reciter
import com.abdulrahmandawood.quran.domain.model.Surah
import com.abdulrahmandawood.quran.domain.model.DailyActivityRecord
import com.abdulrahmandawood.quran.domain.model.TasbeehSession
import kotlinx.coroutines.flow.Flow

interface QuranRepository {
    val downloadProgress: Flow<DownloadProgress>
    fun observeSurahs(): Flow<List<Surah>>
    fun observeJuzs(): Flow<List<JuzInfo>>
    fun observeCachedPageCount(): Flow<Int>
    suspend fun ensureIndexSeeded()
    suspend fun getPage(pageNumber: Int, forceRefresh: Boolean = false): Result<QuranPage>
    suspend fun downloadEntireQuran(): Result<Unit>
    suspend fun searchAyahs(query: String): List<Ayah>
    fun observeBookmarks(): Flow<List<Bookmark>>
    fun observeKhatmahBookmark(): Flow<Bookmark?>
    suspend fun saveBookmark(bookmark: Bookmark)
    suspend fun deleteBookmark(id: Long)
    suspend fun deleteBookmarkByCategoryAndAyah(category: BookmarkCategory, surah: Int, ayah: Int)
    fun observeNotes(): Flow<List<AyahNote>>
    suspend fun getNoteForAyah(surah: Int, ayah: Int): AyahNote?
    suspend fun saveNote(note: AyahNote)
    suspend fun deleteNote(id: Long)
    fun observeKhatmahPlan(): Flow<KhatmahPlan>
    suspend fun saveKhatmahPlan(plan: KhatmahPlan)
    fun observeKhatmahHistory(): Flow<List<KhatmahHistoryItem>>
    suspend fun recordCompletedKhatmah(item: KhatmahHistoryItem)
    suspend fun deleteKhatmahHistory(id: Long)
    fun observeTasbeehCount(dhikrKey: String): Flow<Int>
    suspend fun updateTasbeehCount(dhikrKey: String, count: Int)
    fun observeTasbeehSessions(): Flow<List<TasbeehSession>>
    suspend fun saveTasbeehSession(session: TasbeehSession)
    suspend fun deleteTasbeehSession(id: Long)
    fun observeDailyActivities(): Flow<List<DailyActivityRecord>>
    suspend fun incrementPagesRead(dateKey: String, pagesDelta: Int = 1)
    suspend fun markAdhkarDone(dateKey: String, isMorning: Boolean)
    suspend fun addTasbeehTotal(dateKey: String, delta: Int)
    suspend fun downloadSurahAudio(reciter: Reciter, surahNumber: Int, ayahCount: Int, onProgress: (Float) -> Unit): Result<Unit>
    fun isSurahAudioDownloaded(reciter: Reciter, surahNumber: Int, ayahCount: Int): Boolean
    fun getLocalAudioPathIfExists(reciter: Reciter, surahNumber: Int, ayahNumber: Int): String?
}

