package com.rishi.habits

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.today.TodayScreen
import com.rishi.habits.ui.today.TodayViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TodayViewModel by viewModels {
        TodayViewModel.Factory((application as GrimTrackApp).container.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GrimTrackTheme {
                val state by viewModel.state.collectAsState()
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    TodayScreen(state, viewModel::onToggle, Modifier.padding(innerPadding))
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
