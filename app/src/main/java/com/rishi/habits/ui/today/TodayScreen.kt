package com.rishi.habits.ui.today

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rishi.habits.R
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.logic.Completion
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.HeatCell
import com.rishi.habits.logic.StreakCalculator
import com.rishi.habits.logic.completion
import com.rishi.habits.logic.heatmap
import com.rishi.habits.logic.weekdayMask
import com.rishi.habits.ui.components.FireLayers
import com.rishi.habits.ui.components.HabitIcons
import com.rishi.habits.ui.components.PrimaryButton
import com.rishi.habits.ui.theme.FireColors
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.theme.HabitPalette
import com.rishi.habits.ui.theme.HeatDueDark
import com.rishi.habits.ui.theme.HeatDueLight
import com.rishi.habits.ui.theme.LocalIsDarkTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle as DayNameStyle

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
            HabitRowCard(row, onToggle = { onToggle(row.habit.id) }, onOpen = { onOpenHabit(row.habit.id) })
        }
    }
}

// Card: header (icon, name) and heatmap on the left; streak badge above the done toggle on the right.
// The heatmap has no click of its own, so a tap on it opens History like the rest of the card.
@Composable
private fun HabitRowCard(row: TodayRow, onToggle: () -> Unit, onOpen: () -> Unit) {
    val habitColor = HabitPalette.shade(row.habit.color)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClickLabel = stringResource(R.string.history_open), onClick = onOpen)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f).padding(top = 12.dp)) {
            Row(Modifier.height(24.dp), verticalAlignment = Alignment.CenterVertically) {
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
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Heatmap(row.heatmap, habitColor, Modifier.padding(start = 12.dp))
                // Ring centred in the free space right of the heatmap, vertically on it.
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    CompletionRing(row.completion, habitColor)
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            StreakBadge(row.streak, row.inWeeks, Modifier.padding(end = 12.dp, top = 8.dp))
            DoneToggle(done = row.done, name = row.habit.name, color = habitColor, onToggle = onToggle)
        }
    }
}

// Current month, Monday first, letter row on top. Hidden from TalkBack: History has the readable calendar.
@Composable
private fun Heatmap(cells: List<HeatCell>, doneColor: Color, modifier: Modifier = Modifier) {
    val dueColor = if (LocalIsDarkTheme.current) HeatDueDark else HeatDueLight
    val muted = MaterialTheme.colorScheme.outline
    val locale = LocalConfiguration.current.locales[0]
    val shape = RoundedCornerShape(4.dp)
    Column(
        modifier = modifier.clearAndSetSemantics { testTag = "heatmap" },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    text = day.getDisplayName(DayNameStyle.NARROW, locale),
                    // Slot stays 12dp; the letter is centred in it and may spill over evenly at large font scales.
                    modifier = Modifier.width(12.dp).wrapContentWidth(unbounded = true),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { cell ->
                    val box = Modifier.size(12.dp)
                    Box(
                        when (cell) {
                            HeatCell.DONE -> box.clip(shape).background(doneColor)
                            HeatCell.DUE -> box.clip(shape).background(dueColor)
                            HeatCell.FUTURE -> box.border(1.dp, dueColor, shape)
                            HeatCell.OFF -> box.drawBehind { drawX(muted) }
                            HeatCell.EMPTY -> box
                        }
                    )
                }
            }
        }
    }
}

// Thin X for an unscheduled day: two diagonals, 3dp inset, 1.5dp round-cap stroke.
private fun DrawScope.drawX(color: Color) {
    val inset = 3.dp.toPx()
    val stroke = 1.5.dp.toPx()
    val end = size.width - inset
    val bottom = size.height - inset
    drawLine(color, Offset(inset, inset), Offset(end, bottom), stroke, StrokeCap.Round)
    drawLine(color, Offset(end, inset), Offset(inset, bottom), stroke, StrokeCap.Round)
}

// Static ring: arc = done/live in the habit shade on a faint track. Own TalkBack stop.
// Nothing counted yet (live 0): "0%" and "0/0", track only.
@Composable
private fun CompletionRing(completion: Completion, color: Color, modifier: Modifier = Modifier) {
    val track = if (LocalIsDarkTheme.current) HeatDueDark else HeatDueLight
    val figures = TextStyle(fontFeatureSettings = "tnum", letterSpacing = 0.sp)
    val percent = completion.percent
    val description = pluralStringResource(
        R.plurals.today_completion_description, completion.live, percent, completion.done, completion.live,
    )
    Box(
        modifier = modifier
            // requiredSize: stays a 72dp circle even when the free space beside the heatmap is narrower.
            .requiredSize(72.dp)
            // Own TalkBack stop (a merge boundary under the clickable card). The "60%" and "3/5"
            // texts are cleared below, so only the description is read.
            .semantics(mergeDescendants = true) {
                contentDescription = description
                testTag = "completion_ring"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            // No arc at 0 done: a round cap would draw a dot.
            if (completion.done > 0) {
                drawArc(
                    color, -90f, 360f * completion.done / completion.live, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        // Unbounded width: wide figures spill evenly at large font scales, never clip.
        Column(
            Modifier.wrapContentWidth(unbounded = true).clearAndSetSemantics { },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.today_completion_pct, percent),
                style = figures.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = stringResource(R.string.today_completion_fraction, completion.done, completion.live),
                style = figures.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.outline,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

// Small static fire + figure. Fire orange when live, muted grey at 0. Unit only for TalkBack.
@Composable
private fun StreakBadge(streak: Int, inWeeks: Boolean, modifier: Modifier = Modifier) {
    val dark = LocalIsDarkTheme.current
    val live = streak > 0
    val muted = MaterialTheme.colorScheme.outline
    val description = pluralStringResource(
        if (inWeeks) R.plurals.today_streak_weeks else R.plurals.today_streak_days, streak, streak,
    )
    val figure = streak.toString()
    Row(
        // Own TalkBack stop: the description is read, the figure Text is cleared.
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = description
            testTag = "streak_badge"
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FireLayers(
            outer = if (live) FireColors.outer(dark) else muted,
            inner = if (live) FireColors.inner(dark) else muted,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        // Wrapper clears the figure for TalkBack; the Text node stays in the unmerged tree.
        Box(Modifier.clearAndSetSemantics { }) {
            Text(
                text = figure,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                    letterSpacing = 0.sp,
                ),
                color = if (live) FireColors.outer(dark) else muted,
            )
        }
    }
}

// Not done: neutral box. Done: a tick in the habit colour. Only color animates.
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
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = strokeColor)
        }
    }
}

private fun previewHabit(id: Long, name: String, icon: String, color: Int, freqType: FreqType = FreqType.DAILY, freqDays: Int = 0) =
    HabitEntity(
        id = id, name = name, icon = icon, color = color, freqType = freqType.dbValue,
        freqDays = freqDays, reminderTime = null, createdAt = 0L, updatedAt = 0L,
    )

private val previewDay = LocalDate.of(2026, 12, 15)

// Done days counted back from today, skipping the given offsets.
private fun previewRow(
    habit: HabitEntity,
    doneBack: IntRange,
    gaps: Set<Int> = emptySet(),
    firstDay: LocalDate = previewDay.minusDays(60),
): TodayRow {
    val freqType = FreqType.fromDb(habit.freqType)
    val doneDates = doneBack.filterNot { it in gaps }.map { previewDay.minusDays(it.toLong()) }.toSet()
    return TodayRow(
        habit = habit,
        done = previewDay in doneDates,
        streak = StreakCalculator.calculate(freqType, habit.freqDays, doneDates, previewDay, firstDay).current,
        inWeeks = freqType == FreqType.X_PER_WEEK,
        heatmap = heatmap(freqType, habit.freqDays, doneDates, firstDay, previewDay),
        completion = completion(freqType, habit.freqDays, doneDates, firstDay, previewDay),
    )
}

private val previewState = TodayUiState(
    previewDay,
    listOf(
        previewRow(previewHabit(1, "Read 20 pages", "menu_book", HabitPalette.colors[0]), 0..11, gaps = setOf(12)),
        previewRow(previewHabit(2, "Walk 30 min", "directions_walk", HabitPalette.colors[2]), 1..3),
        previewRow(previewHabit(3, "Stretch", "self_improvement", HabitPalette.colors[4]), 3..20, gaps = setOf(5, 9)),
        // Created today, not done: "0%" and "0/0".
        previewRow(previewHabit(5, "Journal", "menu_book", HabitPalette.colors[1]), 1..0, firstDay = previewDay),
        previewRow(
            previewHabit(4, "Gym", "fitness_center", HabitPalette.colors[3], FreqType.WEEKDAYS, weekdayMask(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)),
            0..27, gaps = (2..27).filter { previewDay.minusDays(it.toLong()).dayOfWeek == DayOfWeek.MONDAY }.toSet(),
        ),
    ),
)

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, backgroundColor = 0xFF141415)
@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun TodayScreenPreview() {
    GrimTrackTheme { TodayScreen(previewState, onToggle = {}, onAdd = {}, onOpenHabit = {}) }
}
