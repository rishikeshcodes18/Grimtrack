package com.rishi.habits.admin

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.rishi.habits.R
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Plain Material 3 defaults (debug tool, exempt from the look rules).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDateDialog(tools: DebugAdminTools, onChanged: () -> Unit, onDismiss: () -> Unit) {
    val current by tools.current.collectAsState()
    var picking by remember { mutableStateOf(false) }

    if (picking) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        tools.set(pickerMillisToDate(it))
                        onChanged()
                    }
                    picking = false
                }) { Text(stringResource(R.string.admin_pick_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(R.string.admin_pick_cancel)) }
            },
        ) { DatePicker(state) }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.admin_title)) },
        text = {
            Column {
                Text(stringResource(R.string.admin_current, current.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))))
                Text(stringResource(R.string.admin_warning))
                TextButton(onClick = { tools.plusDays(-1); onChanged() }) { Text(stringResource(R.string.admin_minus_day)) }
                TextButton(onClick = { tools.plusDays(1); onChanged() }) { Text(stringResource(R.string.admin_plus_day)) }
                TextButton(onClick = { picking = true }) { Text(stringResource(R.string.admin_pick_date)) }
                TextButton(onClick = { tools.reset(); onChanged() }) { Text(stringResource(R.string.admin_reset)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.admin_close)) } },
    )
}
