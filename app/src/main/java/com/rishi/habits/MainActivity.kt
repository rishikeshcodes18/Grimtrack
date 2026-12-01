package com.rishi.habits

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.rishi.habits.ui.AppNavHost
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.today.TodayViewModel

class MainActivity : ComponentActivity() {

    private val repository get() = (application as GrimTrackApp).container.repository

    private val viewModel: TodayViewModel by viewModels { TodayViewModel.Factory(repository) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GrimTrackTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppNavHost(repository, viewModel, Modifier.padding(innerPadding))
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
