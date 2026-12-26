package com.abdulrahmandawood.quran.data.repository

import android.content.Context
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.data.local.QuranDatabase
import com.abdulrahmandawood.quran.data.local.SettingsDataStore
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
import com.abdulrahmandawood.quran.data.remote.QuranApiService
import com.abdulrahmandawood.quran.domain.model.Ayah
import com.abdulrahmandawood.quran.domain.model.AyahNote
import com.abdulrahmandawood.quran.domain.model.Bookmark
import com.abdulrahmandawood.quran.domain.model.BookmarkCategory
import com.abdulrahmandawood.quran.domain.model.DailyActivityRecord
import com.abdulrahmandawood.quran.domain.model.DownloadProgress
import com.abdulrahmandawood.quran.domain.model.JuzInfo
import com.abdulrahmandawood.quran.domain.model.KhatmahHistoryItem
import com.abdulrahmandawood.quran.domain.model.KhatmahPlan
import com.abdulrahmandawood.quran.domain.model.QuranPage
import com.abdulrahmandawood.quran.domain.model.Reciter
import com.abdulrahmandawood.quran.domain.model.Surah
import com.abdulrahmandawood.quran.domain.model.TasbeehSession
import com.abdulrahmandawood.quran.domain.repository.QuranRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class QuranRepositoryImpl(
    private val context: Context,
    private val database: QuranDatabase,
    private val apiService: QuranApiService,
    private val settingsDataStore: SettingsDataStore
) : QuranRepository {

    private val dao = database.quranDao()
    private val _downloadProgress = MutableStateFlow(DownloadProgress())
    override val downloadProgress: Flow<DownloadProgress> = _downloadProgress.asStateFlow()

    override fun observeSurahs(): Flow<List<Surah>> = dao.observeSurahs().map { list ->
        list.map { Surah(it.number, it.nameAr, it.revelationTypeAr, it.ayahCount, it.startPage) }
    }

    override fun observeJuzs(): Flow<List<JuzInfo>> = dao.observeJuzs().map { list ->
        list.map { JuzInfo(it.number, it.nameAr, it.startPage, it.startSurahName, it.startAyah, it.hizbStart) }
    }

    override fun observeCachedPageCount(): Flow<Int> = dao.observeCachedPageCount()

    override suspend fun ensureIndexSeeded() {
        withContext(Dispatchers.IO) {
            if (dao.getSurahCount() < 114) {
                dao.insertSurahs(
                    QuranConstants.SURAHS.map {
                        SurahEntity(it.number, it.nameAr, it.revelationTypeAr, it.ayahCount, it.startPage)
                    }
                )
                dao.insertJuzs(
                    QuranConstants.JUZS.map {
                        JuzEntity(it.number, it.nameAr, it.startPage, it.startSurahName, it.startAyah, it.hizbStart)
                    }
                )
            }
            // Optionally sync exact start pages from jsDelivr info.json if online
            runCatching {
                val info = apiService.fetchInfoMetadata()
                if (info != null && info.chapterStartPages.size == 114) {
                    val updated = QuranConstants.SURAHS.map { s ->
                        SurahEntity(
                            s.number,
                            s.nameAr,
                            s.revelationTypeAr,
                            s.ayahCount,
                            info.chapterStartPages[s.number] ?: s.startPage
                        )
                    }
                    dao.insertSurahs(updated)
                }
            }
        }
    }

    override suspend fun getPage(pageNumber: Int, forceRefresh: Boolean): Result<QuranPage> =
        withContext(Dispatchers.IO) {
            val safePage = pageNumber.coerceIn(1, QuranConstants.TOTAL_PAGES)
            if (!forceRefresh) {
                val cachedPage = dao.getPage(safePage)
                val cachedAyahs = dao.getAyahsForPage(safePage)
                if (cachedPage != null && cachedAyahs.isNotEmpty()) {
                    return@withContext Result.success(
                        QuranPage(
                            pageNumber = cachedPage.pageNumber,
                            juz = cachedPage.juz,
                            hizb = cachedPage.hizb,
                            primarySurahNumber = cachedPage.primarySurahNumber,
                            primarySurahName = cachedPage.primarySurahName,
                            ayahs = cachedAyahs.map { it.toDomain() },
                            isCached = true
                        )
                    )
                }
            }

            runCatching {
                val remoteVerses = apiService.fetchUthmaniPage(safePage)
                require(remoteVerses.isNotEmpty()) { "الصفحة فارغة أو تعذر تحميلها" }
                val surahsOnPage = remoteVerses.map { it.chapter }.toSet()
                val tafsirMap = apiService.fetchTafsirMuyassarPage(safePage, surahsOnPage)
                val juz = QuranConstants.juzForPage(safePage)
                val hizb = QuranConstants.hizbForPage(safePage)
                val primarySurahNum = remoteVerses.first().chapter
                val primarySurahName = QuranConstants.surahName(primarySurahNum)

                val pageEntity = QuranPageEntity(
                    pageNumber = safePage,
                    juz = juz,
                    hizb = hizb,
                    primarySurahNumber = primarySurahNum,
                    primarySurahName = primarySurahName,
                    cachedAt = System.currentTimeMillis()
                )
                val ayahEntities = remoteVerses.map { rv ->
                    val key = "${rv.chapter}:${rv.verse}"
                    AyahEntity(
                        surah = rv.chapter,
                        ayah = rv.verse,
                        page = safePage,
                        juz = juz,
                        hizb = hizb,
                        textUthmani = rv.text,
                        normalizedText = ArabicNormalizer.normalize(rv.text),
                        tafsirMuyassar = tafsirMap[key].orEmpty(),
                        isSajda = key in QuranConstants.SAJDA_KEYS,
                        isRubStart = false
                    )
                }

                // Auto-cache every opened page directly in Room
                dao.saveFullPage(pageEntity, ayahEntities)

                QuranPage(
                    pageNumber = safePage,
                    juz = juz,
                    hizb = hizb,
                    primarySurahNumber = primarySurahNum,
                    primarySurahName = primarySurahName,
                    ayahs = ayahEntities.map { it.toDomain() },
                    isCached = true
                )
            }
        }

    override suspend fun downloadEntireQuran(): Result<Unit> = withContext(Dispatchers.IO) {
        if (_downloadProgress.value.isDownloading) return@withContext Result.success(Unit)
        _downloadProgress.value = DownloadProgress(
            isDownloading = true,
            downloadedPages = 0,
            totalPages = QuranConstants.TOTAL_PAGES,
            statusText = "جاري تجهيز تحميل المصحف والتفسير الميسر..."
        )
        runCatching {
            ensureIndexSeeded()
            var completed = 0
            for (page in 1..QuranConstants.TOTAL_PAGES) {
                val existing = dao.getPage(page)
                if (existing == null || dao.getAyahsForPage(page).isEmpty()) {
                    val result = getPage(page, forceRefresh = false)
                    if (result.isFailure) {
                        throw result.exceptionOrNull()
                            ?: IllegalStateException("فشل تحميل الصفحة $page")
                    }
                }
                completed++
                _downloadProgress.value = DownloadProgress(
                    isDownloading = true,
                    downloadedPages = completed,
                    totalPages = QuranConstants.TOTAL_PAGES,
                    statusText = "تم حفظ $completed من ${QuranConstants.TOTAL_PAGES} صفحة"
                )
            }
            settingsDataStore.setOfflineCompleted(true)
            _downloadProgress.value = DownloadProgress(
                isDownloading = false,
                downloadedPages = QuranConstants.TOTAL_PAGES,
                totalPages = QuranConstants.TOTAL_PAGES,
                statusText = "اكتمل تحميل المصحف والتفسير كاملاً للعمل بدون إنترنت"
            )
        }.onFailure { err ->
            _downloadProgress.value = _downloadProgress.value.copy(
                isDownloading = false,
                errorText = "تعذر إكمال التحميل: ${err.localizedMessage ?: "تحقق من اتصال الإنترنت"}"
            )
        }
    }

    override suspend fun searchAyahs(query: String): List<Ayah> = withContext(Dispatchers.IO) {
        val normalized = ArabicNormalizer.normalize(query)
        if (normalized.length < 2) return@withContext emptyList()
        dao.searchAyahsNormalized(normalized).map { it.toDomain() }
    }

    override fun observeBookmarks(): Flow<List<Bookmark>> = dao.observeBookmarks().map { list ->
        list.map { it.toDomain() }
    }

    override fun observeKhatmahBookmark(): Flow<Bookmark?> =
        dao.observeKhatmahBookmark().map { it?.toDomain() }

    override suspend fun saveBookmark(bookmark: Bookmark) = withContext(Dispatchers.IO) {
        if (bookmark.category == BookmarkCategory.KHATMAH) {
            dao.clearKhatmahBookmark()
        }
        dao.insertBookmark(
            BookmarkEntity(
                id = bookmark.id,
                surah = bookmark.surah,
                surahName = bookmark.surahName,
                ayah = bookmark.ayah,
                page = bookmark.page,
                categoryName = bookmark.category.name,
                ayahPreview = bookmark.ayahPreview,
                createdAt = bookmark.createdAt
            )
        )
    }

    override suspend fun deleteBookmark(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteBookmarkById(id)
    }

    override suspend fun deleteBookmarkByCategoryAndAyah(
        category: BookmarkCategory,
        surah: Int,
        ayah: Int
    ) = withContext(Dispatchers.IO) {
        dao.deleteBookmarkByCategoryAndAyah(category.name, surah, ayah)
    }

    override fun observeNotes(): Flow<List<AyahNote>> = dao.observeNotes().map { list ->
        list.map {
            AyahNote(it.id, it.surah, it.surahName, it.ayah, it.page, it.noteText, it.updatedAt)
        }
    }

    override suspend fun getNoteForAyah(surah: Int, ayah: Int): AyahNote? =
        withContext(Dispatchers.IO) {
            dao.getNoteForAyah(surah, ayah)?.let {
                AyahNote(it.id, it.surah, it.surahName, it.ayah, it.page, it.noteText, it.updatedAt)
            }
        }

    override suspend fun saveNote(note: AyahNote) = withContext(Dispatchers.IO) {
        val existing = dao.getNoteForAyah(note.surah, note.ayah)
        dao.upsertNote(
            NoteEntity(
                id = existing?.id ?: note.id,
                surah = note.surah,
                surahName = note.surahName,
                ayah = note.ayah,
                page = note.page,
                noteText = note.noteText.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteNote(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteNoteById(id)
    }

    override fun observeKhatmahPlan(): Flow<KhatmahPlan> = dao.observeKhatmahPlan().map { entity ->
        if (entity == null) KhatmahPlan()
        else KhatmahPlan(
            id = entity.id,
            totalDays = entity.totalDays,
            currentPage = entity.currentPage,
            pagesPerDay = entity.pagesPerDay,
            reminderEnabled = entity.reminderEnabled,
            reminderHour = entity.reminderHour,
            reminderMinute = entity.reminderMinute,
            startDateMillis = entity.startDateMillis
        )
    }

    override suspend fun saveKhatmahPlan(plan: KhatmahPlan) = withContext(Dispatchers.IO) {
        dao.upsertKhatmahPlan(
            KhatmahPlanEntity(
                id = 1,
                totalDays = plan.totalDays,
                currentPage = plan.currentPage,
                pagesPerDay = plan.pagesPerDay,
                reminderEnabled = plan.reminderEnabled,
                reminderHour = plan.reminderHour,
                reminderMinute = plan.reminderMinute,
                startDateMillis = plan.startDateMillis
            )
        )
    }

    override fun observeKhatmahHistory(): Flow<List<KhatmahHistoryItem>> =
        dao.observeKhatmahHistory().map { list ->
            list.map {
                KhatmahHistoryItem(
                    id = it.id,
                    totalDaysPlanned = it.totalDaysPlanned,
                    completedAtMillis = it.completedAtMillis,
                    startedAtMillis = it.startedAtMillis
                )
            }
        }

    override suspend fun recordCompletedKhatmah(item: KhatmahHistoryItem) =
        withContext(Dispatchers.IO) {
            dao.insertKhatmahHistory(
                KhatmahHistoryEntity(
                    totalDaysPlanned = item.totalDaysPlanned,
                    startedAtMillis = item.startedAtMillis,
                    completedAtMillis = item.completedAtMillis
                )
            )
        }

    override suspend fun deleteKhatmahHistory(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteKhatmahHistory(id)
    }

    override fun observeTasbeehCount(dhikrKey: String): Flow<Int> =
        dao.observeTasbeehCount(dhikrKey).map { it ?: 0 }

    override suspend fun updateTasbeehCount(dhikrKey: String, count: Int) =
        withContext(Dispatchers.IO) {
            dao.upsertTasbeehCount(TasbeehEntity(dhikrKey, count.coerceAtLeast(0), System.currentTimeMillis()))
        }

    override fun observeTasbeehSessions(): Flow<List<TasbeehSession>> =
        dao.observeTasbeehSessions().map { list ->
            list.map {
                TasbeehSession(
                    id = it.id,
                    dhikrKey = it.dhikrKey,
                    count = it.count,
                    note = it.note,
                    savedAtMillis = it.savedAtMillis
                )
            }
        }

    override suspend fun saveTasbeehSession(session: TasbeehSession) =
        withContext(Dispatchers.IO) {
            dao.insertTasbeehSession(
                TasbeehSessionEntity(
                    dhikrKey = session.dhikrKey,
                    count = session.count.coerceAtLeast(0),
                    note = session.note.trim(),
                    savedAtMillis = session.savedAtMillis
                )
            )
        }

    override suspend fun deleteTasbeehSession(id: Long) =
        withContext(Dispatchers.IO) {
            dao.deleteTasbeehSession(id)
        }

    override fun observeDailyActivities(): Flow<List<DailyActivityRecord>> =
        dao.observeDailyActivities().map { list ->
            list.map {
                DailyActivityRecord(
                    dateKey = it.dateKey,
                    pagesRead = it.pagesRead,
                    morningAdhkarDone = it.morningAdhkarDone,
                    eveningAdhkarDone = it.eveningAdhkarDone,
                    tasbeehTotal = it.tasbeehTotal
                )
            }
        }

    override suspend fun incrementPagesRead(dateKey: String, pagesDelta: Int) =
        withContext(Dispatchers.IO) {
            val current = dao.getDailyActivity(dateKey) ?: DailyActivityEntity(dateKey = dateKey)
            dao.upsertDailyActivity(current.copy(pagesRead = (current.pagesRead + pagesDelta).coerceAtLeast(0)))
        }

    override suspend fun markAdhkarDone(dateKey: String, isMorning: Boolean) =
        withContext(Dispatchers.IO) {
            val current = dao.getDailyActivity(dateKey) ?: DailyActivityEntity(dateKey = dateKey)
            dao.upsertDailyActivity(
                if (isMorning) current.copy(morningAdhkarDone = true)
                else current.copy(eveningAdhkarDone = true)
            )
        }

    override suspend fun addTasbeehTotal(dateKey: String, delta: Int) =
        withContext(Dispatchers.IO) {
            if (delta <= 0) return@withContext
            val current = dao.getDailyActivity(dateKey) ?: DailyActivityEntity(dateKey = dateKey)
            dao.upsertDailyActivity(current.copy(tasbeehTotal = current.tasbeehTotal + delta))
        }

    private fun audioFile(reciter: Reciter, surahNumber: Int, ayahNumber: Int): File {
        val dir = File(context.filesDir, "audio/${reciter.id}/${surahNumber.toString().padStart(3, '0')}")
        return File(dir, "${ayahNumber.toString().padStart(3, '0')}.mp3")
    }

    override fun getLocalAudioPathIfExists(reciter: Reciter, surahNumber: Int, ayahNumber: Int): String? {
        val file = audioFile(reciter, surahNumber, ayahNumber)
        return if (file.exists() && file.length() > 1024) file.absolutePath else null
    }

    override fun isSurahAudioDownloaded(reciter: Reciter, surahNumber: Int, ayahCount: Int): Boolean {
        for (a in 1..ayahCount) {
            if (getLocalAudioPathIfExists(reciter, surahNumber, a) == null) return false
        }
        return true
    }

    override suspend fun downloadSurahAudio(
        reciter: Reciter,
        surahNumber: Int,
        ayahCount: Int,
        onProgress: (Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            var done = 0
            for (ayah in 1..ayahCount) {
                val target = audioFile(reciter, surahNumber, ayah)
                if (!target.exists() || target.length() <= 1024) {
                    val ok = apiService.downloadBinaryFile(reciter.ayahAudioUrl(surahNumber, ayah), target)
                    if (!ok) error("تعذر تحميل الآية $ayah")
                }
                done++
                onProgress(done.toFloat() / ayahCount.toFloat())
            }
        }
    }

    private fun AyahEntity.toDomain() = Ayah(
        surah = surah,
        ayah = ayah,
        page = page,
        juz = juz,
        hizb = hizb,
        textUthmani = textUthmani,
        tafsirMuyassar = tafsirMuyassar,
        isSajda = isSajda,
        isRubStart = isRubStart
    )

    private fun BookmarkEntity.toDomain() = Bookmark(
        id = id,
        surah = surah,
        surahName = surahName,
        ayah = ayah,
        page = page,
        category = runCatching { BookmarkCategory.valueOf(categoryName) }.getOrDefault(BookmarkCategory.MEMORIZATION),
        ayahPreview = ayahPreview,
        createdAt = createdAt
    )
}
