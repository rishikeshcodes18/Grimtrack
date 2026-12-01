package com.rishi.habits.ui.edit

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rishi.habits.R
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.dayBit
import com.rishi.habits.ui.components.HabitIcons
import com.rishi.habits.ui.components.PrimaryButton
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.theme.HabitPalette
import java.time.DayOfWeek
import java.time.format.TextStyle

private val ToggleEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val ControlShape = RoundedCornerShape(8.dp)
private const val GRID_COLUMNS = 6

@Composable
fun EditHabitScreen(
    state: EditHabitUiState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onIconSelect: (String) -> Unit,
    onColorSelect: (Int) -> Unit,
    onFreqTypeSelect: (FreqType) -> Unit,
    onDayToggle: (DayOfWeek) -> Unit,
    onPerWeekChange: (Int) -> Unit,
    // Gets the icon's default name, saved when the name is blank.
    onSave: (defaultName: String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    val defaultName = HabitIcons.forKey(form.icon)?.let { stringResource(it.defaultName) }.orEmpty()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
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
                text = stringResource(if (state.isNew) R.string.edit_title_new else R.string.edit_title_edit),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 4.dp).semantics { heading() },
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Label above, like the other groups: an inside label hides the placeholder until focused.
            val nameLabel = stringResource(R.string.edit_name)
            Group(nameLabel) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    placeholder = { Text(defaultName, color = MaterialTheme.colorScheme.outline) },
                    singleLine = true,
                    shape = ControlShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = nameLabel },
                )
            }
            Group(stringResource(R.string.edit_icon)) {
                IconGrid(selected = form.icon, color = HabitPalette.shade(form.color), onSelect = onIconSelect)
            }
            Group(stringResource(R.string.edit_color)) {
                ColorRow(selected = form.color, onSelect = onColorSelect)
            }
            Group(stringResource(R.string.edit_frequency)) {
                FrequencyPicker(form.freqType, onFreqTypeSelect)
                when (form.freqType) {
                    FreqType.DAILY -> Unit
                    FreqType.WEEKDAYS -> DayToggles(form.weekdayMask, HabitPalette.shade(form.color), onDayToggle)
                    FreqType.X_PER_WEEK -> PerWeekStepper(form.perWeek, onPerWeekChange)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(
                    text = stringResource(R.string.edit_save),
                    onClick = { onSave(defaultName) },
                    enabled = form.isValid(defaultName) && !state.loading,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!state.isNew) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        shape = ControlShape,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(stringResource(R.string.edit_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(16.dp),
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_text, state.storedName)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text(stringResource(R.string.delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.delete_cancel), color = MaterialTheme.colorScheme.onSurface)
                }
            },
        )
    }
}

@Composable
private fun Group(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

// Active cell = surface step + hairline.
private fun Modifier.activeCell(active: Boolean, raised: Color, hairline: Color): Modifier =
    if (active) background(raised, ControlShape).border(1.dp, hairline, ControlShape) else this

@Composable
private fun IconGrid(selected: String, color: Color, onSelect: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column {
        HabitIcons.all.chunked(GRID_COLUMNS).forEach { line ->
            Row(Modifier.fillMaxWidth()) {
                line.forEach { icon ->
                    val active = icon.key == selected
                    val label = stringResource(icon.label)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(ControlShape)
                            .activeCell(active, scheme.surfaceVariant, scheme.outlineVariant)
                            .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(icon.key) })
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(icon.drawable),
                            contentDescription = null,
                            tint = if (active) color else scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorRow(selected: Int, onSelect: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth()) {
        HabitPalette.colors.zip(HabitPalette.labels).forEach { (color, labelRes) ->
            val active = color == HabitPalette.resolve(selected)
            val label = stringResource(labelRes)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(ControlShape)
                    .activeCell(active, scheme.surfaceVariant, scheme.outlineVariant)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(color) })
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(24.dp).background(HabitPalette.shade(color), RoundedCornerShape(6.dp)))
            }
        }
    }
}

@Composable
private fun FrequencyPicker(selected: FreqType, onSelect: (FreqType) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val options = listOf(
        FreqType.DAILY to R.string.freq_daily,
        FreqType.WEEKDAYS to R.string.freq_weekdays,
        FreqType.X_PER_WEEK to R.string.freq_per_week,
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (type, label) ->
            SegmentedButton(
                selected = type == selected,
                onClick = { onSelect(type) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size, ControlShape),
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = scheme.surfaceVariant,
                    activeContentColor = scheme.onSurface,
                    activeBorderColor = scheme.outlineVariant,
                    inactiveContainerColor = Color.Transparent,
                    inactiveContentColor = scheme.onSurfaceVariant,
                    inactiveBorderColor = scheme.outlineVariant,
                ),
            ) {
                Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// Widens the content by `x` on each side, into the parent's padding.
private fun Modifier.bleed(x: Dp): Modifier = layout { measurable, constraints ->
    val px = x.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + 2 * px, maxWidth = constraints.maxWidth + 2 * px),
    )
    layout(constraints.maxWidth, placeable.height) { placeable.place(-px, 0) }
}

// Mon first. Narrow letter shown, full day name read out.
// 12dp side padding (bleeds 4dp) so each toggle is >= 48dp wide on a 360dp phone.
@Composable
private fun DayToggles(mask: Int, color: Color, onToggle: (DayOfWeek) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    Row(Modifier.fillMaxWidth().bleed(4.dp)) {
        DayOfWeek.entries.forEach { day ->
            val on = mask and dayBit(day) != 0
            val spec = tween<Color>(durationMillis = 150, easing = ToggleEasing)
            val text by animateColorAsState(if (on) color else scheme.onSurfaceVariant, spec, label = "day")
            val fill by animateColorAsState(if (on) scheme.surfaceVariant else Color.Transparent, spec, label = "fill")
            val line by animateColorAsState(if (on) scheme.outlineVariant else Color.Transparent, spec, label = "line")
            val name = day.getDisplayName(TextStyle.FULL, locale)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(ControlShape)
                    .background(fill, ControlShape)
                    .border(1.dp, line, ControlShape)
                    .toggleable(value = on, role = Role.Checkbox, onValueChange = { onToggle(day) })
                    .semantics { contentDescription = name },
                contentAlignment = Alignment.Center,
            ) {
                Text(day.getDisplayName(TextStyle.NARROW, locale), style = MaterialTheme.typography.labelLarge, color = text)
            }
        }
    }
}

@Composable
private fun PerWeekStepper(count: Int, onChange: (Int) -> Unit) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange(count - 1) }, enabled = count > HabitForm.PER_WEEK_RANGE.first) {
            Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.per_week_less), tint = tint)
        }
        Text(
            text = pluralStringResource(R.plurals.per_week_count, count, count),
            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        IconButton(onClick = { onChange(count + 1) }, enabled = count < HabitForm.PER_WEEK_RANGE.last) {
            Icon(painterResource(R.drawable.ic_add), stringResource(R.string.per_week_more), tint = tint)
        }
    }
}

private val previewForm = HabitForm(name = "Gym", icon = "fitness_center", color = HabitPalette.colors[2])
    .withFreqType(FreqType.WEEKDAYS)

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, backgroundColor = 0xFF141415)
@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun EditHabitScreenPreview() {
    GrimTrackTheme {
        EditHabitScreen(
            state = EditHabitUiState(form = previewForm, isNew = false, loading = false, storedName = previewForm.name),
            onBack = {}, onNameChange = {}, onIconSelect = {}, onColorSelect = {}, onFreqTypeSelect = {},
            onDayToggle = {}, onPerWeekChange = {}, onSave = {}, onDelete = {},
        )
    }
}
