package com.rishi.habits.ui

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rishi.habits.AdminHook
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.data.SettingsRepository
import com.rishi.habits.ui.edit.EditHabitScreen
import com.rishi.habits.ui.edit.EditHabitViewModel
import com.rishi.habits.ui.history.HistoryScreen
import com.rishi.habits.ui.history.HistoryViewModel
import com.rishi.habits.ui.settings.SettingsScreen
import com.rishi.habits.ui.settings.SettingsViewModel
import com.rishi.habits.ui.today.TodayScreen
import com.rishi.habits.ui.today.TodayViewModel

private const val TODAY = "today"
private const val EDIT = "edit"
private const val HABIT_ID = "habitId"
private const val EDIT_ROUTE = "$EDIT?$HABIT_ID={$HABIT_ID}"
private const val NO_ID = -1L
private const val SETTINGS = "settings"
private const val HISTORY = "history"
private const val HISTORY_ROUTE = "$HISTORY/{$HABIT_ID}"

// todayViewModel lives in the activity, so onResume can refresh its date.
@Composable
fun AppNavHost(
    repository: HabitRepository,
    settings: SettingsRepository,
    todayViewModel: TodayViewModel,
    modifier: Modifier = Modifier,
) {
    val nav = rememberNavController()
    val appSettings by settings.settings.collectAsStateWithLifecycle()
    val admin = AdminHook.tools
    NavHost(nav, startDestination = TODAY, modifier = modifier) {
        composable(TODAY) {
            val state by todayViewModel.state.collectAsStateWithLifecycle()
            // Only while resumed, so a double tap opens one screen.
            val lifecycle = LocalLifecycleOwner.current.lifecycle
            val resumed = { lifecycle.currentState == Lifecycle.State.RESUMED }
            var adminOpen by rememberSaveable { mutableStateOf(false) }
            TodayScreen(
                state = state,
                onToggle = todayViewModel::onToggle,
                onAdd = { if (resumed()) nav.navigate(EDIT) },
                onOpenHabit = { id -> if (resumed()) nav.navigate("$HISTORY/$id") },
                onLongPress = todayViewModel::onLongPress,
                onSelectToggle = todayViewModel::onSelectToggle,
                onClearSelection = todayViewModel::clearSelection,
                onDeleteSelected = todayViewModel::deleteSelected,
                onMove = todayViewModel::onMove,
                onMoveBy = todayViewModel::moveBy,
                titleNote = admin?.testDateLabel?.collectAsStateWithLifecycle()?.value,
                onTitleLongPress = admin?.let { { adminOpen = true } },
                onOpenSettings = { if (resumed()) nav.navigate(SETTINGS) },
                weekStart = appSettings.weekStart,
            )
            if (adminOpen && admin != null) {
                admin.DateDialog(onChanged = todayViewModel::refreshDate, onDismiss = { adminOpen = false })
            }
        }
        composable(HISTORY_ROUTE, arguments = listOf(navArgument(HABIT_ID) { type = NavType.LongType })) { entry ->
            val habitId = entry.arguments?.getLong(HABIT_ID) ?: NO_ID
            val vm: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory(repository, habitId, settings = settings.settings))
            val state by vm.state.collectAsStateWithLifecycle()
            val lifecycle = LocalLifecycleOwner.current.lifecycle
            val resumed = { lifecycle.currentState == Lifecycle.State.RESUMED }
            // Pops only this screen, even if called twice.
            val close = { nav.popBackStack(HISTORY_ROUTE, inclusive = true); Unit }
            // Deleted or unknown habit: back to Today.
            LaunchedEffect(state.gone) { if (state.gone) close() }
            // Animator duration scale 0 = system animations off: the fire stays still.
            val resolver = LocalContext.current.contentResolver
            val animationsOn = remember(resolver) {
                Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
            }
            HistoryScreen(
                state = state,
                animationsOn = animationsOn,
                onBack = close,
                onEdit = { if (resumed()) nav.navigate("$EDIT?$HABIT_ID=$habitId") },
                onPreviousMonth = vm::previousMonth,
                onNextMonth = vm::nextMonth,
                weekStart = appSettings.weekStart,
                onDayClick = admin?.let { t -> { day -> t.toggleDay(repository, habitId, day.date, day.done) } },
            )
        }
        composable(
            EDIT_ROUTE,
            arguments = listOf(navArgument(HABIT_ID) { type = NavType.LongType; defaultValue = NO_ID }),
        ) { entry ->
            val habitId = entry.arguments?.getLong(HABIT_ID)?.takeIf { it != NO_ID }
            val vm: EditHabitViewModel = viewModel(factory = EditHabitViewModel.Factory(repository, habitId))
            val state by vm.state.collectAsStateWithLifecycle()
            // Pops only this screen, even if called twice.
            val close = { nav.popBackStack(EDIT_ROUTE, inclusive = true); Unit }
            LaunchedEffect(state.finished) { if (state.finished) close() }
            EditHabitScreen(
                state = state,
                onBack = close,
                onNameChange = vm::onNameChange,
                onIconSelect = vm::onIconSelect,
                onColorSelect = vm::onColorSelect,
                onFreqTypeSelect = vm::onFreqTypeSelect,
                onDayToggle = vm::onDayToggle,
                onSave = vm::save,
                onDelete = vm::delete,
                weekStart = appSettings.weekStart,
            )
        }
        composable(SETTINGS) {
            val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(settings))
            val state by vm.state.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val version = remember(context) {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
            }
            SettingsScreen(
                settings = state,
                version = version,
                onBack = { nav.popBackStack(SETTINGS, inclusive = true); Unit },
                onTheme = vm::setTheme,
                onWeekStart = vm::setWeekStart,
                onRolloverHour = vm::setRolloverHour,
                onHaptics = vm::setHaptics,
            )
        }
    }
}
