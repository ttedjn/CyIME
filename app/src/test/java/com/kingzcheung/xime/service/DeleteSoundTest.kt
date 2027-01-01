package com.kingzcheung.xime.service

import com.kingzcheung.xime.keyboard.DeleteRepeatSpeed
import com.kingzcheung.xime.keyboard.RepeatInput
import org.junit.Assert.*
import org.junit.Test

class DeleteSoundTest {
    private val hold = RepeatInput()
    private val sounds = mutableListOf<Int>()

    private fun tick(index: Int, accepted: Boolean = true) {
        hold.dispatch {
            hold.deferFeedback { sounds.add(index) }
            assertEquals(accepted, hold.acquire())
        }
    }

    @Test fun busyTicksCannotReplaceOrDuplicatePinyinFeedback() {
        tick(1)
        repeat(8) { tick(2, false) }
        assertTrue(sounds.isEmpty())
        assertTrue(hold.allowsDeletion(true))
        assertTrue(hold.allowsDeletion(true)) // 辅助码路径再次检查
        hold.completed()
        tick(3)
        assertFalse(hold.allowsDeletion(false)) // 不越过拼音边界
        hold.completed()
        assertEquals(listOf(1), sounds)
    }

    @Test fun documentStartWaitAndReleaseStaySilent() {
        tick(1)
        hold.completed() // WAIT
        tick(2)
        assertTrue(hold.allowsDeletion(false))
        hold.completed()
        tick(3)
        assertTrue(hold.allowsDeletion(false))
        hold.markHandled(false)
        hold.completed()
        tick(4)
        assertTrue(hold.allowsDeletion(false))
        hold.stop()
        hold.completed()
        assertEquals(listOf(2), sounds)
    }

    @Test fun localStrokeFilterDoesNotNeedTheEngineQueue() {
        hold.dispatch { hold.deferFeedback { sounds.add(1) } }
        hold.dispatch { hold.deferFeedback { sounds.add(2) }; hold.deferFeedback(null) }
        hold.dispatch { }
        assertEquals(listOf(1), sounds)
        assertNull(RepeatInput.current.get())
    }

    @Test fun everySpeedLeavesRoomForTheSecondAttack() {
        for (speed in DeleteRepeatSpeed.entries) {
            assertTrue(FeedbackManager.repeatSoundDue(1000, null, speed))
            val gap = maxOf(90L, speed.hapticGapMs)
            assertFalse(FeedbackManager.repeatSoundDue(1000 + gap - 1, 1000, speed))
            assertTrue(FeedbackManager.repeatSoundDue(1000 + gap, 1000, speed))
        }
    }

    @Test fun clearAndBackspaceUseDeleteSampleButPanelExitDoesNot() {
        for (key in listOf("delete", "backspace", "clear", "clear_all", "clear_composition")) {
            assertEquals("delete", KeyFeedbackType.fromKey(key).sound)
        }
        for (key in listOf("esc", "a", "5", "symbol")) assertEquals("standard", KeyFeedbackType.fromKey(key).sound)
        for (key in listOf("space", "enter")) assertEquals(key, KeyFeedbackType.fromKey(key).sound)
    }
}
