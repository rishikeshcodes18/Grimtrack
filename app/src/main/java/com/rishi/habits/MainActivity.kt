package com.rishi.habits

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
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
import com.rishi.habits.data.SettingsRepository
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
            AskNotificationsOnce(settings)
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

// Android 13+: asks for notifications once, at the first start with reminders on. Later asks go through Settings.
// Never under instrumentation: a phone test must not show the dialog or write to the real settings.
@Composable
private fun AskNotificationsOnce(settings: SettingsRepository) {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    if (runningUnderTest(context)) return
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        val current = settings.settings.value
        val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (current.reminderOn && !current.notifAsked && !granted) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            settings.update { it.copy(notifAsked = true) }
        }
    }
}
