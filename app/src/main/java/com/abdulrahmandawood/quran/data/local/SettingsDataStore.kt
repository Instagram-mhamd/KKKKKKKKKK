package com.abdulrahmandawood.quran.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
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
        val RECITER = stringPreferencesKey("reciter")
        val REPEAT_COUNT = intPreferencesKey("repeat_count")
        val OFFLINE_COMPLETED = booleanPreferencesKey("offline_completed")
        val TASBEEH_SOUND = booleanPreferencesKey("tasbeeh_sound")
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
            selectedReciter = Reciter.fromId(prefs[Keys.RECITER] ?: Reciter.ALAFASY.id),
            repeatCount = (prefs[Keys.REPEAT_COUNT] ?: 1).coerceIn(1, 10),
            offlineCompleted = prefs[Keys.OFFLINE_COMPLETED] ?: false,
            tasbeehSoundEnabled = prefs[Keys.TASBEEH_SOUND] ?: true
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
}
