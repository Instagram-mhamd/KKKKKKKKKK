package com.abdulrahmandawood.quran

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abdulrahmandawood.quran.core.util.NotificationInboxStore
import com.abdulrahmandawood.quran.ui.QuranApp
import com.abdulrahmandawood.quran.ui.theme.AlQuranTheme
import com.abdulrahmandawood.quran.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private val openNotificationsSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleNotificationIntent(intent)
        enableEdgeToEdge()
        hideSystemNavigationBars()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            AlQuranTheme(theme = settings.theme) {
                QuranApp(
                    viewModel = viewModel,
                    openNotificationsSignal = openNotificationsSignal.intValue
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        NotificationInboxStore.syncFromActiveTray(this)
        intent ?: return
        val captured = NotificationInboxStore.captureFromIntent(this, intent)
        val wantsOpen = intent.getBooleanExtra(
            com.abdulrahmandawood.quran.core.util.QuranFirebaseMessagingService.EXTRA_OPEN_NOTIFICATIONS,
            false
        ) || intent.hasExtra("google.message_id")
        if (captured || wantsOpen) {
            openNotificationsSignal.intValue += 1
            intent.removeExtra(com.abdulrahmandawood.quran.core.util.QuranFirebaseMessagingService.EXTRA_OPEN_NOTIFICATIONS)
            intent.removeExtra("gcm.notification.body")
            intent.removeExtra("gcm.notification.title")
            intent.removeExtra("gcm.n.body")
            intent.removeExtra("gcm.n.title")
            intent.removeExtra("body")
            intent.removeExtra("title")
            intent.removeExtra("message")
            intent.removeExtra("alert")
            intent.removeExtra("google.message_id")
            intent.removeExtra("message_id")
            intent.removeExtra("gcm.message_id")
            intent.removeExtra("google.sent_time")
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemNavigationBars()
        }
    }

    private fun hideSystemNavigationBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.navigationBars())
    }
}
