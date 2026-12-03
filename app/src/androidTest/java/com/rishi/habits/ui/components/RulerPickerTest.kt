package com.rishi.habits.ui.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.ui.theme.GrimTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RulerPickerTest {

    @get:Rule
    val compose = createComposeRule()

    private val picked = mutableListOf<Int>()
    private lateinit var selected: MutableState<Int>

    private fun show(initial: Int) {
        selected = mutableStateOf(initial)
        compose.setContent {
            GrimTrackTheme {
                RulerPicker(
                    values = (0..23).toList(),
                    selected = selected.value,
                    label = { "%02d".format(it) },
                    onSelect = { picked += it; selected.value = it },
                    contentDescription = "Hour",
                    modifier = Modifier.width(320.dp),
                )
            }
        }
    }

    private fun strip() = compose.onNodeWithContentDescription("Hour")

    private fun state(value: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)

    // The state description is read from the scroll position, so it is the number under the centre line.
    private fun assertCentre(label: String) {
        compose.waitForIdle()
        strip().assert(state(label))
    }

    @Test
    fun showsSelectedInCentre() {
        show(20)
        assertCentre("20")
        assertEquals(emptyList<Int>(), picked)
    }

    @Test
    fun swipeLeft_selectsLaterValue_onceAfterSettle() {
        show(8)
        strip().performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(-16.dp.toPx(), 0f), 40) }
            // Hold before lifting: no fling.
            repeat(5) { moveBy(Offset.Zero, 40) }
            up()
        }
        compose.waitForIdle()
        assertEquals(1, picked.size)
        assertTrue("picked ${picked[0]}", picked[0] in 9..12)
        assertCentre("%02d".format(picked[0]))
    }

    @Test
    fun setProgress_semantics_selectsValue() {
        show(8)
        strip().performSemanticsAction(SemanticsActions.SetProgress) { it(15f) }
        compose.waitForIdle()
        assertEquals(listOf(15), picked)
        assertCentre("15")
    }

    @Test
    fun spokenValue_isTheStateDescription_labelsUnchanged() {
        compose.setContent {
            GrimTrackTheme {
                RulerPicker((0..23).toList(), 8, { "%02d".format(it) }, {}, "Hour", spokenValue = { "$it hours" })
            }
        }
        assertCentre("8 hours")
    }

    @Test
    fun externalSelectedChange_scrolls_withoutCallback() {
        show(8)
        compose.runOnIdle { selected.value = 23 }
        assertCentre("23")
        compose.runOnIdle { selected.value = 0 }
        assertCentre("00")
        assertEquals(emptyList<Int>(), picked)
    }
}
