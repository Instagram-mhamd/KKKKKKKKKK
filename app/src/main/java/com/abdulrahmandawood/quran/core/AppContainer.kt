package com.abdulrahmandawood.quran.core

import android.content.Context
import com.abdulrahmandawood.quran.data.local.QuranDatabase
import com.abdulrahmandawood.quran.data.local.SettingsDataStore
import com.abdulrahmandawood.quran.data.remote.PrayerApiService
import com.abdulrahmandawood.quran.data.remote.QuranApiService
import com.abdulrahmandawood.quran.data.repository.QuranRepositoryImpl
import com.abdulrahmandawood.quran.domain.repository.QuranRepository
import com.abdulrahmandawood.quran.media.QuranAudioPlayer

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: QuranDatabase = QuranDatabase.getInstance(appContext)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(appContext)
    private val apiService: QuranApiService = QuranApiService()
    val prayerApiService: PrayerApiService = PrayerApiService()

    val repository: QuranRepository = QuranRepositoryImpl(
        context = appContext,
        database = database,
        apiService = apiService,
        settingsDataStore = settingsDataStore
    )

    val audioPlayer: QuranAudioPlayer = QuranAudioPlayer(
        context = appContext,
        repository = repository
    )
}

