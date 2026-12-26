package com.abdulrahmandawood.quran

import android.app.Application
import com.abdulrahmandawood.quran.core.AppContainer
import com.abdulrahmandawood.quran.core.util.KhatmahReminderWorker

class QuranApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        KhatmahReminderWorker.ensureChannel(this)
    }
}
