package com.rishi.habits.ui.settings

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rishi.habits.R
import com.rishi.habits.data.AppSettings
import com.rishi.habits.data.ThemeMode
import com.rishi.habits.logic.REMINDER_STEP_MINUTES
import com.rishi.habits.ui.components.FadeMenu
import com.rishi.habits.ui.components.FadeMenuItem
import com.rishi.habits.ui.components.RulerPicker
import com.rishi.habits.ui.theme.GrimTrackTheme
import java.time.DayOfWeek

private val rolloverLabels = listOf(
    R.string.rollover_0, R.string.rollover_1, R.string.rollover_2, R.string.rollover_3, R.string.rollover_4,
)

// One scrolling list. Group headers, 56dp rows, a hairline between groups only.
@Composable
fun SettingsScreen(
    settings: AppSettings,
    version: String,
    onBack: () -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onWeekStart: (DayOfWeek) -> Unit,
    onRolloverHour: (Int) -> Unit,
    onHaptics: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    notificationsOn: Boolean = true,
    onReminderOn: (Boolean) -> Unit = {},
    onReminderMinutes: (Int) -> Unit = {},
    onNotifications: () -> Unit = {},
    onBatteryHelp: () -> Unit = {},
    is24Hour: Boolean = DateFormat.is24HourFormat(LocalContext.current),
) {
    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.edit_back),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            DropdownRow(
                label = stringResource(R.string.settings_theme),
                options = listOf(
                    stringResource(R.string.theme_system), stringResource(R.string.theme_light), stringResource(R.string.theme_dark),
                ),
                selected = ThemeMode.entries.indexOf(settings.theme),
                onSelect = { onTheme(ThemeMode.entries[it]) },
            )
            DropdownRow(
                label = stringResource(R.string.settings_week_start),
                options = listOf(stringResource(R.string.week_monday), stringResource(R.string.week_sunday)),
                selected = if (settings.weekStart == DayOfWeek.SUNDAY) 1 else 0,
                onSelect = { onWeekStart(if (it == 1) DayOfWeek.SUNDAY else DayOfWeek.MONDAY) },
            )
            DropdownRow(
                label = stringResource(R.string.settings_day_ends),
                options = rolloverLabels.map { stringResource(it) },
                selected = settings.rolloverHour,
                onSelect = onRolloverHour,
            )
            Group(R.string.settings_group_reminders) {
                SwitchRow(stringResource(R.string.settings_daily_reminder), settings.reminderOn, onReminderOn)
                if (settings.reminderOn) ReminderTimePicker(settings.reminderMinutes, is24Hour, onReminderMinutes)
                NotificationsRow(notificationsOn, onNotifications)
                BatteryHelpRow(onBatteryHelp)
            }
            Group(R.string.settings_group_feedback) {
                SwitchRow(stringResource(R.string.settings_haptics), settings.haptics, onHaptics)
            }
            Group(R.string.settings_group_about) {
                Column(Modifier.fillMaxWidth().padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.settings_version, version),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.settings_about_line),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Group(title: Int, first: Boolean = false, content: @Composable () -> Unit) {
    if (!first) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp).semantics { heading() },
    )
    content()
}

// Label left, current value right; tap opens a menu anchored to the right (same style as the Today menu).
@Composable
private fun DropdownRow(label: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val value = options[selected]
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(role = Role.DropdownList) { open = true }
            .semantics { contentDescription = "$label, $value" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Box {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FadeMenu(expanded = open, onDismiss = { open = false }) {
                options.forEachIndexed { index, option ->
                    FadeMenuItem(option, selected = index == selected, onClick = { open = false; onSelect(index) })
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedBorderColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            ),
        )
    }
}

// The chosen time, then an hour strip and a minute strip.
@Composable
private fun ReminderTimePicker(minutes: Int, is24Hour: Boolean, onChange: (Int) -> Unit) {
    val hour = minutes / 60
    val minute = minutes % 60
    val resources = LocalResources.current
    Text(
        text = timeLabel(hour, minute, is24Hour),
        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    )
    RulerPicker(
        values = hourValues,
        selected = hour,
        label = ::twoDigits,
        onSelect = { onChange(it * 60 + minute) },
        contentDescription = stringResource(R.string.reminder_hour),
        spokenValue = { resources.getQuantityString(R.plurals.reminder_hour_value, it, it) },
    )
    RulerPicker(
        values = minuteValues,
        selected = minute,
        label = ::twoDigits,
        onSelect = { onChange(hour * 60 + it) },
        contentDescription = stringResource(R.string.reminder_minute),
        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
        spokenValue = { resources.getQuantityString(R.plurals.reminder_minute_value, it, it) },
    )
}

private val hourValues = (0..23).toList()
private val minuteValues = (0..59 step REMINDER_STEP_MINUTES).toList()

private fun twoDigits(value: Int) = value.toString().padStart(2, '0')

// "20:00", or "8:00 pm" when the phone uses 12-hour time.
@Composable
private fun timeLabel(hour: Int, minute: Int, is24Hour: Boolean): String =
    if (is24Hour) "${twoDigits(hour)}:${twoDigits(minute)}"
    else stringResource(
        if (hour < 12) R.string.reminder_time_am else R.string.reminder_time_pm,
        (hour + 11) % 12 + 1,
        twoDigits(minute),
    )

@Composable
private fun NotificationsRow(on: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.settings_notifications),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(if (on) R.string.value_on else R.string.value_off),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Opens the app's system page; the tip says where to tap.
@Composable
private fun BatteryHelpRow(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.settings_reminders_help),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.settings_reminders_help_tip),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, backgroundColor = 0xFF141415)
@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun SettingsScreenPreview() {
    GrimTrackTheme { SettingsScreen(AppSettings(), "1.0", {}, {}, {}, {}, {}) }
}
