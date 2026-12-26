package com.abdulrahmandawood.quran.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abdulrahmandawood.quran.QuranApplication
import com.abdulrahmandawood.quran.core.util.KhatmahReminderWorker
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.domain.model.AudioPlaybackState
import com.abdulrahmandawood.quran.domain.model.Ayah
import com.abdulrahmandawood.quran.domain.model.AyahNote
import com.abdulrahmandawood.quran.domain.model.Bookmark
import com.abdulrahmandawood.quran.domain.model.BookmarkCategory
import com.abdulrahmandawood.quran.domain.model.DownloadProgress
import com.abdulrahmandawood.quran.domain.model.JuzInfo
import com.abdulrahmandawood.quran.domain.model.KhatmahHistoryItem
import com.abdulrahmandawood.quran.domain.model.KhatmahPlan
import com.abdulrahmandawood.quran.domain.model.QuranFontStyle
import com.abdulrahmandawood.quran.domain.model.QuranPage
import com.abdulrahmandawood.quran.domain.model.QuranTheme
import com.abdulrahmandawood.quran.domain.model.ReaderSettings
import com.abdulrahmandawood.quran.domain.model.Reciter
import com.abdulrahmandawood.quran.domain.model.Surah
import com.abdulrahmandawood.quran.domain.model.TasbeehSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PageUiState(
    val page: QuranPage? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as QuranApplication).container
    private val repository = container.repository
    private val settingsDataStore = container.settingsDataStore
    val audioPlayer = container.audioPlayer

    val settings: StateFlow<ReaderSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReaderSettings())

    val surahs: StateFlow<List<Surah>> = repository.observeSurahs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuranConstants.SURAHS)

    val juzs: StateFlow<List<JuzInfo>> = repository.observeJuzs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuranConstants.JUZS)

    val cachedPageCount: StateFlow<Int> = repository.observeCachedPageCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val downloadProgress: StateFlow<DownloadProgress> = repository.downloadProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DownloadProgress())

    val bookmarks: StateFlow<List<Bookmark>> = repository.observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val khatmahBookmark: StateFlow<Bookmark?> = repository.observeKhatmahBookmark()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val notes: StateFlow<List<AyahNote>> = repository.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val khatmahPlan: StateFlow<KhatmahPlan> = repository.observeKhatmahPlan()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KhatmahPlan())

    val khatmahHistory: StateFlow<List<KhatmahHistoryItem>> = repository.observeKhatmahHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasbeehSessions: StateFlow<List<TasbeehSession>> = repository.observeTasbeehSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioState: StateFlow<AudioPlaybackState> = audioPlayer.state

    private val _loadedPages = MutableStateFlow<Map<Int, PageUiState>>(emptyMap())
    val loadedPages: StateFlow<Map<Int, PageUiState>> = _loadedPages.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Ayah>>(emptyList())
    val searchResults: StateFlow<List<Ayah>> = _searchResults.asStateFlow()

    private val _highlightedAyahKey = MutableStateFlow<String?>(null)
    val highlightedAyahKey: StateFlow<String?> = _highlightedAyahKey.asStateFlow()

    private val _showAudioBar = MutableStateFlow(false)
    val showAudioBar: StateFlow<Boolean> = _showAudioBar.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureIndexSeeded()
        }
    }

    fun loadPage(pageNumber: Int, forceRefresh: Boolean = false) {
        val current = _loadedPages.value[pageNumber]
        if (!forceRefresh && (current?.page != null || current?.isLoading == true)) return

        _loadedPages.update { it + (pageNumber to PageUiState(isLoading = true)) }
        viewModelScope.launch {
            val result = repository.getPage(pageNumber, forceRefresh)
            result.onSuccess { page ->
                _loadedPages.update { it + (pageNumber to PageUiState(page = page, isLoading = false)) }
            }.onFailure { err ->
                _loadedPages.update {
                    it + (pageNumber to PageUiState(
                        isLoading = false,
                        error = err.localizedMessage ?: "تعذر تحميل الصفحة — تحقق من الاتصال بالإنترنت"
                    ))
                }
            }
        }
    }

    fun onPageVisible(pageNumber: Int) {
        viewModelScope.launch {
            settingsDataStore.setLastReadPage(pageNumber)
        }
        loadPage(pageNumber)
        if (pageNumber > 1) loadPage(pageNumber - 1)
        if (pageNumber < QuranConstants.TOTAL_PAGES) loadPage(pageNumber + 1)
    }

    fun setHighlightedAyah(key: String?) {
        _highlightedAyahKey.value = key
    }

    fun startFullOfflineDownload() {
        viewModelScope.launch {
            repository.downloadEntireQuran()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(200)
            _searchResults.value = repository.searchAyahs(query)
        }
    }

    fun saveBookmark(ayah: Ayah, category: BookmarkCategory) {
        val surahName = QuranConstants.surahName(ayah.surah)
        viewModelScope.launch {
            repository.saveBookmark(
                Bookmark(
                    surah = ayah.surah,
                    surahName = surahName,
                    ayah = ayah.ayah,
                    page = ayah.page,
                    category = category,
                    ayahPreview = ayah.textUthmani.take(90)
                )
            )
            _toastMessage.value = "تم حفظ ${category.labelAr} عند سورة $surahName آية ${ayah.ayah}"
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    suspend fun getNoteForAyah(surah: Int, ayah: Int): AyahNote? =
        repository.getNoteForAyah(surah, ayah)

    fun saveNote(ayah: Ayah, noteText: String) {
        val surahName = QuranConstants.surahName(ayah.surah)
        viewModelScope.launch {
            repository.saveNote(
                AyahNote(
                    surah = ayah.surah,
                    surahName = surahName,
                    ayah = ayah.ayah,
                    page = ayah.page,
                    noteText = noteText
                )
            )
            _toastMessage.value = "تم حفظ الملاحظة محلياً"
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun updateKhatmahPlan(
        totalDays: Int,
        currentPage: Int,
        reminderEnabled: Boolean,
        reminderHour: Int = khatmahPlan.value.reminderHour,
        reminderMinute: Int = khatmahPlan.value.reminderMinute
    ) {
        val safeDays = totalDays.coerceIn(7, 365)
        val pagesPerDay = kotlin.math.ceil(604.0 / safeDays).toInt().coerceAtLeast(1)
        val existingStart = khatmahPlan.value.startDateMillis
        val plan = KhatmahPlan(
            totalDays = safeDays,
            currentPage = currentPage.coerceIn(1, 605),
            pagesPerDay = pagesPerDay,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            startDateMillis = existingStart
        )
        viewModelScope.launch {
            repository.saveKhatmahPlan(plan)
            if (reminderEnabled) {
                KhatmahReminderWorker.scheduleDaily(getApplication(), plan.reminderHour, plan.reminderMinute)
            } else {
                KhatmahReminderWorker.cancel(getApplication())
            }
        }
    }

    fun completeTodayWird() {
        val current = khatmahPlan.value
        val nextPage = current.todayEndPage + 1
        viewModelScope.launch {
            if (nextPage > 604) {
                repository.recordCompletedKhatmah(
                    KhatmahHistoryItem(
                        totalDaysPlanned = current.totalDays,
                        startedAtMillis = current.startDateMillis,
                        completedAtMillis = System.currentTimeMillis()
                    )
                )
                repository.saveKhatmahPlan(
                    current.copy(
                        currentPage = 1,
                        startDateMillis = System.currentTimeMillis()
                    )
                )
                _toastMessage.value = "تقبّل الله طاعتك! تم إتمام الختمة وحفظها في سجلك، وبدأت ختمة جديدة"
            } else {
                repository.saveKhatmahPlan(current.copy(currentPage = nextPage))
                _toastMessage.value = "تم تسجيل ورد اليوم! وردك القادم يبدأ من صفحة $nextPage"
            }
        }
    }

    fun deleteKhatmahHistory(id: Long) {
        viewModelScope.launch { repository.deleteKhatmahHistory(id) }
    }

    fun observeTasbeeh(key: String) = repository.observeTasbeehCount(key)

    fun saveTasbeeh(key: String, count: Int) {
        viewModelScope.launch { repository.updateTasbeehCount(key, count) }
    }

    fun saveTasbeehSession(dhikrKey: String, count: Int, note: String = "") {
        if (count <= 0) {
            _toastMessage.value = "ابدأ التسبيح أولاً قبل حفظ الجلسة"
            return
        }
        viewModelScope.launch {
            repository.saveTasbeehSession(
                TasbeehSession(
                    dhikrKey = dhikrKey,
                    count = count,
                    note = note.trim(),
                    savedAtMillis = System.currentTimeMillis()
                )
            )
            _toastMessage.value = "تم حفظ جلسة التسبيح ($count)"
        }
    }

    fun deleteTasbeehSession(id: Long) {
        viewModelScope.launch { repository.deleteTasbeehSession(id) }
    }

    fun setTasbeehSound(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setTasbeehSound(enabled) }
    }

    fun playAyah(ayah: Ayah, rangeEnd: Int = ayah.ayah, repeatOverride: Int? = null) {
        _showAudioBar.value = true
        val currentSettings = settings.value
        audioPlayer.playAyah(
            surah = ayah.surah,
            ayah = ayah.ayah,
            reciter = currentSettings.selectedReciter,
            rangeStart = ayah.ayah,
            rangeEnd = rangeEnd,
            repeatTotal = repeatOverride ?: currentSettings.repeatCount
        )
    }

    fun playAyahRange(surah: Int, startAyah: Int, endAyah: Int, repeatCount: Int) {
        _showAudioBar.value = true
        val currentSettings = settings.value
        audioPlayer.playAyah(
            surah = surah,
            ayah = startAyah,
            reciter = currentSettings.selectedReciter,
            rangeStart = startAyah,
            rangeEnd = endAyah,
            repeatTotal = repeatCount
        )
    }

    fun playPage(ayahs: List<Ayah>, repeatCount: Int = 1) {
        if (ayahs.isEmpty()) return
        _showAudioBar.value = true
        audioPlayer.playPageQueue(ayahs, settings.value.selectedReciter, repeatCount)
    }

    fun selectReciter(reciter: Reciter) {
        audioPlayer.setReciter(reciter)
        viewModelScope.launch { settingsDataStore.setReciter(reciter) }
    }

    fun cycleRepeatCount() {
        val next = when (audioState.value.repeatTotal) {
            1 -> 3
            3 -> 5
            5 -> 10
            else -> 1
        }
        audioPlayer.setRepeatTotal(next)
        viewModelScope.launch { settingsDataStore.setRepeatCount(next) }
    }

    fun downloadSurahAudio(surahNumber: Int) {
        val surah = QuranConstants.SURAHS.firstOrNull { it.number == surahNumber } ?: return
        val reciter = settings.value.selectedReciter
        _toastMessage.value = "بدأ تحميل تلاوة سورة ${surah.nameAr}..."
        viewModelScope.launch {
            val result = repository.downloadSurahAudio(reciter, surah.number, surah.ayahCount) { }
            _toastMessage.value = if (result.isSuccess) {
                "تم تحميل سورة ${surah.nameAr} للاستماع بدون إنترنت"
            } else {
                "تعذر تحميل التلاوة — تحقق من الاتصال"
            }
        }
    }

    fun hideAudioBar() {
        audioPlayer.stop()
        _showAudioBar.value = false
    }

    fun setTheme(theme: QuranTheme) {
        viewModelScope.launch { settingsDataStore.setTheme(theme) }
    }

    fun setFontSize(sizeSp: Float) {
        viewModelScope.launch { settingsDataStore.setFontSize(sizeSp) }
    }

    fun setLineSpacing(multiplier: Float) {
        viewModelScope.launch { settingsDataStore.setLineSpacing(multiplier) }
    }

    fun setFontStyle(style: QuranFontStyle) {
        viewModelScope.launch { settingsDataStore.setFontStyle(style) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setKeepScreenOn(enabled) }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        audioPlayer.release()
        super.onCleared()
    }
}
