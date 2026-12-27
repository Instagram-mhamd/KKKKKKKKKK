package com.abdulrahmandawood.quran.ui.viewmodel

import android.app.Application
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abdulrahmandawood.quran.QuranApplication
import com.abdulrahmandawood.quran.core.util.AdhanAlarmReceiver
import com.abdulrahmandawood.quran.core.util.AudioCacheManager
import com.abdulrahmandawood.quran.core.util.CachedAudioProgress
import com.abdulrahmandawood.quran.core.util.IslamicCalendarHelper
import com.abdulrahmandawood.quran.core.util.AppNotificationItem
import com.abdulrahmandawood.quran.core.util.KhatmahReminderWorker
import com.abdulrahmandawood.quran.core.util.NotificationInboxStore
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.core.util.QuranFirebaseMessagingService
import com.abdulrahmandawood.quran.domain.model.AchievementBadge
import com.abdulrahmandawood.quran.domain.model.AdhanVoice
import com.abdulrahmandawood.quran.domain.model.AdhkarReciter
import com.abdulrahmandawood.quran.domain.model.AudioPlaybackState
import com.abdulrahmandawood.quran.domain.model.Ayah
import com.abdulrahmandawood.quran.domain.model.AyahNote
import com.abdulrahmandawood.quran.domain.model.Bookmark
import com.abdulrahmandawood.quran.domain.model.BookmarkCategory
import com.abdulrahmandawood.quran.domain.model.DailyActivityRecord
import com.abdulrahmandawood.quran.domain.model.DownloadProgress
import com.abdulrahmandawood.quran.domain.model.JuzInfo
import com.abdulrahmandawood.quran.domain.model.KhatmahHistoryItem
import com.abdulrahmandawood.quran.domain.model.KhatmahPlan
import com.abdulrahmandawood.quran.domain.model.PrayerCityPreset
import com.abdulrahmandawood.quran.domain.model.PrayerTimings
import com.abdulrahmandawood.quran.domain.model.QuranFontStyle
import com.abdulrahmandawood.quran.domain.model.QuranPage
import com.abdulrahmandawood.quran.domain.model.QuranTheme
import com.abdulrahmandawood.quran.domain.model.ReaderSettings
import com.abdulrahmandawood.quran.domain.model.Reciter
import com.abdulrahmandawood.quran.domain.model.Surah
import com.abdulrahmandawood.quran.domain.model.TasbeehSession
import com.abdulrahmandawood.quran.domain.model.UserProgressStats
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class PageUiState(
    val page: QuranPage? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as QuranApplication).container
    private val repository = container.repository
    private val settingsDataStore = container.settingsDataStore
    private val prayerApiService = container.prayerApiService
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

    val dailyActivities: StateFlow<List<DailyActivityRecord>> = repository.observeDailyActivities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userStats: StateFlow<UserProgressStats> = combine(
        dailyActivities,
        khatmahHistory
    ) { activities, history ->
        computeUserStats(activities, history.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProgressStats())

    val audioState: StateFlow<AudioPlaybackState> = audioPlayer.state

    private val _loadedPages = MutableStateFlow<Map<Int, PageUiState>>(emptyMap())
    val loadedPages: StateFlow<Map<Int, PageUiState>> = _loadedPages.asStateFlow()

    private val _prayerTimings = MutableStateFlow(PrayerTimings())
    val prayerTimings: StateFlow<PrayerTimings> = _prayerTimings.asStateFlow()

    private val _prayerLoading = MutableStateFlow(false)
    val prayerLoading: StateFlow<Boolean> = _prayerLoading.asStateFlow()

    private val _prayerError = MutableStateFlow<String?>(null)
    val prayerError: StateFlow<String?> = _prayerError.asStateFlow()

    private val _previewingAdhanId = MutableStateFlow<String?>(null)
    val previewingAdhanId: StateFlow<String?> = _previewingAdhanId.asStateFlow()

    private val _adhanDownloadStates = MutableStateFlow<Map<String, CachedAudioProgress>>(emptyMap())
    val adhanDownloadStates: StateFlow<Map<String, CachedAudioProgress>> = _adhanDownloadStates.asStateFlow()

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

    val notifications: StateFlow<List<AppNotificationItem>> = NotificationInboxStore.items

    private var searchJob: Job? = null
    private var adhanPreviewPlayer: MediaPlayer? = null
    private var lastAutoTrackedPage: Int = -1

        init {
        NotificationInboxStore.ensureLoaded(application)
        refreshAdhanCacheStates()
        viewModelScope.launch {
            repository.ensureIndexSeeded()
        }
        viewModelScope.launch {
            val enabled = settingsDataStore.settingsFlow.first().pushNotificationsEnabled
            QuranFirebaseMessagingService.setGeneralTopicSubscription(getApplication(), enabled)
        }
        viewModelScope.launch {
            delay(350)
            refreshPrayerTimings()
        }
    }

    private fun refreshAdhanCacheStates() {
        val ctx = getApplication<Application>()
        val map = AdhanVoice.entries.associate { voice ->
            val cached = AudioCacheManager.getCachedFile(ctx, voice.url)
            voice.id to if (cached != null) {
                CachedAudioProgress(
                    loadedBytes = cached.length(),
                    totalBytes = cached.length(),
                    isDownloading = false,
                    isCached = true
                )
            } else {
                CachedAudioProgress()
            }
        }
        _adhanDownloadStates.value = map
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
            if (lastAutoTrackedPage != -1 && lastAutoTrackedPage != pageNumber) {
                repository.incrementPagesRead(IslamicCalendarHelper.todayKey(), 1)
            }
            lastAutoTrackedPage = pageNumber
        }
        loadPage(pageNumber)
        if (pageNumber > 1) loadPage(pageNumber - 1)
        if (pageNumber < QuranConstants.TOTAL_PAGES) loadPage(pageNumber + 1)
    }

    fun saveReadingProgress(pageNumber: Int, surahName: String, ayahNumber: Int = 1) {
        viewModelScope.launch {
            settingsDataStore.setSavedReadingProgress(pageNumber, surahName, ayahNumber)
            repository.incrementPagesRead(IslamicCalendarHelper.todayKey(), 1)
            repository.saveBookmark(
                Bookmark(
                    surah = QuranConstants.SURAHS.firstOrNull { it.nameAr == surahName }?.number ?: 1,
                    surahName = surahName,
                    ayah = ayahNumber,
                    page = pageNumber,
                    category = BookmarkCategory.KHATMAH,
                    ayahPreview = "توقفت عند صفحة $pageNumber — سورة $surahName"
                )
            )
            _toastMessage.value = "تم حفظ تقدمك عند صفحة $pageNumber (سورة $surahName)"
        }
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
        viewModelScope.launch {
            repository.updateTasbeehCount(key, count)
            if (count > 0) {
                repository.addTasbeehTotal(IslamicCalendarHelper.todayKey(), 1)
            }
        }
    }

    fun markAdhkarCompleted(isMorning: Boolean) {
        viewModelScope.launch {
            repository.markAdhkarDone(IslamicCalendarHelper.todayKey(), isMorning)
            _toastMessage.value = if (isMorning) {
                "تقبّل الله! تم تسجيل إتمام أذكار الصباح اليوم"
            } else {
                "تقبّل الله! تم تسجيل إتمام أذكار المساء اليوم"
            }
        }
    }

    fun setAdhkarReciter(reciter: AdhkarReciter) {
        viewModelScope.launch { settingsDataStore.setAdhkarReciter(reciter.id) }
    }

    fun refreshPrayerTimings() {
        val current = settings.value
        _prayerLoading.value = true
        _prayerError.value = null
        viewModelScope.launch {
            val result = if (current.useGpsLocation) {
                prayerApiService.fetchByCoordinates(
                    latitude = current.latitude,
                    longitude = current.longitude,
                    method = current.calculationMethod,
                    locationLabel = current.cityName
                )
            } else {
                prayerApiService.fetchByCity(
                    cityQuery = current.cityQuery,
                    countryQuery = current.countryName,
                    method = current.calculationMethod,
                    locationLabel = current.cityName
                )
            }
            result.onSuccess { timings ->
                _prayerTimings.value = timings
                _prayerLoading.value = false
                AdhanAlarmReceiver.schedulePrayerAlerts(
                    getApplication(),
                    timings,
                    current.adhanEnabled,
                    current.preAdhanMinutes,
                    current.adhanVoiceId
                )
            }.onFailure {
                _prayerLoading.value = false
                _prayerError.value = "تعذر تحديث المواقيت حالياً — تحقق من الاتصال بالإنترنت"
            }
        }
    }

    fun selectCityPreset(preset: PrayerCityPreset) {
        viewModelScope.launch {
            settingsDataStore.setPrayerLocation(
                cityName = preset.nameAr,
                cityQuery = preset.cityQuery,
                countryName = preset.countryQuery,
                latitude = preset.latitude,
                longitude = preset.longitude,
                useGps = false,
                method = preset.method
            )
            delay(80)
            refreshPrayerTimings()
            _toastMessage.value = "تم ضبط المواقيت والقبلة لمدينة ${preset.nameAr}"
        }
    }

    fun updateGpsCoordinates(lat: Double, lon: Double) {
        viewModelScope.launch {
            settingsDataStore.setPrayerLocation(
                cityName = "موقعك الحالي",
                cityQuery = "GPS",
                countryName = "",
                latitude = lat,
                longitude = lon,
                useGps = true,
                method = settings.value.calculationMethod
            )
            delay(80)
            refreshPrayerTimings()
            _toastMessage.value = "تم تحديد موقعك الحالي وتحديث المواقيت والقبلة"
        }
    }

    fun updateAdhanPreferences(enabled: Boolean, preMinutes: Int, voiceId: String) {
        viewModelScope.launch {
            settingsDataStore.setAdhanPreferences(enabled, preMinutes, voiceId)
            AdhanAlarmReceiver.schedulePrayerAlerts(
                getApplication(),
                _prayerTimings.value,
                enabled,
                preMinutes,
                voiceId
            )
            _toastMessage.value = if (enabled) {
                if (preMinutes > 0) "تم تفعيل التنبيه قبل الأذان بـ $preMinutes دقيقة"
                else "تم تفعيل الأذان عند وقت كل صلاة"
            } else {
                "تم إيقاف تنبيهات الأذان"
            }
        }
    }

    fun downloadAdhanVoice(voice: AdhanVoice) {
        if (_adhanDownloadStates.value[voice.id]?.isDownloading == true) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val result = AudioCacheManager.downloadWithProgress(ctx, voice.url) { progress ->
                _adhanDownloadStates.update { it + (voice.id to progress) }
            }
            if (result.isSuccess) {
                _toastMessage.value = "تم حفظ أذان ${voice.titleAr} محلياً للاستماع بدون إنترنت"
            } else {
                _toastMessage.value = "تعذر تحميل صوت الأذان — تحقق من الاتصال"
            }
        }
    }

    fun deleteCachedAdhanVoice(voice: AdhanVoice) {
        if (_previewingAdhanId.value == voice.id) stopAdhanPreview()
        AudioCacheManager.deleteCached(getApplication(), voice.url)
        _adhanDownloadStates.update { it + (voice.id to CachedAudioProgress()) }
        _toastMessage.value = "تم حذف الملف المحفوظ للأذان"
    }

    fun previewAdhan(voice: AdhanVoice) {
        if (_previewingAdhanId.value == voice.id) {
            stopAdhanPreview()
            return
        }
        stopAdhanPreview()
        val ctx = getApplication<Application>()
        val existing = AudioCacheManager.getCachedFile(ctx, voice.url)
        if (existing != null) {
            playAdhanSource(voice.id, existing.absolutePath)
            return
        }

        // Download locally first with visible progress bar so subsequent plays are instant & offline
        viewModelScope.launch {
            _previewingAdhanId.value = voice.id
            val result = AudioCacheManager.downloadWithProgress(ctx, voice.url) { progress ->
                _adhanDownloadStates.update { it + (voice.id to progress) }
            }
            val source = result.getOrNull()?.absolutePath ?: voice.url
            playAdhanSource(voice.id, source)
        }
    }

    private fun playAdhanSource(voiceId: String, source: String) {
        _previewingAdhanId.value = voiceId
        runCatching {
            adhanPreviewPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(source)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { _previewingAdhanId.value = null }
                setOnErrorListener { _, _, _ ->
                    _previewingAdhanId.value = null
                    _toastMessage.value = "تعذر تشغيل صوت الأذان — تحقق من الاتصال"
                    true
                }
                prepareAsync()
            }
        }.onFailure {
            _previewingAdhanId.value = null
        }
    }

    fun stopAdhanPreview() {
        runCatching {
            adhanPreviewPlayer?.stop()
            adhanPreviewPlayer?.release()
        }
        adhanPreviewPlayer = null
        _previewingAdhanId.value = null
    }

    fun updateOccasionAlerts(
        whiteDays: Boolean,
        monThu: Boolean,
        dhulHijjah: Boolean,
        ramadan: Boolean
    ) {
        viewModelScope.launch {
            settingsDataStore.setOccasionAlerts(whiteDays, monThu, dhulHijjah, ramadan)
            _toastMessage.value = "تم حفظ إعدادات تنبيهات المناسبات الهجرية"
        }
    }

    fun setPushNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setPushNotificationsEnabled(enabled)
            QuranFirebaseMessagingService.setGeneralTopicSubscription(getApplication(), enabled)
            _toastMessage.value = if (enabled) {
                "تم تفعيل الإشعارات"
            } else {
                "تم إيقاف الإشعارات"
            }
        }
    }

    fun refreshNotifications() {
        NotificationInboxStore.refresh(getApplication())
    }

    fun markNotificationRead(id: String) {
        NotificationInboxStore.markRead(getApplication(), id)
    }

    fun markAllNotificationsRead() {
        NotificationInboxStore.markAllRead(getApplication())
    }

    fun deleteNotification(id: String) {
        NotificationInboxStore.deleteById(getApplication(), id)
    }

    fun clearAllNotifications() {
        NotificationInboxStore.clearAll(getApplication())
        _toastMessage.value = "تم مسح جميع الإشعارات"
    }

    private fun computeUserStats(
        activities: List<DailyActivityRecord>,
        completedKhatmahs: Int
    ): UserProgressStats {
        val byDate = activities.associateBy { it.dateKey }
        val today = IslamicCalendarHelper.todayKey()
        val todayRec = byDate[today]
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        fun calcStreak(predicate: (DailyActivityRecord) -> Boolean): Int {
            var streak = 0
            val cal = Calendar.getInstance()
            val todayDone = byDate[sdf.format(cal.time)]?.let(predicate) == true
            if (!todayDone) cal.add(Calendar.DAY_OF_YEAR, -1)
            for (i in 0..365) {
                val rec = byDate[sdf.format(cal.time)]
                if (rec != null && predicate(rec)) {
                    streak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else break
            }
            return streak
        }

        val readingStreak = calcStreak { it.pagesRead > 0 }
        val morningStreak = calcStreak { it.morningAdhkarDone }
        val eveningStreak = calcStreak { it.eveningAdhkarDone }
        val totalPages = activities.sumOf { it.pagesRead }
        val totalTasbeeh = activities.sumOf { it.tasbeehTotal }

        val badges = listOf(
            AchievementBadge(
                id = "first_page",
                titleAr = "بداية مباركة",
                descriptionAr = "قرأت أول صفحة وحفظت تقدمك",
                unlocked = totalPages >= 1,
                progressLabel = "${totalPages.coerceAtMost(1)}/1"
            ),
            AchievementBadge(
                id = "pages_20",
                titleAr = "قارئ مجتهد",
                descriptionAr = "قراءة ٢٠ صفحة من القرآن الكريم",
                unlocked = totalPages >= 20,
                progressLabel = "${totalPages.coerceAtMost(20)}/20"
            ),
            AchievementBadge(
                id = "streak_7",
                titleAr = "مواظب على القرآن",
                descriptionAr = "سلسلة قراءة لمدة ٧ أيام متتالية",
                unlocked = readingStreak >= 7,
                progressLabel = "${readingStreak.coerceAtMost(7)}/7"
            ),
            AchievementBadge(
                id = "adhkar_7",
                titleAr = "حافظ للأذكار",
                descriptionAr = "أذكار الصباح لمدة ٧ أيام متتالية",
                unlocked = morningStreak >= 7,
                progressLabel = "${morningStreak.coerceAtMost(7)}/7"
            ),
            AchievementBadge(
                id = "tasbeeh_1000",
                titleAr = "ذاكر الله كثيراً",
                descriptionAr = "إتمام ١٠٠٠ تسبيحة",
                unlocked = totalTasbeeh >= 1000,
                progressLabel = "${totalTasbeeh.coerceAtMost(1000)}/1000"
            ),
            AchievementBadge(
                id = "khatmah_1",
                titleAr = "ختمة كاملة",
                descriptionAr = "إتمام ختمة واحدة للقرآن الكريم",
                unlocked = completedKhatmahs >= 1,
                progressLabel = "${completedKhatmahs.coerceAtMost(1)}/1"
            )
        )

        return UserProgressStats(
            pagesReadToday = todayRec?.pagesRead ?: 0,
            totalPagesRead = totalPages,
            readingStreakDays = readingStreak,
            morningAdhkarStreak = morningStreak,
            eveningAdhkarStreak = eveningStreak,
            morningDoneToday = todayRec?.morningAdhkarDone == true,
            eveningDoneToday = todayRec?.eveningAdhkarDone == true,
            totalTasbeehAllTime = totalTasbeeh,
            completedKhatmahs = completedKhatmahs,
            badges = badges
        )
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
        stopAdhanPreview()
        audioPlayer.release()
        super.onCleared()
    }
}

