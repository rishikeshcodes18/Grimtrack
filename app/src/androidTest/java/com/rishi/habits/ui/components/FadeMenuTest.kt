package com.rishi.habits.ui.components

import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rishi.habits.ui.theme.GrimTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FadeMenuTest {

    @get:Rule
    val compose = createComposeRule()

    private var open by mutableStateOf(false)
    private var picked = ""
    private var dismissed = 0

    private fun show(alignment: Alignment = Alignment.TopStart) {
        open = false
        compose.setContent {
            GrimTrackTheme {
                Box(Modifier.fillMaxSize(), contentAlignment = alignment) {
                    Box {
                        FadeMenu(expanded = open, onDismiss = { open = false; dismissed++ }) {
                            FadeMenuItem("One", onClick = { open = false; picked = "One" })
                            FadeMenuItem("Two", selected = true, onClick = { open = false; picked = "Two" })
                        }
                    }
                }
            }
        }
    }

    @Test
    fun closed_showsNothing() {
        show()
        compose.onNodeWithText("One").assertDoesNotExist()
    }

    @Test
    fun open_showsItems_andMarksSelected() {
        show()
        compose.runOnUiThread { open = true }
        compose.onNodeWithText("One").assertIsDisplayed()
        compose.onNodeWithText("Two").assertIsDisplayed().assertIsSelected()
    }

    @Test
    fun pick_callsOnClick_andCloses() {
        show()
        compose.runOnUiThread { open = true }
        compose.onNodeWithText("One").performClick()
        assertEquals("One", picked)
        compose.waitUntil(2_000) { compose.onAllNodesWithTextCount("One") == 0 }
    }

    @Test
    fun backPress_dismisses() {
        show()
        compose.runOnUiThread { open = true }
        compose.onNodeWithText("One").assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.waitUntil(2_000) { dismissed == 1 }
        compose.waitUntil(2_000) { compose.onAllNodesWithTextCount("One") == 0 }
    }

    @Test
    fun open_nearBottomEdge_stillFullyShown() {
        show(Alignment.BottomEnd)
        compose.runOnUiThread { open = true }
        compose.onNodeWithText("Two").assertIsDisplayed()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(text: String) =
        onAllNodes(androidx.compose.ui.test.hasText(text)).fetchSemanticsNodes().size
}
