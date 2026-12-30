package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.service.CandidateAction
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.service.updatedTapIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.robolectric.annotation.Config

class JiancaiCandidateOrderTest {
    private val before = CandidateState(
        candidates = listOf("连", "脸", "两", "练", "亮", "量", "恋", "联"),
        inputText = "lian", engineInput = "lian", isComposing = true, engineRevision = 10L,
    )
    private val after = before.copy(
        candidates = listOf("连", "脸", "恋", "联", "两", "练", "亮", "量"),
        engineRevision = 11L,
    )

    @Test fun lianKeepsSlotsAndSelectsNewEngineIndices() {
        val strip = after.keepJiancaiOrder(before)
        assertEquals(before.candidates, strip.candidates)
        assertEquals(listOf(0, 1, 4, 5, 6, 7, 2, 3), strip.candidateActions.map { it.engineIndex })
        assertEquals(11L, strip.engineRevision)
        assertEquals(strip, after.keepJiancaiOrder(strip))
    }

    @Test fun replaceOnlyMissingRowsAndKeepFilteredEngineMapping() {
        val strip = after.copy(candidates = listOf("练", "莲", "连", "脸"),
            candidateActions = listOf(1, 3, 5, 6).map { CandidateAction.engine(it) }).keepJiancaiOrder(before)
        assertEquals(listOf("连", "脸", "莲", "练"), strip.candidates)
        assertEquals(listOf(5, 6, 3, 1), strip.candidateActions.map { it.engineIndex })
    }

    @Test fun preservesCommentsAndAppendsNewResults() {
        val strip = after.copy(candidates = listOf("练", "连", "莲"), candidateComments = listOf("4", "2", "2"))
            .keepJiancaiOrder(before.copy(candidates = listOf("连", "练"), candidateComments = listOf("2", "4")))
        assertEquals(listOf("连", "练", "莲"), strip.candidates)
        assertEquals(listOf("2", "4", "2"), strip.candidateComments)
    }

    @Test fun newKeysPluginsAndOtherPagesBypassOrdering() {
        assertSame(after, after.keepJiancaiOrder(before.copy(engineInput = "lia")))
        assertSame(after, after.keepJiancaiOrder(before.copy(hasPrevPage = true)))
        assertSame(after, after.keepJiancaiOrder(before.copy(candidateActions = listOf(CandidateAction.plugin("连")))))
    }
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class JiancaiCandidateTouchTest {
    @get:Rule val rule = createComposeRule()

    private fun checkSwap(words: List<String>, expected: String?) {
        val state = mutableStateOf(CandidateState(candidates = listOf("两", "恋"),
            engineInput = "lian", inputText = "lian", isComposing = true, engineRevision = 10L))
        val bridge = mock<JiancaiActionBridge>()
        var selected: String? = null
        rule.setContent {
            Box(Modifier.size(300.dp, 48.dp)) {
                JiancaiCandidateBar(state, bridge, onCandidateSelect = { pressed, index ->
                    val current = state.value
                    selected = pressed.updatedTapIndex(current, index, false, 11L)?.let { current.candidates[it] }
                }, onAssociationSelect = {})
            }
        }
        rule.onNodeWithText("两").performTouchInput { down(center) }
        rule.runOnIdle { state.value = state.value.copy(candidates = words, engineRevision = 11L) }
        rule.waitForIdle()
        rule.onNodeWithText("恋").performTouchInput { up() }
        rule.runOnIdle { assertEquals(expected, selected) }
    }

    @Test fun tailUpdateKeepsScrolledCandidateVisible() {
        val words = (1..15).map { "候选$it" }
        val state = mutableStateOf(CandidateState(candidates = words,
            engineInput = "lian", inputText = "lian", isComposing = true))
        val bridge = mock<JiancaiActionBridge>()
        rule.setContent {
            Box(Modifier.size(300.dp, 48.dp)) {
                JiancaiCandidateBar(state, bridge, onCandidateSelect = { _, _ -> }, onAssociationSelect = {})
            }
        }
        rule.onNodeWithText("候选12").performScrollTo().assertIsDisplayed()
        rule.runOnIdle { state.value = state.value.copy(candidates = words + "莲") }
        rule.waitForIdle()
        rule.onNodeWithText("候选12").assertIsDisplayed()
    }

    @Test fun fingerFollowsWordAcrossSwap() = checkSwap(listOf("恋", "两"), "两")
    @Test fun missingWordNeverCommitsReplacement() = checkSwap(listOf("恋", "联"), null)
}
