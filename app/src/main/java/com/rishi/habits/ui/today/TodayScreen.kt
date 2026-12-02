package com.rishi.habits.ui.today

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rishi.habits.R
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.logic.Completion
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.HeatCell
import com.rishi.habits.logic.StreakCalculator
import com.rishi.habits.logic.completion
import com.rishi.habits.logic.heatmap
import com.rishi.habits.logic.moved
import com.rishi.habits.logic.weekDays
import com.rishi.habits.logic.weekdayMask
import com.rishi.habits.ui.components.FireLayers
import com.rishi.habits.ui.components.HabitIcons
import com.rishi.habits.ui.components.PrimaryButton
import com.rishi.habits.ui.history.formatMonthShort
import com.rishi.habits.ui.theme.FireColors
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.theme.HabitPalette
import com.rishi.habits.ui.theme.HeatDueDark
import com.rishi.habits.ui.theme.HeatDueLight
import com.rishi.habits.ui.theme.LocalHaptics
import com.rishi.habits.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as DayNameStyle

private val ToggleEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun TodayScreen(
    state: TodayUiState,
    onToggle: (Long) -> Unit,
    onAdd: () -> Unit,
    onOpenHabit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (Long) -> Unit = {},
    onSelectToggle: (Long) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
    onMove: (List<Long>) -> Unit = {},
    onMoveBy: (Long, Int) -> Unit = { _, _ -> },
    onTitleLongPress: (() -> Unit)? = null,
    titleNote: String? = null,
    onOpenSettings: () -> Unit = {},
    weekStart: DayOfWeek = DayOfWeek.MONDAY,
) {
    val locale = LocalConfiguration.current.locales[0]
    val listState = rememberLazyListState()
    val drag = remember { DragState() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val haptics = LocalHaptics.current
    val slop = LocalViewConfiguration.current.touchSlop
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val selecting = state.selecting
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    // Read at gesture time, not a pointerInput key: selecting flips mid-gesture and must not restart it.
    val selectingNow by rememberUpdatedState(selecting)
    val currentOnMove by rememberUpdatedState(onMove)
    val stateIds = state.habits.map { it.habit.id }
    val latestIds by rememberUpdatedState(stateIds)

    BackHandler(enabled = selecting) { onClearSelection() }

    // While a card is dragged or settling, the screen shows the dragged order.
    val rows = drag.order?.let { order ->
        val byId = state.habits.associateBy { it.habit.id }
        order.mapNotNull { byId[it] }
    } ?: state.habits
    val shownIds = rows.map { it.habit.id }
    SideEffect { drag.shownIds = shownIds }
    // A new list under a finger cancels the drag. After a drop, the override ends once the list shows it.
    LaunchedEffect(stateIds) {
        if (drag.dragging) drag.reset()
        val order = drag.order
        if (order != null && !drag.dragging && (stateIds == order || stateIds.toSet() != order.toSet())) drag.order = null
    }
    // Near the top or bottom edge, scroll one step per frame while the finger stays there.
    LaunchedEffect(drag.dragging) {
        if (!drag.dragging) return@LaunchedEffect
        val edge = with(density) { 48.dp.toPx() }
        val maxStep = with(density) { 20.dp.toPx() }
        snapshotFlow {
            val info = listState.layoutInfo
            val top = drag.startTop + drag.finger
            val topGap = info.viewportStartOffset + edge - top
            val bottomGap = top + drag.cardSize - (info.viewportEndOffset - edge)
            when {
                topGap > 0 -> -maxStep * (topGap / edge).coerceAtMost(1f)
                bottomGap > 0 -> maxStep * (bottomGap / edge).coerceAtMost(1f)
                else -> 0f
            }
        }.collectLatest { delta ->
            while (delta != 0f) {
                withFrameNanos { }
                drag.scrolled += listState.scrollBy(delta)
                drag.update()
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selecting) {
                    IconButton(onClick = onClearSelection) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.selection_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = pluralStringResource(R.plurals.today_selected_count, state.selected.size, state.selected.size),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() },
                    )
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(
                            painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.selection_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    if (onTitleLongPress == null && titleNote == null) {
                        Text(
                            text = formatTodayTitle(state.date, locale),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { heading() },
                        )
                    } else {
                        // Debug admin hook only (null in release).
                        val longPressTitle by rememberUpdatedState(onTitleLongPress)
                        Column(
                            Modifier
                                .weight(1f)
                                .pointerInput(Unit) { detectTapGestures(onLongPress = { longPressTitle?.invoke() }) },
                        ) {
                            Text(
                                text = formatTodayTitle(state.date, locale),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.semantics { heading() },
                            )
                            if (titleNote != null) {
                                Text(
                                    text = titleNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                        }
                    }
                    Box {
                        var menuOpen by remember { mutableStateOf(false) }
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(
                                painterResource(R.drawable.ic_more_vert),
                                contentDescription = stringResource(R.string.menu_more),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        // Raised surface + hairline, no shadow.
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            shape = RoundedCornerShape(8.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.add_habit)) },
                                onClick = { menuOpen = false; onAdd() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_settings)) },
                                onClick = { menuOpen = false; onOpenSettings() },
                            )
                        }
                    }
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
        itemsIndexed(rows, key = { _, row -> row.habit.id }) { index, row ->
            val id = row.habit.id
            val lifted = drag.id == id
            // Long-press: select (or drag after moving). While selecting it only toggles the card.
            // Sits after the card's clickable (inner), so the release of a long press is consumed before the tap.
            val gesture = Modifier.pointerInput(id) {
                var lifting = false
                // A reset (new list mid-drag) bumps drag.generation: this gesture is then cancelled.
                var generation = 0
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }
                        lifting = !selectingNow && drag.id == null && info != null
                        if (selectingNow) currentOnLongPress(id)
                        else if (lifting) {
                            drag.start(id, info!!, with(density) { 8.dp.toPx() })
                            generation = drag.generation
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        if (lifting && generation == drag.generation) drag.onDrag(amount.getDistance(), amount.y)
                    },
                    onDragEnd = {
                        if (!lifting) return@detectDragGesturesAfterLongPress
                        lifting = false
                        if (generation != drag.generation) return@detectDragGesturesAfterLongPress
                        val finalOrder = drag.order
                        drag.dragging = false
                        if (finalOrder == null) {
                            val tap = drag.moved < slop
                            drag.reset()
                            if (tap) currentOnLongPress(id)
                        } else {
                            currentOnMove(finalOrder)
                            drag.settle = scope.launch {
                                animate(drag.offset, 0f, animationSpec = tween(180, easing = ToggleEasing)) { v, _ -> drag.offset = v }
                                drag.id = null
                                // The list never showed the drop (rejected or failed): back to the list's order.
                                if (drag.order != null && drag.order != latestIds) drag.order = null
                            }
                        }
                    },
                    onDragCancel = {
                        // The done button consumes the release of a long press: cancel without movement = select.
                        val tap = lifting && generation == drag.generation && drag.moved < slop && drag.order == null
                        if (lifting) drag.reset()
                        lifting = false
                        if (tap) currentOnLongPress(id)
                    },
                )
            }
            HabitRowCard(
                row = row,
                month = YearMonth.from(state.date),
                weekStart = weekStart,
                selecting = selecting,
                selected = id in state.selected,
                lifted = lifted,
                onToggle = {
                    // Light tick on done and on undo.
                    if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle(id)
                },
                onOpen = { onOpenHabit(id) },
                onSelectToggle = { onSelectToggle(id) },
                gesture = gesture,
                onMoveUp = if (index > 0) ({ onMoveBy(id, -1) }) else null,
                onMoveDown = if (index < rows.lastIndex) ({ onMoveBy(id, 1) }) else null,
                onSelect = { onLongPress(id) },
                modifier = Modifier
                    .zIndex(if (lifted) 1f else 0f)
                    .animateItem(
                        fadeInSpec = null,
                        fadeOutSpec = null,
                        // The lifted card follows the finger; the others slide.
                        placementSpec = if (lifted) null else tween(180, easing = ToggleEasing),
                    )
                    .graphicsLayer { translationY = if (lifted) drag.offset else 0f },
            )
        }
    }

    // Selection ended (back, close, last card unselected): the dialog goes with it.
    LaunchedEffect(selecting) { if (!selecting) confirmDelete = false }
    if (confirmDelete && selecting) {
        val count = state.selected.size
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(16.dp),
            title = { Text(pluralStringResource(R.plurals.delete_many_title, count, count)) },
            text = { Text(pluralStringResource(R.plurals.delete_many_text, count)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDeleteSelected() }) {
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

// Drag of one card. The lifted card keeps its layout slot of the new order; offset = how far it
// sits from that slot. Slots are one card height + gap apart (all cards share a height).
private class DragState {
    var id by mutableStateOf<Long?>(null)
    var order by mutableStateOf<List<Long>?>(null)
    var dragging by mutableStateOf(false)
    // Bumped by start and reset: a gesture holding an older value is cancelled.
    var generation = 0
        private set
    var offset by mutableFloatStateOf(0f)
    var shownIds: List<Long> = emptyList()
    var finger by mutableFloatStateOf(0f)
    var scrolled = 0f
    var moved = 0f
    var startTop = 0f
    var cardSize = 0f
    var settle: Job? = null
    private var pitch = 1f
    private var origIndex = 0
    private var origOrder: List<Long> = emptyList()

    fun start(id: Long, info: LazyListItemInfo, gapPx: Float) {
        settle?.cancel()
        generation++
        origOrder = shownIds
        origIndex = origOrder.indexOf(id)
        startTop = info.offset.toFloat()
        cardSize = info.size.toFloat()
        pitch = cardSize + gapPx
        finger = 0f; scrolled = 0f; moved = 0f; offset = 0f
        order = null
        this.id = id
        dragging = true
    }

    fun onDrag(distance: Float, dy: Float) {
        finger += dy
        moved += distance
        update()
    }

    // A swap happens when the card has moved one slot, i.e. its centre passes the neighbour's centre.
    fun update() {
        val shift = finger + scrolled
        val target = (origIndex + (shift / pitch).toInt()).coerceIn(0, origOrder.lastIndex)
        order = if (target == origIndex) null else origOrder.moved(origIndex, target)
        offset = shift - (target - origIndex) * pitch
    }

    fun reset() {
        settle?.cancel()
        generation++
        dragging = false
        id = null
        order = null
        offset = 0f
    }
}

// Card: header (icon, name) and heatmap on the left; streak badge above the done toggle on the right.
// The heatmap has no click of its own, so a tap on it opens History like the rest of the card.
// Selected or lifted: raised surface + hairline. While selecting a tap selects; the done button is off.
@Composable
private fun HabitRowCard(
    row: TodayRow,
    month: YearMonth,
    weekStart: DayOfWeek,
    selecting: Boolean,
    selected: Boolean,
    lifted: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onSelectToggle: () -> Unit,
    gesture: Modifier,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val habitColor = HabitPalette.shade(row.habit.color)
    val raised = selected || lifted
    val spec = tween<Color>(durationMillis = 150, easing = ToggleEasing)
    val surface by animateColorAsState(
        if (raised) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface, spec, label = "surface",
    )
    val hairline by animateColorAsState(
        if (raised) MaterialTheme.colorScheme.outlineVariant else Color.Transparent, spec, label = "hairline",
    )
    val moveUp = stringResource(R.string.action_move_up)
    val moveDown = stringResource(R.string.action_move_down)
    val select = stringResource(R.string.action_select)
    val clickLabel = stringResource(
        when {
            !selecting -> R.string.history_open
            selected -> R.string.action_deselect
            else -> R.string.action_select
        },
    )
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(surface)
            .border(1.dp, hairline, shape)
            .semantics {
                if (selecting) {
                    this.selected = selected
                } else {
                    // Dragging is not usable with TalkBack: the same moves as actions.
                    customActions = listOfNotNull(
                        onMoveUp?.let { go -> CustomAccessibilityAction(moveUp) { go(); true } },
                        onMoveDown?.let { go -> CustomAccessibilityAction(moveDown) { go(); true } },
                        CustomAccessibilityAction(select) { onSelect(); true },
                    )
                }
            }
            .clickable(onClickLabel = clickLabel, onClick = if (selecting) onSelectToggle else onOpen)
            .then(gesture)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f).padding(top = 12.dp)) {
            Row(Modifier.height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                // Same 24dp box every row; unknown icon key leaves it empty.
                Box(Modifier.size(24.dp)) {
                    if (selected) {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.semantics { testTag = "selected_tick" },
                        )
                    } else {
                        HabitIcons.forKey(row.habit.icon)?.let {
                            Icon(painterResource(it.drawable), contentDescription = null, tint = habitColor)
                        }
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
                Heatmap(row.heatmap, month, habitColor, weekStart, Modifier.padding(start = 12.dp))
                // Ring centred in the free space right of the heatmap, vertically on it.
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    CompletionRing(row.completion, habitColor)
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            StreakBadge(row.streak, Modifier.padding(end = 12.dp, top = 8.dp))
            DoneToggle(done = row.done, name = row.habit.name, color = habitColor, enabled = !selecting, onToggle = onToggle)
        }
    }
}

// Current month, weeks start on weekStart, month label then letter row on top. Hidden from TalkBack: History has the readable calendar.
@Composable
private fun Heatmap(
    cells: List<HeatCell>,
    month: YearMonth,
    doneColor: Color,
    weekStart: DayOfWeek,
    modifier: Modifier = Modifier,
) {
    val dueColor = if (LocalIsDarkTheme.current) HeatDueDark else HeatDueLight
    val muted = MaterialTheme.colorScheme.outline
    val locale = LocalConfiguration.current.locales[0]
    val shape = RoundedCornerShape(4.dp)
    Column(
        modifier = modifier.clearAndSetSemantics { testTag = "heatmap" },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = formatMonthShort(month, locale),
            style = MaterialTheme.typography.bodySmall,
            color = muted,
            maxLines = 1,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            weekDays(weekStart).forEach { day ->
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
                            HeatCell.BEFORE -> box.drawBehind { drawCircle(dueColor, radius = 2.dp.toPx()) }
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
private fun StreakBadge(streak: Int, modifier: Modifier = Modifier) {
    val dark = LocalIsDarkTheme.current
    val live = streak > 0
    val muted = MaterialTheme.colorScheme.outline
    val description = pluralStringResource(R.plurals.today_streak_days, streak, streak)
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
private fun DoneToggle(done: Boolean, name: String, color: Color, enabled: Boolean, onToggle: () -> Unit) {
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
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            // Empty onLongClick: a long press released here is not a tap (it selects the card instead).
            .combinedClickable(enabled = enabled, role = Role.Checkbox, onClick = onToggle, onLongClick = {})
            .semantics {
                contentDescription = description
                toggleableState = ToggleableState(done)
            },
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
        streak = StreakCalculator.calculate(freqType, habit.freqDays, doneDates, previewDay).current,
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

@Preview(name = "Selecting dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, backgroundColor = 0xFF141415)
@Preview(name = "Selecting light", showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun TodayScreenSelectingPreview() {
    GrimTrackTheme {
        TodayScreen(previewState.copy(selected = setOf(1L, 3L)), onToggle = {}, onAdd = {}, onOpenHabit = {})
    }
}
