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

class JiancaiCandidateAimTest {
    private val before = CandidateState(
        candidates = listOf("你挺则", "你听着", "你听这", "你挺这"),
        inputText = "nitingze", engineInput = "nitingze", isComposing = true, engineRevision = 10L,
    )
    private val after = before.copy(
        candidates = listOf("你听着", "你听这", "你听则", "你挺则"), engineRevision = 11L,
    )

    private fun aim(first: CandidateState = before, next: CandidateState = after, delay: Long = 450) =
        JiancaiCandidateAim().apply { shown(first, 0); shown(next, delay) }

    @Test fun protectOldTargetsOnlyWhileFingerIsInFlight() {
        val aim = aim()
        val pressed = aim.target(after, 0, 490)
        assertSame(before, pressed)
        assertEquals(3, pressed.updatedTapIndex(after, 0, false, 11L))
        assertEquals(0, aim.target(after, 1, 490).updatedTapIndex(after, 1, false, 11L))
        assertSame(after, aim.target(after, 0, 570))
        assertEquals("你听着", after.candidates.first())
    }

    @Test fun newKeysAndShortLivedResultsUseNewRanking() {
        assertSame(after, aim(before.copy(engineInput = "nitingz")).target(after, 0, 485))
        assertSame(after, aim(delay = 100).target(after, 0, 160))
    }

    @Test fun redrawDoesNotExtendProtection() {
        val aim = aim()
        aim.shown(after, 560)
        assertSame(after, aim.target(after, 0, 580))
    }

    @Test fun ambiguousGeometryPluginsAndPagesUseDisplayedFrame() {
        assertSame(after, aim(before.copy(candidates = listOf("你", "你挺则"))).target(after, 1, 485))
        assertSame(after, aim(before.copy(hasPrevPage = true)).target(after, 0, 485))
        assertSame(after, aim(before.copy(candidateActions = listOf(CandidateAction.plugin("你挺则")))).target(after, 0, 485))
    }

    @Test fun disappearedTargetCannotSelectNewOccupant() {
        val current = after.copy(candidates = listOf("你听着", "你听这"))
        val pressed = aim(next = current).target(current, 0, 485)
        assertSame(before, pressed)
        assertEquals(null, pressed.updatedTapIndex(current, 0, false, 11L))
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
        rule.onNodeWithText("两").assertIsDisplayed().performTouchInput { up() }
        rule.waitForIdle()
        rule.onNodeWithText("恋").assertIsDisplayed()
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
