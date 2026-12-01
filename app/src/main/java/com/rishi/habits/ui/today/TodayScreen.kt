package com.rishi.habits.ui.today

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rishi.habits.R
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.TodayHabit
import com.rishi.habits.logic.FreqType
import com.rishi.habits.ui.components.HabitIcons
import com.rishi.habits.ui.components.PrimaryButton
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.theme.HabitPalette
import java.time.LocalDate

private val ToggleEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun TodayScreen(
    state: TodayUiState,
    onToggle: (Long) -> Unit,
    onAdd: () -> Unit,
    onOpenHabit: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatTodayTitle(state.date, locale),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                IconButton(onClick = onAdd) {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.add_habit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (!state.loading && state.habits.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = stringResource(R.string.today_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PrimaryButton(stringResource(R.string.add_habit), onAdd)
                }
            }
        }
        items(state.habits, key = { it.habit.id }) { row ->
            TodayRow(row, onToggle = { onToggle(row.habit.id) }, onOpen = { onOpenHabit(row.habit.id) })
        }
    }
}

@Composable
private fun TodayRow(row: TodayHabit, onToggle: () -> Unit, onOpen: () -> Unit) {
    val habitColor = HabitPalette.shade(row.habit.color)
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClickLabel = stringResource(R.string.edit_title_edit), onClick = onOpen)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Same 24dp box every row; unknown icon key leaves it empty.
        Box(Modifier.size(24.dp)) {
            HabitIcons.forKey(row.habit.icon)?.let {
                Icon(painterResource(it.drawable), contentDescription = null, tint = habitColor)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = row.habit.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        DoneToggle(done = row.done, name = row.habit.name, color = habitColor, onToggle = onToggle)
    }
}

// Not done: neutral box. Done: the tally stroke in the habit colour. Only color animates.
@Composable
private fun DoneToggle(done: Boolean, name: String, color: Color, onToggle: () -> Unit) {
    val spec = tween<Color>(durationMillis = 150, easing = ToggleEasing)
    val boxColor by animateColorAsState(
        if (done) Color.Transparent else MaterialTheme.colorScheme.outline, spec, label = "box",
    )
    val strokeColor by animateColorAsState(
        if (done) color else Color.Transparent, spec, label = "stroke",
    )
    val description = stringResource(if (done) R.string.today_undo_done else R.string.today_mark_done, name)
    Box(
        modifier = Modifier
            .size(48.dp)
            .toggleable(value = done, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .border(1.dp, boxColor, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_tally_stroke), contentDescription = null, tint = strokeColor)
        }
    }
}

private fun previewHabit(id: Long, name: String, icon: String, color: Int) = HabitEntity(
    id = id, name = name, icon = icon, color = color, freqType = FreqType.DAILY.dbValue,
    freqDays = 0, reminderTime = null, createdAt = 0L, updatedAt = 0L,
)

private val previewState = TodayUiState(
    LocalDate.of(2026, 12, 1),
    listOf(
        TodayHabit(previewHabit(1, "Read 20 pages", "menu_book", HabitPalette.colors[0]), done = true),
        TodayHabit(previewHabit(2, "Walk 30 min", "directions_walk", HabitPalette.colors[2]), done = false),
        TodayHabit(previewHabit(3, "Stretch", "self_improvement", HabitPalette.colors[4]), done = true),
    ),
)

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, backgroundColor = 0xFF141415)
@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun TodayScreenPreview() {
    GrimTrackTheme { TodayScreen(previewState, onToggle = {}, onAdd = {}, onOpenHabit = {}) }
}
