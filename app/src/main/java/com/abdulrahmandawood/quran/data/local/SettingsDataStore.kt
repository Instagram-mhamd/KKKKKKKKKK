package com.abdulrahmandawood.quran.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.abdulrahmandawood.quran.domain.model.QuranFontStyle
import com.abdulrahmandawood.quran.domain.model.QuranTheme
import com.abdulrahmandawood.quran.domain.model.ReaderSettings
import com.abdulrahmandawood.quran.domain.model.Reciter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "quran_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val FONT_SIZE = floatPreferencesKey("font_size")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val LAST_READ_PAGE = intPreferencesKey("last_read_page")
        val LAST_SAVED_PAGE = intPreferencesKey("last_saved_page")
        val LAST_SAVED_SURAH = stringPreferencesKey("last_saved_surah")
        val LAST_SAVED_AYAH = intPreferencesKey("last_saved_ayah")
        val LAST_SAVED_AT = longPreferencesKey("last_saved_at")
        val RECITER = stringPreferencesKey("reciter")
        val REPEAT_COUNT = intPreferencesKey("repeat_count")
        val OFFLINE_COMPLETED = booleanPreferencesKey("offline_completed")
        val TASBEEH_SOUND = booleanPreferencesKey("tasbeeh_sound")
        val ADHKAR_RECITER = stringPreferencesKey("adhkar_reciter")
        val CITY_NAME = stringPreferencesKey("city_name")
        val COUNTRY_NAME = stringPreferencesKey("country_name")
        val CITY_QUERY = stringPreferencesKey("city_query")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val USE_GPS = booleanPreferencesKey("use_gps")
        val CALC_METHOD = intPreferencesKey("calc_method")
        val ADHAN_ENABLED = booleanPreferencesKey("adhan_enabled")
        val PRE_ADHAN_MINUTES = intPreferencesKey("pre_adhan_minutes")
        val ADHAN_VOICE = stringPreferencesKey("adhan_voice")
        val OCC_WHITE_DAYS = booleanPreferencesKey("occ_white_days")
        val OCC_MON_THU = booleanPreferencesKey("occ_mon_thu")
        val OCC_DHUL_HIJJAH = booleanPreferencesKey("occ_dhul_hijjah")
        val OCC_RAMADAN = booleanPreferencesKey("occ_ramadan")
        val PUSH_NOTIFICATIONS_ENABLED = booleanPreferencesKey("push_notifications_enabled")
    }

    val settingsFlow: Flow<ReaderSettings> = context.dataStore.data.map { prefs ->
        ReaderSettings(
            theme = prefs[Keys.THEME]?.let { runCatching { QuranTheme.valueOf(it) }.getOrNull() }
                ?: QuranTheme.SEPIA,
            fontSizeSp = prefs[Keys.FONT_SIZE] ?: 24f,
            lineSpacingMultiplier = prefs[Keys.LINE_SPACING] ?: 1.9f,
            fontStyle = prefs[Keys.FONT_STYLE]?.let { runCatching { QuranFontStyle.valueOf(it) }.getOrNull() }
                ?: QuranFontStyle.UTHMANI,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            lastReadPage = (prefs[Keys.LAST_READ_PAGE] ?: 1).coerceIn(1, 604),
            lastSavedPage = (prefs[Keys.LAST_SAVED_PAGE] ?: prefs[Keys.LAST_READ_PAGE] ?: 1).coerceIn(1, 604),
            lastSavedSurahName = prefs[Keys.LAST_SAVED_SURAH] ?: "الفاتحة",
            lastSavedAyah = (prefs[Keys.LAST_SAVED_AYAH] ?: 1).coerceAtLeast(1),
            lastSavedAtMillis = prefs[Keys.LAST_SAVED_AT] ?: 0L,
            selectedReciter = Reciter.fromId(prefs[Keys.RECITER] ?: Reciter.ALAFASY.id),
            repeatCount = (prefs[Keys.REPEAT_COUNT] ?: 1).coerceIn(1, 10),
            offlineCompleted = prefs[Keys.OFFLINE_COMPLETED] ?: false,
            tasbeehSoundEnabled = prefs[Keys.TASBEEH_SOUND] ?: true,
            adhkarReciterId = prefs[Keys.ADHKAR_RECITER] ?: "alafasy",
            cityName = prefs[Keys.CITY_NAME] ?: "مكة المكرمة",
            countryName = prefs[Keys.COUNTRY_NAME] ?: "Saudi Arabia",
            cityQuery = prefs[Keys.CITY_QUERY] ?: "Makkah",
            latitude = prefs[Keys.LATITUDE] ?: 21.4225,
            longitude = prefs[Keys.LONGITUDE] ?: 39.8262,
            useGpsLocation = prefs[Keys.USE_GPS] ?: false,
            calculationMethod = prefs[Keys.CALC_METHOD] ?: 4,
            adhanEnabled = prefs[Keys.ADHAN_ENABLED] ?: false,
            preAdhanMinutes = prefs[Keys.PRE_ADHAN_MINUTES] ?: 0,
            adhanVoiceId = prefs[Keys.ADHAN_VOICE] ?: "makkah",
            occasionWhiteDays = prefs[Keys.OCC_WHITE_DAYS] ?: true,
            occasionMonThu = prefs[Keys.OCC_MON_THU] ?: true,
            occasionDhulHijjah = prefs[Keys.OCC_DHUL_HIJJAH] ?: true,
            occasionRamadan = prefs[Keys.OCC_RAMADAN] ?: true,
            pushNotificationsEnabled = prefs[Keys.PUSH_NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun setTheme(theme: QuranTheme) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.FONT_SIZE] = sizeSp.coerceIn(16f, 40f) }
    }

    suspend fun setLineSpacing(multiplier: Float) {
        context.dataStore.edit { it[Keys.LINE_SPACING] = multiplier.coerceIn(1.3f, 2.8f) }
    }

    suspend fun setFontStyle(style: QuranFontStyle) {
        context.dataStore.edit { it[Keys.FONT_STYLE] = style.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setLastReadPage(page: Int) {
        context.dataStore.edit { it[Keys.LAST_READ_PAGE] = page.coerceIn(1, 604) }
    }

    suspend fun setSavedReadingProgress(page: Int, surahName: String, ayah: Int) {
        context.dataStore.edit {
            it[Keys.LAST_READ_PAGE] = page.coerceIn(1, 604)
            it[Keys.LAST_SAVED_PAGE] = page.coerceIn(1, 604)
            it[Keys.LAST_SAVED_SURAH] = surahName
            it[Keys.LAST_SAVED_AYAH] = ayah.coerceAtLeast(1)
            it[Keys.LAST_SAVED_AT] = System.currentTimeMillis()
        }
    }

    suspend fun setReciter(reciter: Reciter) {
        context.dataStore.edit { it[Keys.RECITER] = reciter.id }
    }

    suspend fun setRepeatCount(count: Int) {
        context.dataStore.edit { it[Keys.REPEAT_COUNT] = count.coerceIn(1, 10) }
    }

    suspend fun setOfflineCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_COMPLETED] = completed }
    }

    suspend fun setTasbeehSound(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TASBEEH_SOUND] = enabled }
    }

    suspend fun setAdhkarReciter(reciterId: String) {
        context.dataStore.edit { it[Keys.ADHKAR_RECITER] = reciterId }
    }

    suspend fun setPrayerLocation(
        cityName: String,
        cityQuery: String,
        countryName: String,
        latitude: Double,
        longitude: Double,
        useGps: Boolean,
        method: Int
    ) {
        context.dataStore.edit {
            it[Keys.CITY_NAME] = cityName
            it[Keys.CITY_QUERY] = cityQuery
            it[Keys.COUNTRY_NAME] = countryName
            it[Keys.LATITUDE] = latitude
            it[Keys.LONGITUDE] = longitude
            it[Keys.USE_GPS] = useGps
            it[Keys.CALC_METHOD] = method
        }
    }

    suspend fun setAdhanPreferences(enabled: Boolean, preMinutes: Int, voiceId: String) {
        context.dataStore.edit {
            it[Keys.ADHAN_ENABLED] = enabled
            it[Keys.PRE_ADHAN_MINUTES] = preMinutes
            it[Keys.ADHAN_VOICE] = voiceId
        }
    }

    suspend fun setOccasionAlerts(
        whiteDays: Boolean,
        monThu: Boolean,
        dhulHijjah: Boolean,
        ramadan: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.OCC_WHITE_DAYS] = whiteDays
            it[Keys.OCC_MON_THU] = monThu
            it[Keys.OCC_DHUL_HIJJAH] = dhulHijjah
            it[Keys.OCC_RAMADAN] = ramadan
        }
    }

    suspend fun setPushNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PUSH_NOTIFICATIONS_ENABLED] = enabled }
    }
}

