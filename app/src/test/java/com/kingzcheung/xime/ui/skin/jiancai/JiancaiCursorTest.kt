package com.kingzcheung.xime.ui.skin.jiancai

import com.kingzcheung.xime.ui.keyboard.CursorStepAccumulator
import org.junit.Assert.*
import org.junit.Test

class JiancaiCursorTest {
    @Test fun preeditButtonsSendSignedSteps() {
        var caret = 6
        val positions = listOf(PREEDIT_LEFT, PREEDIT_LEFT, PREEDIT_RIGHT, PREEDIT_RIGHT, PREEDIT_RIGHT).map {
            assertTrue(it.startsWith("preedit_cursor:"))
            caret = (caret + it.substringAfter(':').toInt()).coerceIn(0, 6)
            caret
        }
        assertEquals(listOf(5, 4, 5, 6, 6), positions)
    }

    @Test fun horizontalDragAllowsDriftButNotCornerSwipes() {
        assertTrue(jiancaiHorizontal(-30f, 9f))
        assertTrue(jiancaiHorizontal(30f, -9f))
        assertFalse(jiancaiHorizontal(20f, 20f))
        assertFalse(jiancaiHorizontal(-5f, -32f))
        assertFalse(jiancaiHorizontal(0f, 0f))
    }

    @Test fun firstFrameAndReversalKeepSignedSteps() {
        val steps = CursorStepAccumulator(10f)
        assertEquals(-1, steps.startDrag(-21f, 20f))
        assertEquals(-2, steps.move(-19f))
        assertEquals(1, steps.move(10f))
        assertEquals(3, CursorStepAccumulator(10f).startDrag(41f, 20f))
    }
}
