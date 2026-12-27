package com.abdulrahmandawood.quran.domain.model

enum class QuranTheme(val labelAr: String) {
    LIGHT("نهاري أبيض"),
    SEPIA("ورقي كريمي"),
    AMOLED("ليلي داكن")
}

enum class QuranFontStyle(val labelAr: String) {
    UTHMANI("الرسم العثماني"),
    NASKH("النسخ الواضح"),
    BOLD("خط عريض واضح")
}

enum class BookmarkCategory(val labelAr: String, val colorHex: Long) {
    KHATMAH("فاصل الختمة", 0xFF0F5132),
    MEMORIZATION("حفظ", 0xFF1D4ED8),
    REVIEW("مراجعة", 0xFFB8860B),
    REFLECTION("تدبر", 0xFF7C3AED)
}

enum class Reciter(
    val id: String,
    val nameAr: String,
    val folderName: String,
    val styleAr: String
) {
    ALAFASY("alafasy", "مشاري راشد العفاسي", "Alafasy_128kbps", "مرتل"),
    HUSARY("husary", "محمود خليل الحصري", "Husary_128kbps", "مرتل"),
    MINSHAWY("minshawy", "محمد صديق المنشاوي", "Minshawy_Murattal_128kbps", "مرتل"),
    SUDAIS("sudais", "عبد الرحمن السديس", "Abdurrahmaan_As-Sudais_192kbps", "مرتل");

    fun ayahAudioUrl(surah: Int, ayah: Int): String {
        val s = surah.toString().padStart(3, '0')
        val a = ayah.toString().padStart(3, '0')
        return "https://everyayah.com/data/$folderName/${s}${a}.mp3"
    }

    companion object {
        fun fromId(id: String): Reciter = entries.firstOrNull { it.id == id } ?: ALAFASY
    }
}

data class Surah(
    val number: Int,
    val nameAr: String,
    val revelationTypeAr: String,
    val ayahCount: Int,
    val startPage: Int
)

data class JuzInfo(
    val number: Int,
    val nameAr: String,
    val startPage: Int,
    val startSurahName: String,
    val startAyah: Int,
    val hizbStart: Int
)

data class Ayah(
    val surah: Int,
    val ayah: Int,
    val page: Int,
    val juz: Int,
    val hizb: Int,
    val textUthmani: String,
    val tafsirMuyassar: String = "",
    val isSajda: Boolean = false,
    val isRubStart: Boolean = false
) {
    val key: String get() = "$surah:$ayah"
}

data class QuranPage(
    val pageNumber: Int,
    val juz: Int,
    val hizb: Int,
    val primarySurahNumber: Int,
    val primarySurahName: String,
    val ayahs: List<Ayah>,
    val isCached: Boolean
)

data class Bookmark(
    val id: Long = 0,
    val surah: Int,
    val surahName: String,
    val ayah: Int,
    val page: Int,
    val category: BookmarkCategory,
    val ayahPreview: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class AyahNote(
    val id: Long = 0,
    val surah: Int,
    val surahName: String,
    val ayah: Int,
    val page: Int,
    val noteText: String,
    val updatedAt: Long = System.currentTimeMillis()
)

data class KhatmahPlan(
    val id: Int = 1,
    val totalDays: Int = 30,
    val currentPage: Int = 1,
    val pagesPerDay: Int = 21,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val startDateMillis: Long = System.currentTimeMillis()
) {
    val progressFraction: Float get() = ((currentPage - 1).coerceIn(0, 604)) / 604f
    val remainingPages: Int get() = (605 - currentPage).coerceAtLeast(0)
    val todayStartPage: Int get() = currentPage.coerceIn(1, 604)
    val todayEndPage: Int get() = (currentPage + pagesPerDay - 1).coerceIn(todayStartPage, 604)
    val isFinished: Boolean get() = currentPage > 604
}

data class KhatmahHistoryItem(
    val id: Long = 0,
    val totalDaysPlanned: Int,
    val completedAtMillis: Long,
    val startedAtMillis: Long
)

data class TasbeehSession(
    val id: Long = 0,
    val dhikrKey: String,
    val count: Int,
    val note: String = "",
    val savedAtMillis: Long = System.currentTimeMillis()
)

data class DhikrItem(
    val id: String,
    val category: DhikrCategory,
    val text: String,
    val targetCount: Int,
    val currentCount: Int = 0,
    val reference: String = ""
)

enum class DhikrCategory(val labelAr: String) {
    MORNING("أذكار الصباح"),
    EVENING("أذكار المساء"),
    AFTER_PRAYER("أذكار بعد الصلاة")
}

data class DownloadProgress(
    val isDownloading: Boolean = false,
    val downloadedPages: Int = 0,
    val totalPages: Int = 604,
    val statusText: String = "",
    val errorText: String? = null
) {
    val percent: Int get() = if (totalPages == 0) 0 else ((downloadedPages * 100f) / totalPages).toInt()
}

data class ReaderSettings(
    val theme: QuranTheme = QuranTheme.SEPIA,
    val fontSizeSp: Float = 24f,
    val lineSpacingMultiplier: Float = 1.9f,
    val fontStyle: QuranFontStyle = QuranFontStyle.UTHMANI,
    val keepScreenOn: Boolean = true,
    val lastReadPage: Int = 1,
    val lastSavedPage: Int = 1,
    val lastSavedSurahName: String = "الفاتحة",
    val lastSavedAyah: Int = 1,
    val lastSavedAtMillis: Long = 0L,
    val selectedReciter: Reciter = Reciter.ALAFASY,
    val repeatCount: Int = 1,
    val offlineCompleted: Boolean = false,
    val tasbeehSoundEnabled: Boolean = true,
    val adhkarReciterId: String = "alafasy",
    val cityName: String = "مكة المكرمة",
    val countryName: String = "Saudi Arabia",
    val cityQuery: String = "Makkah",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val useGpsLocation: Boolean = false,
    val calculationMethod: Int = 4,
    val adhanEnabled: Boolean = false,
    val preAdhanMinutes: Int = 0,
    val adhanVoiceId: String = "makkah",
    val occasionWhiteDays: Boolean = true,
    val occasionMonThu: Boolean = true,
    val occasionDhulHijjah: Boolean = true,
    val occasionRamadan: Boolean = true,
    val pushNotificationsEnabled: Boolean = true
)

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentSurah: Int = 1,
    val currentAyah: Int = 1,
    val rangeStartAyah: Int = 1,
    val rangeEndAyah: Int = 1,
    val repeatTotal: Int = 1,
    val repeatCompleted: Int = 0,
    val reciter: Reciter = Reciter.ALAFASY,
    val isCurrentSurahOffline: Boolean = false,
    val downloadProgress: Float? = null,
    val errorMessage: String? = null
)

enum class AdhanVoice(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val url: String
) {
    MAKKAH(
        id = "makkah",
        titleAr = "المسجد الحرام",
        subtitleAr = "أذان مكة المكرمة",
        url = "https://archive.org/download/lawaih-alameen-azan/makkah-adhan-709b74ec.mp3"
    ),
    MADINAH(
        id = "madinah",
        titleAr = "المسجد النبوي",
        subtitleAr = "أذان المدينة المنورة",
        url = "https://archive.org/download/lawaih-alameen-azan/madinah-adhan-41c2d44d.mp3"
    ),
    AQSA(
        id = "aqsa",
        titleAr = "المسجد الأقصى",
        subtitleAr = "أذان القدس الشريف",
        url = "https://archive.org/download/lawaih-alameen-azan/aqsa-adhan-faaa450f.mp3"
    ),
    ALAFASY(
        id = "alafasy",
        titleAr = "مشاري العفاسي",
        subtitleAr = "أذان عذب مشهور",
        url = "https://cdn.aladhan.com/audio/adhans/a4.mp3"
    ),
    NAFEES(
        id = "nafees",
        titleAr = "أحمد النفيس",
        subtitleAr = "أداء هادئ خاشع",
        url = "https://cdn.aladhan.com/audio/adhans/a1.mp3"
    ),
    ZAHRANI(
        id = "zahrani",
        titleAr = "منصور الزهراني",
        subtitleAr = "مقام حجازي جميل",
        url = "https://cdn.aladhan.com/audio/adhans/a11-mansour-al-zahrani.mp3"
    ),
    OZCAN(
        id = "ozcan",
        titleAr = "حافظ مصطفى أوزجان",
        subtitleAr = "الطراز العثماني",
        url = "https://cdn.aladhan.com/audio/adhans/a2.mp3"
    );

    companion object {
        fun fromId(id: String): AdhanVoice = entries.firstOrNull { it.id == id } ?: MAKKAH
    }
}

enum class AdhkarReciter(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val morningUrl: String,
    val eveningUrl: String
) {
    ALAFASY(
        id = "alafasy",
        nameAr = "مشاري راشد العفاسي",
        styleAr = "أذكار الصباح والمساء",
        morningUrl = "https://archive.org/download/adkar_sabah_masae_safar/adkar_affassi_assaba7.mp3",
        eveningUrl = "https://archive.org/download/adkar_sabah_masae_safar/adkar_affassi_lmasae.mp3"
    ),
    FARES_ABBAD(
        id = "fares_abbad",
        nameAr = "فارس عباد",
        styleAr = "صوت خاشع ومؤثر",
        morningUrl = "https://archive.org/download/adhkar-alsabah-walmasa-faris-abaad/%D8%A3%D8%B0%D9%83%D8%A7%D8%B1%20%D8%A7%D9%84%D8%B5%D8%A8%D8%A7%D8%AD.mp3",
        eveningUrl = "https://archive.org/download/adhkar-alsabah-walmasa-faris-abaad/%D8%A3%D8%B0%D9%83%D8%A7%D8%B1%20%D8%A7%D9%84%D9%85%D8%B3%D8%A7%D8%A1.mp3"
    ),
    MUHAMMAD_JIBRIL(
        id = "jibril",
        nameAr = "محمد جبريل",
        styleAr = "تلاوة متأنية مباركة",
        morningUrl = "https://archive.org/download/adhkar-alsabah-walmasa-muhamad-jibril/%D8%A3%D8%B0%D9%83%D8%A7%D8%B1%20%D8%A7%D9%84%D8%B5%D8%A8%D8%A7%D8%AD.mp3",
        eveningUrl = "https://archive.org/download/adhkar-alsabah-walmasa-muhamad-jibril/%D8%A3%D8%B0%D9%83%D8%A7%D8%B1%20%D8%A7%D9%84%D9%85%D8%B3%D8%A7%D8%A1.mp3"
    ),
    HANI_ALREFAEI(
        id = "hani",
        nameAr = "هاني الرفاعي",
        styleAr = "أذكار الصباح والمساء كاملة",
        morningUrl = "https://archive.org/download/AthkarHaniAlrefaei2472474272422/Athkar%20Hani%20Alrefaei.mp3",
        eveningUrl = "https://archive.org/download/AthkarHaniAlrefaei2472474272422/Athkar%20Hani%20Alrefaei.mp3"
    );

    companion object {
        fun fromId(id: String): AdhkarReciter = entries.firstOrNull { it.id == id } ?: ALAFASY
    }
}

data class PrayerCityPreset(
    val nameAr: String,
    val cityQuery: String,
    val countryQuery: String,
    val latitude: Double,
    val longitude: Double,
    val method: Int = 4
)

data class PrayerTimings(
    val fajr: String = "05:15",
    val sunrise: String = "06:35",
    val dhuhr: String = "12:15",
    val asr: String = "15:30",
    val maghrib: String = "18:00",
    val isha: String = "19:30",
    val hijriDay: Int = 1,
    val hijriMonth: Int = 1,
    val hijriMonthAr: String = "محرم",
    val hijriYear: Int = 1448,
    val hijriWeekdayAr: String = "",
    val gregorianDate: String = "",
    val locationLabel: String = "مكة المكرمة",
    val fetchedAtMillis: Long = 0L
) {
    val orderedPrayers: List<Pair<String, String>>
        get() = listOf(
            "الفجر" to fajr,
            "الشروق" to sunrise,
            "الظهر" to dhuhr,
            "العصر" to asr,
            "المغرب" to maghrib,
            "العشاء" to isha
        )
}

data class HijriOccasion(
    val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val dateLabelAr: String,
    val daysAway: Int,
    val category: String
)

data class DailyActivityRecord(
    val dateKey: String,
    val pagesRead: Int = 0,
    val morningAdhkarDone: Boolean = false,
    val eveningAdhkarDone: Boolean = false,
    val tasbeehTotal: Int = 0
)

data class AchievementBadge(
    val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val unlocked: Boolean,
    val progressLabel: String
)

data class UserProgressStats(
    val pagesReadToday: Int = 0,
    val totalPagesRead: Int = 0,
    val readingStreakDays: Int = 0,
    val morningAdhkarStreak: Int = 0,
    val eveningAdhkarStreak: Int = 0,
    val morningDoneToday: Boolean = false,
    val eveningDoneToday: Boolean = false,
    val totalTasbeehAllTime: Int = 0,
    val completedKhatmahs: Int = 0,
    val badges: List<AchievementBadge> = emptyList()
)

