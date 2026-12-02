package com.rishi.habits.ui.today

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.test.core.app.ApplicationProvider
import com.rishi.habits.ui.theme.HabitPalette
import com.rishi.habits.ui.history.formatMonthShort
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.format.TextStyle
import kotlin.math.abs
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.test.espresso.Espresso
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.center
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.up
import androidx.compose.ui.test.down
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.logic.Completion
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.HeatCell
import com.rishi.habits.ui.theme.GrimTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class TodayScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 12, 1)

    private fun row(
        id: Long,
        name: String,
        done: Boolean,
        streak: Int = 0,
        cells: Int = 35,
        completion: Completion = Completion(0, 0),
    ) = TodayRow(
        HabitEntity(
            id = id,
            name = name,
            icon = "ic_walk",
            color = 0,
            freqType = FreqType.DAILY.dbValue,
            freqDays = 0,
            reminderTime = null,
            createdAt = 0L,
            updatedAt = 0L,
        ),
        done,
        streak,
        List(cells) { if (it in 1..15) HeatCell.DUE else if (it == 0) HeatCell.BEFORE else HeatCell.EMPTY },
        completion,
    )

    // Same locale source as the screen: the configuration's first locale.
    private fun mondayLetter(): String {
        val locale = ApplicationProvider.getApplicationContext<Context>().resources.configuration.locales[0]
        return DayOfWeek.MONDAY.getDisplayName(TextStyle.NARROW, locale)
    }

    private fun show(
        habits: List<TodayRow>,
        loading: Boolean = false,
        onAdd: () -> Unit = {},
        onOpenHabit: (Long) -> Unit = {},
        onToggle: (Long) -> Unit = {},
        onOpenSettings: () -> Unit = {},
        weekStart: DayOfWeek = DayOfWeek.MONDAY,
    ) {
        compose.setContent {
            GrimTrackTheme {
                TodayScreen(
                    TodayUiState(date, habits, loading), onToggle, onAdd, onOpenHabit,
                    onOpenSettings = onOpenSettings, weekStart = weekStart,
                )
            }
        }
    }

    @Test
    fun showsDateTitleAndHabitNames() {
        show(listOf(row(1, "Walk 30 min", false), row(2, "Stretch", true)))
        compose.onNodeWithText(formatTodayTitle(date, Locale.getDefault())).assertIsDisplayed()
        compose.onNodeWithText("Walk 30 min").assertIsDisplayed()
        compose.onNodeWithText("Stretch").assertIsDisplayed()
    }

    @Test
    fun tapDoneToggle_callsOnToggleWithHabitId() {
        var tapped: Long? = null
        show(listOf(row(1, "Walk 30 min", false), row(7, "Stretch", false)), onToggle = { tapped = it })
        compose.onNodeWithContentDescription("Mark done: Stretch").performClick()
        assertEquals(7L, tapped)
    }

    @Test
    fun doneHabit_toggleHasUndoContentDescription() {
        show(listOf(row(1, "Stretch", true)))
        compose.onNodeWithContentDescription("Undo done: Stretch").assertIsDisplayed()
    }

    @Test
    fun emptyList_showsNoHabitsYet() {
        show(emptyList())
        compose.onNodeWithText("No habits yet").assertIsDisplayed()
    }

    @Test
    fun dateTitle_isHeading() {
        show(emptyList())
        compose.onNode(isHeading()).assertTextEquals(formatTodayTitle(date, Locale.getDefault()))
    }

    @Test
    fun loading_doesNotShowNoHabitsYet() {
        show(emptyList(), loading = true)
        compose.onNodeWithText("No habits yet").assertDoesNotExist()
    }

    @Test
    fun menuAdd_callsOnAdd() {
        var adds = 0
        show(listOf(row(1, "Walk 30 min", false)), onAdd = { adds++ })
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Add habit").performClick()
        assertEquals(1, adds)
    }

    @Test
    fun overflow_opensMenu_withAddAndSettings() {
        show(listOf(row(1, "Walk 30 min", false)))
        compose.onNodeWithText("Settings").assertDoesNotExist()
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Add habit").assertIsDisplayed()
        compose.onNodeWithText("Settings").assertIsDisplayed()
    }

    @Test
    fun menuSettings_callsOnOpenSettings() {
        var opened = 0
        show(listOf(row(1, "Walk 30 min", false)), onOpenSettings = { opened++ })
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Settings").performClick()
        assertEquals(1, opened)
        // The menu closes after a pick.
        compose.onNodeWithText("Settings").assertDoesNotExist()
    }

    @Test
    fun lettersSundayFirst_whenWeekStartSunday() {
        show(listOf(row(1, "Walk", false)), weekStart = DayOfWeek.SUNDAY)
        val locale = ApplicationProvider.getApplicationContext<Context>().resources.configuration.locales[0]
        val letters = compose.onAllNodes(
            hasAnyAncestor(hasTestTag("heatmap")) and SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().drop(1).map { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
            results.single().layoutInput.text.text
        }
        assertEquals(com.rishi.habits.logic.weekDays(DayOfWeek.SUNDAY).map { it.getDisplayName(TextStyle.NARROW, locale) }, letters)
    }

    @Test
    fun tapRowName_callsOnOpenHabitWithId_toggleStillOnlyToggles() {
        var opened: Long? = null
        var toggled: Long? = null
        show(listOf(row(1, "Walk 30 min", false), row(7, "Stretch", false)),
            onOpenHabit = { opened = it }, onToggle = { toggled = it })
        compose.onNodeWithText("Stretch").performClick()
        assertEquals(7L, opened)
        assertEquals(null, toggled)
        opened = null
        compose.onNodeWithContentDescription("Mark done: Walk 30 min").performClick()
        assertEquals(1L, toggled)
        assertEquals(null, opened)
    }

    @Test
    fun emptyList_showsAddHabitButton() {
        var adds = 0
        show(emptyList(), onAdd = { adds++ })
        compose.onNodeWithText("Add habit").assertIsDisplayed().performClick()
        assertEquals(1, adds)
    }

    // M3.1 streak badge and heatmap.

    @Test
    fun streakBadge_showsFigureAndDescription() {
        show(listOf(row(1, "Walk", false, streak = 7)))
        compose.onNodeWithTag("streak_badge")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertContentDescriptionEquals("Current streak 7 days")
        badgeFigure().assertTextEquals("7")
    }

    // The figure text lives under the badge tag in the unmerged tree only; TalkBack reads the description alone.
    private fun badgeFigure() = compose.onNode(
        hasAnyAncestor(hasTestTag("streak_badge")) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
        useUnmergedTree = true,
    )

    @Test
    fun streakBadge_zero_showsZero() {
        show(listOf(row(1, "Walk", false, streak = 0)))
        compose.onNodeWithTag("streak_badge")
            .assertContentDescriptionEquals("Current streak 0 days")
        badgeFigure().assertTextEquals("0")
    }

    @Test
    fun streakBadge_aboveDoneButton() {
        show(listOf(row(1, "Walk", false, streak = 3)))
        val badge = compose.onNodeWithTag("streak_badge").getBoundsInRoot()
        val toggle = compose.onNodeWithContentDescription("Mark done: Walk").getBoundsInRoot()
        val half = compose.onRoot().getBoundsInRoot().right / 2
        assertTrue("badge bottom ${badge.bottom} > toggle top ${toggle.top}", badge.bottom <= toggle.top)
        assertTrue(badge.left >= half)
        assertTrue(toggle.left >= half)
    }

    @Test
    fun tapHeatmap_callsOnOpenHabitWithId() {
        var opened: Long? = null
        var toggled: Long? = null
        show(listOf(row(7, "Stretch", false)), onOpenHabit = { opened = it }, onToggle = { toggled = it })
        compose.onNodeWithTag("heatmap", useUnmergedTree = true).performClick()
        assertEquals(7L, opened)
        assertEquals(null, toggled)
    }

    // Fix 2: header letters and cells are cleared. The unmerged test tree still lists them,
    // so check the merged (TalkBack) tree: no letter node, and the card text is the name only.
    @Test
    fun heatmap_hiddenFromAccessibility() {
        show(listOf(row(1, "Walk", false, streak = 7)))
        compose.onNodeWithTag("heatmap", useUnmergedTree = true)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        compose.onAllNodesWithText(mondayLetter()).assertCountEquals(0)
        compose.onNodeWithText("Walk").assertTextEquals("Walk")
    }

    // Fix 1: card says the name only; the badge is its own TalkBack stop.
    @Test
    fun card_mergedNodeIsNameOnly_badgeIsOwnNode() {
        show(listOf(row(1, "Walk", false, streak = 7, completion = Completion(3, 5))))
        compose.onNodeWithText("Walk")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            .assertTextEquals("Walk")
        compose.onNodeWithTag("streak_badge")
            .assertContentDescriptionEquals("Current streak 7 days")
    }

    @Test
    fun heatmap_monthLabel_aboveLetters_leftAligned_sentenceCase() {
        show(listOf(row(1, "Walk", false)))
        val locale = ApplicationProvider.getApplicationContext<Context>().resources.configuration.locales[0]
        val text = formatMonthShort(YearMonth.from(date), locale)
        val label = compose.onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed().getBoundsInRoot()
        val map = compose.onNodeWithTag("heatmap", useUnmergedTree = true).getBoundsInRoot()
        val letter = compose.onAllNodesWithText(mondayLetter(), useUnmergedTree = true)[0].getBoundsInRoot()
        assertEquals(map.left.value, label.left.value, 0.5f)
        assertEquals(map.top.value, label.top.value, 0.5f)
        assertTrue("label ${label.bottom} above letters ${letter.top}", label.bottom <= letter.top)
        assertTrue("sentence case: $text", text != text.uppercase())
    }

    @Test
    fun heatmap_sixWeekMonth_taller() {
        show(listOf(row(1, "Walk", false, cells = 42), row(2, "Read", false, cells = 35)))
        val maps = compose.onAllNodesWithTag("heatmap", useUnmergedTree = true)
        val six = maps[0].getBoundsInRoot()
        val five = maps[1].getBoundsInRoot()
        val diff = (six.bottom - six.top) - (five.bottom - five.top)
        assertTrue("height diff $diff", (diff - 16.dp).value in -0.5f..0.5f)
    }

    // Completion ring: own TalkBack stop, between name and streak badge in layout order.
    @Test
    fun completionRing_showsPercentAndFraction_ownTalkBackStop() {
        show(listOf(row(1, "Walk", false, completion = Completion(3, 5))))
        compose.onNodeWithTag("completion_ring")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
            .assertContentDescriptionEquals("60 percent, 3 of 5 days")
        compose.onNodeWithText("60%", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("3/5", useUnmergedTree = true).assertIsDisplayed()
    }

    // Narrow card: the free space right of the heatmap is under 72dp, the ring must stay a circle.
    @Test
    fun completionRing_narrowWidth_staysSquare() {
        compose.setContent {
            GrimTrackTheme {
                Box(Modifier.width(240.dp)) {
                    TodayScreen(TodayUiState(date, listOf(row(1, "Walk", false, completion = Completion(3, 5))), false), {}, {}, {})
                }
            }
        }
        val ring = compose.onNodeWithTag("completion_ring").getBoundsInRoot()
        assertEquals(72f, (ring.right - ring.left).value, 0.5f)
        assertEquals(72f, (ring.bottom - ring.top).value, 0.5f)
    }

    // Owner Q1: nothing counts yet -> "0%" and "0/0", no arc (arc is checked in the pixel test).
    @Test
    fun completionRing_liveZero_showsZeroPercentZeroZero() {
        show(listOf(row(1, "Walk", false, completion = Completion(0, 0))))
        compose.onNodeWithText("0%", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("0/0", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("completion_ring").assertContentDescriptionEquals("0 percent, 0 of 0 days")
        compose.onAllNodesWithText("–", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun completionRing_rightOfHeatmap_leftOfToggle_centredOnHeatmap() {
        show(listOf(row(1, "Walk", false, streak = 3, completion = Completion(3, 5))))
        val ring = compose.onNodeWithTag("completion_ring").getBoundsInRoot()
        val heatmap = compose.onNodeWithTag("heatmap", useUnmergedTree = true).getBoundsInRoot()
        val toggle = compose.onNodeWithContentDescription("Mark done: Walk").getBoundsInRoot()
        val badge = compose.onNodeWithTag("streak_badge").getBoundsInRoot()
        assertEquals(72f, (ring.right - ring.left).value, 0.5f)
        assertEquals(72f, (ring.bottom - ring.top).value, 0.5f)
        assertTrue("ring ${ring.left} < heatmap right ${heatmap.right}", ring.left >= heatmap.right)
        assertTrue("ring right ${ring.right} > toggle left ${toggle.left}", ring.right <= toggle.left)
        assertTrue("ring right ${ring.right} > badge left ${badge.left}", ring.right <= badge.left)
        val ringMid = (ring.top + ring.bottom).value / 2
        val mapMid = (heatmap.top + heatmap.bottom).value / 2
        assertEquals(mapMid, ringMid, 1f)
    }

    // The ring (72dp) is shorter than the heatmap, so the card keeps the old height: 16dp under the heatmap.
    @Test
    fun card_heightUnchanged_byRing() {
        show(listOf(row(1, "Walk", false, cells = 28, completion = Completion(3, 5))))
        val card = compose.onNodeWithText("Walk").getBoundsInRoot()
        val heatmap = compose.onNodeWithTag("heatmap", useUnmergedTree = true).getBoundsInRoot()
        assertEquals(16f, (card.bottom - heatmap.bottom).value, 0.5f)
    }

    // The arc is drawn in the habit shade; with 0 done there is only the grey track.
    @Test
    fun completionRing_arcOnlyWhenDone() {
        var shade = Color.Unspecified
        compose.setContent {
            GrimTrackTheme {
                shade = HabitPalette.shade(0)
                val rows = listOf(
                    row(1, "Walk", false, completion = Completion(5, 5)),
                    row(2, "Read", false, completion = Completion(0, 0)),
                )
                TodayScreen(TodayUiState(date, rows, false), {}, {}, {})
            }
        }
        fun topOfRing(index: Int): Color {
            val image = compose.onAllNodesWithTag("completion_ring")[index].captureToImage().toPixelMap()
            val px = with(compose.density) { 1.dp.toPx() }
            // 12 o'clock, middle of the 6dp stroke (3dp from the edge).
            return image[image.width / 2, (3 * px).toInt()]
        }
        val full = topOfRing(0)
        val empty = topOfRing(1)
        val d = maxOf(abs(full.red - shade.red), abs(full.green - shade.green), abs(full.blue - shade.blue))
        assertTrue("arc $full vs shade $shade", d < 0.06f)
        val e = maxOf(abs(empty.red - shade.red), abs(empty.green - shade.green), abs(empty.blue - shade.blue))
        assertTrue("track should not be habit shade: $empty", e > 0.1f)
    }

    // Header letters must not clip at large font scales ("M", "W" are wider than the 12dp box).
    @Test
    fun heatmapLetters_fontScale150_notClipped() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.5f)) {
                GrimTrackTheme { TodayScreen(TodayUiState(date, listOf(row(1, "Walk", false)), false), {}, {}, {}) }
            }
        }
        val letters = compose.onAllNodes(
            hasAnyAncestor(hasTestTag("heatmap")) and SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertEquals(8, letters.size) // month label + 7 letters
        letters.forEach { node ->
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
            val layout = results.single()
            // Centred text wider than its box starts left of 0: that part is clipped.
            val left = layout.getLineLeft(0)
            val right = layout.getLineRight(0)
            assertTrue("${layout.layoutInput.text} line $left..$right, box ${layout.size.width}", left >= 0f && right <= layout.size.width)
        }
    }

    // Done toggle shows a tick, not the tally: the tick's left arm is ink, the tally would not be there.
    @Test
    fun doneToggle_showsTick() {
        var shade = Color.Unspecified
        compose.setContent {
            GrimTrackTheme {
                shade = HabitPalette.shade(0)
                TodayScreen(TodayUiState(date, listOf(row(1, "Walk", true)), false), {}, {}, {})
            }
        }
        val image = compose.onNodeWithContentDescription("Undo done: Walk").captureToImage().toPixelMap()
        val px = with(compose.density) { 1.dp.toPx() }
        // 48dp toggle, 24dp icon centred: tick left arm near icon (6, 13)dp, tally passes x=11.5 there.
        val leftArm = image[(18 * px).toInt(), (25 * px).toInt()]
        val diff = maxOf(abs(shade.red - leftArm.red), abs(shade.green - leftArm.green), abs(shade.blue - leftArm.blue))
        assertTrue("expected $shade at tick left arm, got $leftArm", diff < 0.06f)
    }

    // ---- M3.2: select, delete many, reorder ----

    private class Calls {
        val longPress = mutableListOf<Long>()
        val selectToggle = mutableListOf<Long>()
        var clear = 0
        var delete = 0
        val moves = mutableListOf<List<Long>>()
        val moveBy = mutableListOf<Pair<Long, Int>>()
        val opened = mutableListOf<Long>()
        val toggled = mutableListOf<Long>()
    }

    private fun showSel(habits: List<TodayRow>, calls: Calls, selected: Set<Long> = emptySet()) {
        compose.setContent {
            GrimTrackTheme {
                TodayScreen(
                    state = TodayUiState(date, habits, false, selected),
                    onToggle = { calls.toggled += it },
                    onAdd = {},
                    onOpenHabit = { calls.opened += it },
                    onLongPress = { calls.longPress += it },
                    onSelectToggle = { calls.selectToggle += it },
                    onClearSelection = { calls.clear++ },
                    onDeleteSelected = { calls.delete++ },
                    onMove = { calls.moves += it },
                    onMoveBy = { id, d -> calls.moveBy += id to d },
                )
            }
        }
    }

    private val three get() = listOf(row(1, "Walk", false), row(2, "Read", false), row(3, "Run", false))

    @Test
    fun longPressRelease_selects_doesNotOpenHistory() {
        val calls = Calls()
        showSel(three, calls)
        compose.onNodeWithText("Walk").performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals(listOf(1L), calls.longPress)
        assertTrue(calls.opened.isEmpty())
        assertTrue(calls.toggled.isEmpty())
    }

    @Test
    fun shortTap_notSelecting_stillOpensHistory() {
        val calls = Calls()
        showSel(three, calls)
        compose.onNodeWithText("Read").performClick()
        assertEquals(listOf(2L), calls.opened)
        assertTrue(calls.longPress.isEmpty())
    }

    @Test
    fun selecting_header_showsCountBinClose_noAdd() {
        showSel(three, Calls(), selected = setOf(1L, 2L))
        compose.onNodeWithText("2 selected").assertIsDisplayed()
        compose.onNodeWithContentDescription("Delete selected").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close selection").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("More options").assertCountEquals(0)
    }

    @Test
    fun selecting_tapCallsSelectToggle_notOpen() {
        val calls = Calls()
        showSel(three, calls, selected = setOf(1L))
        compose.onNodeWithText("Read").performClick()
        assertEquals(listOf(2L), calls.selectToggle)
        assertTrue(calls.opened.isEmpty())
    }

    @Test
    fun selecting_doneToggleDisabled() {
        val calls = Calls()
        showSel(three, calls, selected = setOf(1L))
        compose.onNodeWithContentDescription("Mark done: Read").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Mark done: Read").performClick()
        assertTrue(calls.toggled.isEmpty())
    }

    @Test
    fun selecting_selectedCardHasSelectedSemanticsAndTick() {
        showSel(three, Calls(), selected = setOf(1L))
        compose.onNodeWithText("Walk").assertIsSelected()
        compose.onNodeWithText("Read").assertIsNotSelected()
        compose.onAllNodesWithTag("selected_tick", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun selecting_back_callsClear() {
        val calls = Calls()
        showSel(three, calls, selected = setOf(1L))
        compose.waitForIdle()
        Espresso.pressBack()
        compose.waitForIdle()
        assertEquals(1, calls.clear)
    }

    @Test
    fun notSelecting_back_doesNotCallClear() {
        val calls = Calls()
        showSel(three, calls)
        compose.onNodeWithContentDescription("More options").assertIsDisplayed()
        assertEquals(0, calls.clear)
    }

    @Test
    fun close_callsClear() {
        val calls = Calls()
        showSel(three, calls, selected = setOf(1L))
        compose.onNodeWithContentDescription("Close selection").performClick()
        assertEquals(1, calls.clear)
    }

    @Test
    fun bin_showsConfirm_countAndHistoryText_confirmCallsDelete() {
        val calls = Calls()
        showSel(three, calls, selected = setOf(1L, 2L))
        compose.onNodeWithContentDescription("Delete selected").performClick()
        compose.onNodeWithText("Delete 2 habits?").assertIsDisplayed()
        compose.onNodeWithText("Their history is deleted too. This can't be undone").assertIsDisplayed()
        assertEquals(0, calls.delete)
        compose.onNodeWithText("Delete").performClick()
        assertEquals(1, calls.delete)
        compose.onNodeWithText("Delete 2 habits?").assertDoesNotExist()
    }

    @Test
    fun bin_oneSelected_singularTitle() {
        showSel(three, Calls(), selected = setOf(1L))
        compose.onNodeWithContentDescription("Delete selected").performClick()
        compose.onNodeWithText("Delete 1 habit?").assertIsDisplayed()
    }

    @Test
    fun confirmCancel_noDelete() {
        val calls = Calls()
        showSel(three, calls, selected = setOf(1L, 2L))
        compose.onNodeWithContentDescription("Delete selected").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0, calls.delete)
        compose.onNodeWithText("Delete 2 habits?").assertDoesNotExist()
    }

    // Long-press, wait for the timeout on the test clock, then move in steps: total = `heights` card heights.
    private fun dragCard(name: String, heights: Float, release: Boolean = true) {
        val node = compose.onNodeWithText(name)
        val height = node.getBoundsInRoot().let { it.bottom - it.top }
        val total = with(compose.density) { height.toPx() } * heights
        node.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(viewConfigurationLongPress() + 100)
        compose.onNodeWithText(name).performTouchInput { repeat(20) { moveBy(Offset(0f, total / 20)) } }
        compose.waitForIdle()
        if (release) compose.onNodeWithText(name).performTouchInput { up() }
        compose.waitForIdle()
    }

    private fun viewConfigurationLongPress(): Long = android.view.ViewConfiguration.getLongPressTimeout().toLong()

    @Test
    fun drag_down_callsOnMoveWithNewOrder() {
        val calls = Calls()
        showSel(three, calls)
        dragCard("Walk", 1.5f)
        assertEquals(listOf(listOf(2L, 1L, 3L)), calls.moves)
        assertTrue(calls.opened.isEmpty())
        assertTrue(calls.longPress.isEmpty())
    }

    @Test
    fun drag_up_callsOnMoveWithNewOrder() {
        val calls = Calls()
        showSel(three, calls)
        dragCard("Run", -1.5f)
        assertEquals(listOf(listOf(1L, 3L, 2L)), calls.moves)
    }

    @Test
    fun drag_whileSelecting_noMove() {
        val calls = Calls()
        showSel(three, calls, selected = setOf(2L))
        dragCard("Walk", 1.5f)
        assertTrue(calls.moves.isEmpty())
    }

    @Test
    fun longPressOnDoneButton_selectsCard_doesNotToggle() {
        val calls = Calls()
        showSel(three, calls)
        compose.onNodeWithContentDescription("Mark done: Walk").performTouchInput { longClick() }
        compose.waitForIdle()
        assertTrue(calls.toggled.isEmpty())
        assertEquals(listOf(1L), calls.longPress)
    }

    @Test
    fun tapOnDoneButton_stillToggles() {
        val calls = Calls()
        showSel(three, calls)
        compose.onNodeWithContentDescription("Mark done: Walk").performClick()
        assertEquals(listOf(1L), calls.toggled)
    }

    @Test
    fun listChangesMidDrag_release_noMove() {
        val calls = Calls()
        var habits by mutableStateOf(three)
        compose.setContent {
            GrimTrackTheme {
                TodayScreen(
                    state = TodayUiState(date, habits, false, emptySet()),
                    onToggle = {}, onAdd = {}, onOpenHabit = {},
                    onMove = { calls.moves += it },
                )
            }
        }
        val node = compose.onNodeWithText("Walk")
        val height = node.getBoundsInRoot().let { it.bottom - it.top }
        val total = with(compose.density) { height.toPx() } * 1.5f
        node.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(viewConfigurationLongPress() + 100)
        compose.onNodeWithText("Walk").performTouchInput { repeat(10) { moveBy(Offset(0f, total / 20)) } }
        compose.waitForIdle()
        habits = three + row(4, "Swim", false)
        compose.waitForIdle()
        compose.onNodeWithText("Walk").performTouchInput { repeat(10) { moveBy(Offset(0f, total / 20)) } }
        compose.waitForIdle()
        compose.onNodeWithText("Walk").performTouchInput { up() }
        compose.waitForIdle()
        assertTrue(calls.moves.isEmpty())
    }

    @Test
    fun rejectedDrop_listReturnsToStateOrder() {
        val calls = Calls()
        showSel(three, calls)
        dragCard("Walk", 1.5f)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertEquals(1, calls.moves.size)
        val walk = compose.onNodeWithText("Walk").getBoundsInRoot().top
        val read = compose.onNodeWithText("Read").getBoundsInRoot().top
        assertTrue("Walk should be back above Read", walk < read)
    }

    @Test
    fun deleteDialog_closesWhenSelectionEnds() {
        var selected by mutableStateOf(setOf(1L, 2L))
        compose.setContent {
            GrimTrackTheme {
                TodayScreen(
                    state = TodayUiState(date, three, false, selected),
                    onToggle = {}, onAdd = {}, onOpenHabit = {},
                )
            }
        }
        compose.onNodeWithContentDescription("Delete selected").performClick()
        compose.onNodeWithText("Delete 2 habits?").assertIsDisplayed()
        selected = emptySet()
        compose.waitForIdle()
        compose.onNodeWithText("Delete 0 habits?").assertDoesNotExist()
        compose.onNodeWithText("Delete 2 habits?").assertDoesNotExist()
        // Selecting again does not bring the old dialog back.
        selected = setOf(3L)
        compose.waitForIdle()
        compose.onNodeWithText("Delete 1 habit?").assertDoesNotExist()
    }

    @Test
    fun drag_heatmapRingBadgeStillShown() {
        val rows = three.map { it.copy(streak = 3, completion = Completion(3, 5)) }
        showSel(rows, Calls())
        val before = compose.onNodeWithText("Walk").getBoundsInRoot()
        val shift = with(compose.density) { before.bottom.toPx() - before.top.toPx() } * 1.5f
        dragCard("Walk", 1.5f, release = false)
        val card = compose.onNodeWithText("Walk")
        val after = card.getBoundsInRoot()
        val moved = with(compose.density) { (after.top - before.top).toPx() }
        assertEquals(shift, moved, with(compose.density) { 2.dp.toPx() })
        compose.onAllNodesWithTag("heatmap", useUnmergedTree = true)[0].assertIsDisplayed()
        compose.onAllNodesWithTag("completion_ring")[0].assertIsDisplayed()
        compose.onAllNodesWithTag("streak_badge")[0].assertIsDisplayed()
        compose.onNodeWithText("Walk").performTouchInput { up() }
    }

    @Test
    fun customActions_moveUpDownSelect() {
        val calls = Calls()
        showSel(three, calls)
        fun actions(name: String) = compose.onNodeWithText(name).fetchSemanticsNode()
            .config[SemanticsActions.CustomActions].associateBy { it.label }
        assertTrue("Move up" !in actions("Walk"))
        assertTrue("Move down" !in actions("Run"))
        val read = actions("Read")
        compose.runOnUiThread {
            read.getValue("Move up").action()
            read.getValue("Move down").action()
            read.getValue("Select").action()
        }
        assertEquals(listOf(2L to -1, 2L to 1), calls.moveBy)
        assertEquals(listOf(2L), calls.longPress)
    }

    @Test
    fun customActions_noneWhileSelecting() {
        showSel(three, Calls(), selected = setOf(1L))
        val config = compose.onNodeWithText("Read").fetchSemanticsNode().config
        assertTrue(SemanticsActions.CustomActions !in config)
    }
}
