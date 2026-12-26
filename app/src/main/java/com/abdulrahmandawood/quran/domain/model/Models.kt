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
    val selectedReciter: Reciter = Reciter.ALAFASY,
    val repeatCount: Int = 1,
    val offlineCompleted: Boolean = false,
    val tasbeehSoundEnabled: Boolean = true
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
