package com.abdulrahmandawood.quran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abdulrahmandawood.quran.ui.QuranApp
import com.abdulrahmandawood.quran.ui.theme.AlQuranTheme
import com.abdulrahmandawood.quran.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            AlQuranTheme(theme = settings.theme) {
                QuranApp(viewModel = viewModel)
            }
        }
    }
}
