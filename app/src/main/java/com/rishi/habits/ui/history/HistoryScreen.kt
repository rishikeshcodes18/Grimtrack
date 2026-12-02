package com.rishi.habits.ui.history

import android.content.res.Configuration
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rishi.habits.R
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.logic.CalendarDay
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.Streak
import com.rishi.habits.logic.calendarDays
import com.rishi.habits.logic.flameAnimates
import com.rishi.habits.ui.components.FireLayers
import com.rishi.habits.ui.theme.FireColors
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.theme.HabitPalette
import com.rishi.habits.ui.theme.LocalIsDarkTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

private val FlickerEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

// Read-only history: streak block (owner-approved fire, M3) and a month calendar.
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    animationsOn: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
    onDayClick: ((CalendarDay) -> Unit)? = null,
) {
    val habit = state.habit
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
                text = habit?.name.orEmpty(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
            )
            IconButton(onClick = onEdit, enabled = habit != null) {
                Icon(
                    painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(R.string.history_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (habit == null) return@Column
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            StreakBlock(state.streak, state.streakInWeeks, animationsOn)
            CalendarCard(state, HabitPalette.shade(habit.color), onPreviousMonth, onNextMonth, onDayClick)
        }
    }
}

@Composable
private fun StreakBlock(streak: Streak, inWeeks: Boolean, animationsOn: Boolean) {
    val dark = LocalIsDarkTheme.current
    val live = streak.current > 0
    val muted = MaterialTheme.colorScheme.outline
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.streak_current),
            style = MaterialTheme.typography.bodyMedium,
            color = secondary,
        )
        Spacer(Modifier.height(8.dp))
        Fire(
            outer = if (live) FireColors.outer(dark) else muted,
            inner = if (live) FireColors.inner(dark) else muted,
            animate = flameAnimates(streak.current, animationsOn),
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = streak.current.toString(),
                style = MaterialTheme.typography.displayLarge,
                color = if (live) FireColors.outer(dark) else muted,
                modifier = Modifier.alignByBaseline().testTag("streak_current"),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = pluralStringResource(
                    if (inWeeks) R.plurals.streak_weeks else R.plurals.streak_days,
                    streak.current,
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = secondary,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Text(
            text = stringResource(R.string.streak_best, streak.best),
            style = MaterialTheme.typography.bodyMedium,
            color = secondary,
            modifier = Modifier.testTag("streak_best"),
        )
    }
}

// Two flat layers from local_fire_department. The flicker loop exists only when animate is true.
@Composable
private fun Fire(outer: Color, inner: Color, animate: Boolean) {
    var layer = Modifier.size(40.dp).testTag("streak_fire")
    if (animate) {
        val transition = rememberInfiniteTransition(label = "fire")
        val spec = infiniteRepeatable<Float>(tween(1200, easing = FlickerEasing), RepeatMode.Reverse)
        val scale by transition.animateFloat(1f, 1.06f, spec, label = "fireScale")
        val alpha by transition.animateFloat(1f, 0.85f, spec, label = "fireAlpha")
        layer = layer.graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
            transformOrigin = TransformOrigin(0.5f, 1f)
        }
    }
    FireLayers(outer, inner, layer)
}

@Composable
private fun CalendarCard(
    state: HistoryUiState,
    habitColor: Color,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: ((CalendarDay) -> Unit)?,
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousMonth, enabled = state.canGoBack) {
                Icon(
                    painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.month_previous),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (state.canGoBack) 1f else 0.38f),
                )
            }
            Text(
                text = formatMonthTitle(state.month, locale),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onNextMonth, enabled = state.canGoForward) {
                Icon(
                    painterResource(R.drawable.ic_chevron_right),
                    contentDescription = stringResource(R.string.month_next),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (state.canGoForward) 1f else 0.38f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val dayFormat = DateTimeFormatter.ofPattern("d MMMM", locale)
        state.days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    Box(Modifier.weight(1f).height(44.dp)) {
                        if (day != null) DayCell(day, habitColor, dayFormat, onDayClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: CalendarDay, habitColor: Color, dayFormat: DateTimeFormatter, onDayClick: ((CalendarDay) -> Unit)?) {
    val date = day.date.format(dayFormat)
    val name = if (day.isToday) stringResource(R.string.calendar_day_today, date) else date
    val description = if (day.done) stringResource(R.string.calendar_day_done, name) else name
    val numberColor = when {
        day.done -> MaterialTheme.colorScheme.onSurface
        day.inRange && day.scheduled -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.outline
    }
    // Today: raised surface step plus a muted (outline) hairline, >= 3:1 (HabitPaletteContrastTest).
    val todayMarker = if (day.isToday) {
        val shape = RoundedCornerShape(8.dp)
        Modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(2.dp)
            .then(todayMarker)
            .then(if (onDayClick != null) Modifier.clickable { onDayClick(day) } else Modifier)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        // Done: number at the top, tick at the bottom so they do not overlap.
        Text(
            text = day.date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = numberColor,
            modifier = if (day.done) Modifier.align(Alignment.TopCenter) else Modifier,
        )
        if (day.done) {
            Icon(
                painterResource(R.drawable.ic_check), null,
                Modifier.size(24.dp).align(Alignment.BottomCenter), tint = habitColor,
            )
        }
    }
}

private fun previewState(current: Int, best: Int): HistoryUiState {
    val today = LocalDate.of(2026, 12, 1)
    val month = YearMonth.of(2026, 12)
    val done = (0L until current.toLong()).map { today.minusDays(it) }.toSet()
    return HistoryUiState(
        habit = HabitEntity(
            id = 1, name = "Read 20 pages", icon = "menu_book", color = HabitPalette.colors[2],
            freqType = FreqType.DAILY.dbValue, freqDays = 0, reminderTime = null, createdAt = 0L, updatedAt = 0L,
        ),
        streak = Streak(current, best),
        month = month,
        days = calendarDays(month, done, FreqType.DAILY, 0, LocalDate.of(2026, 10, 1), today),
        canGoBack = true,
        canGoForward = false,
    )
}

@Preview(name = "Dark 7", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, backgroundColor = 0xFF141415)
@Preview(name = "Light 7", showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun HistoryScreenPreview() {
    GrimTrackTheme { HistoryScreen(previewState(7, 12), false, {}, {}, {}, {}) }
}

@Preview(name = "Dark 0", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, backgroundColor = 0xFF141415)
@Preview(name = "Light 0", showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun HistoryScreenZeroPreview() {
    GrimTrackTheme { HistoryScreen(previewState(0, 4), false, {}, {}, {}, {}) }
}
