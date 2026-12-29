package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.ui.keyboard.CursorGestureMode
import com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences
import com.kingzcheung.xime.ui.keyboard.keyboardSwipeCursor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class JiancaiLetterGestureTest {
    @get:Rule val rule = createComposeRule()
    private val emitted = mutableListOf<String>()
    private val steps = mutableListOf<Int>()

    private fun setKeyboard(mode: CursorGestureMode) {
        val prefs = KeyboardInputPreferences(cursorGesture = mode)
        val suppress = mutableStateOf(false)
        val move: (Int) -> Unit = { steps.add(it) }
        rule.setContent {
            Box(Modifier.size(300.dp, 72.dp).then(keyboardSwipeCursor(move, prefs, suppress))) {
                JiancaiKeyCap(
                    modifier = Modifier.size(42.dp, 72.dp).testTag("a")
                        .then(keyboardSwipeCursor(move, prefs, suppress, jiancaiLetter = true)),
                    centerLabel = "A", topHint = "^", bottomHint = "|", qwertyLetter = true,
                    onTap = { emitted += "a" }, onUp = { emitted += it }, onDown = { emitted += it },
                )
            }
        }
    }

    @Test fun swipeMovesAcrossKeysAndReversesWithoutTyping() {
        setKeyboard(CursorGestureMode.SPACE)
        rule.onNodeWithTag("a").performTouchInput {
            down(center)
            moveBy(Offset(21.dp.toPx(), 3.dp.toPx()))
            moveBy(Offset(50.dp.toPx(), 0f))
            moveBy(Offset(-55.dp.toPx(), 0f))
            up()
        }
        rule.waitForIdle()
        assertEquals(1, steps.first())
        assertTrue(steps.last() < 0)
        assertTrue(emitted.isEmpty())
    }

    @Test fun wholeKeyboardModeDoesNotCountFirstDragTwice() {
        setKeyboard(CursorGestureMode.KEYBOARD)
        rule.onNodeWithTag("a").performTouchInput {
            down(center)
            moveBy(Offset(-21.dp.toPx(), 0f))
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf(-1), steps)
        assertTrue(emitted.isEmpty())
    }

    @Test fun tapAndVerticalSwipesStillType() {
        setKeyboard(CursorGestureMode.SPACE)
        rule.onNodeWithTag("a").performTouchInput {
            down(center)
            up()
            down(center)
            moveBy(Offset(2.dp.toPx(), -34.dp.toPx()))
            up()
            down(center)
            moveBy(Offset(0f, 34.dp.toPx()))
            up()
        }
        rule.waitForIdle()
        assertTrue(steps.isEmpty())
        assertEquals(listOf("a", "^", "|"), emitted)
    }
}
