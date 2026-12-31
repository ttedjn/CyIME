package com.kingzcheung.xime.ui.keyboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.keyboard.ToolbarAction
import com.kingzcheung.xime.keyboard.ToolbarButton
import com.kingzcheung.xime.keyboard.ToolbarButtonItem
import com.kingzcheung.xime.speech.RecognitionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w800dp-h400dp-land-mdpi")
class FloatingToolbarMoveTest {
    @get:Rule val rule = createComposeRule()
    private var delta = Offset.Zero
    private var releases = 0
    private var clicks = 0
    private var sorts = 0

    private fun show(handle: Boolean = true, arranging: Boolean = false) {
        val actions = listOf(ToolbarButton.EDIT, ToolbarButton.EMOJI).map {
            ToolbarAction(ToolbarButtonItem.Builtin(it)) { clicks++ }
        }
        val colors = CandidateBarVisuals(Color.Black, Color.White, Color.Gray)
        rule.setContent {
            Box(Modifier.size(720.dp, 360.dp)) {
                FloatingKeyboardContainer(
                    isFloatingMode = true, scaleFactor = .5f, contentHeightDp = 180,
                    offsetX = 0, offsetY = 40, toolbarMoveHandle = handle,
                    onDrag = { x, y -> delta = Offset(x, y) }, onDragEnd = { releases++ },
                ) {
                    CompositionLocalProvider(LocalArrangingToolbar provides arranging) {
                        ReorderableToolbar(actions, Color.Blue, { sorts++ }, Modifier.fillMaxWidth()) {
                            ToolbarActionButton(it, colors, Color.White, 0f, RecognitionState.IDLE,
                                modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }

    @Test fun holdingEditPastReorderTimeoutStillMovesCard() {
        show()
        val handle = rule.onNodeWithTag("floating-toolbar-move")
        handle.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(TOOLBAR_REORDER_HOLD_MS + 100)
        rule.onNodeWithTag("toolbar-drag-outline").assertDoesNotExist()
        handle.performTouchInput {
            moveBy(Offset(60f, -30f))
            moveBy(Offset(40f, -20f))
            up()
        }
        rule.waitForIdle()
        assertTrue(delta.x > 0f && delta.y > 0f)
        assertEquals(1, releases)
        assertEquals(0, clicks)
        assertEquals(0, sorts)
    }

    @Test fun tapDoesNotOpenEditAndNeighbourStillClicks() {
        show()
        rule.onNodeWithTag("floating-toolbar-move").performTouchInput { click() }
        rule.onNodeWithTag("toolbar-visual:emoji", useUnmergedTree = true).performTouchInput { click() }
        rule.waitForIdle()
        assertEquals(1, clicks)
        assertEquals(0, releases)
    }

    @Test fun regularEditKeepsClick() {
        show(handle = false)
        rule.onNodeWithTag("floating-toolbar-move").assertDoesNotExist()
        rule.onNodeWithTag("toolbar-visual:edit", useUnmergedTree = true).performTouchInput { click() }
        rule.waitForIdle()
        assertEquals(1, clicks)
    }

    @Test fun arrangementModeKeepsControlOfSlots() {
        show(arranging = true)
        rule.onNodeWithTag("floating-toolbar-move").assertDoesNotExist()
    }
}
