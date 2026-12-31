package com.kingzcheung.xime.ui.skin.jiancai

import org.junit.Assert.*
import org.junit.Test

class JiancaiLandscapeTest {
    @Test fun fiveLettersPerHandRepeatOnlyG() {
        val row = "asdfghjkl".toList()
        val split = jiancaiThumbHomeRow(row)
        assertEquals("asdfgghjkl", split.joinToString(""))
        assertEquals("asdfghjkl", row.joinToString(""))
    }

    @Test fun automaticWidthLeavesTravelAndHonoursManualSizing() {
        assertEquals(616, jiancaiThumbWidth(856, 448, 0))
        assertEquals(448, jiancaiThumbWidth(856, 448, 448))
        assertEquals(640, jiancaiThumbWidth(1250, 500, 0))
        assertEquals(750, jiancaiThumbWidth(1250, 750, 0))
    }

    @Test fun gapsKeepEqualLetterPitchAndShrinkOnNarrowCards() {
        assertNull(jiancaiThumbRows(359f))
        for (width in listOf(360f, 440f, 510f, 608f)) {
            val rows = requireNotNull(jiancaiThumbRows(width))
            assertTrue(rows.middleGap > 0f)
            assertEquals(rows.gap, rows.middleGap + rows.indent * 2, .001f)
            assertTrue(width / (10f + rows.gap) >= 32f)
        }
        assertEquals(3.5f, jiancaiThumbRows(608f)!!.gap, .001f)
    }
}
