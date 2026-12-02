package com.rishi.habits

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.runtime.collectAsState
import com.rishi.habits.data.ThemeMode
import com.rishi.habits.ui.AppNavHost
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.theme.LocalHaptics
import com.rishi.habits.ui.today.TodayViewModel

class MainActivity : ComponentActivity() {

    private val container get() = (application as GrimTrackApp).container
    private val repository get() = container.repository
    private val settings get() = container.settings

    private val viewModel: TodayViewModel by viewModels { TodayViewModel.Factory(repository, settings = settings.settings) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // The first value is already loaded, so the theme does not flash.
            val current by settings.settings.collectAsState()
            val dark = when (current.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // System bar icons follow the chosen theme, not the phone's.
            DisposableEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            CompositionLocalProvider(LocalHaptics provides current.haptics) {
                GrimTrackTheme(darkTheme = dark) {
                    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        AppNavHost(repository, settings, viewModel, Modifier.padding(innerPadding))
                    }
                }
            }
        }
    }

    // A new day shows after midnight.
    override fun onResume() {
        super.onResume()
        viewModel.refreshDate()
    }
}
