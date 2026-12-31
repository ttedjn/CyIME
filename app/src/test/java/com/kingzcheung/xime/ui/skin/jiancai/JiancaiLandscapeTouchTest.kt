package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.ui.keyboard.KeyboardCallbacks
import com.kingzcheung.xime.viewmodel.KeyboardUiState
import com.kingzcheung.xime.viewmodel.KeyboardViewModel
import com.kingzcheung.xime.viewmodel.ShiftMode
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w840dp-h400dp-land-mdpi")
class JiancaiLandscapeTouchTest {
    @get:Rule val rule = createComposeRule()

    @Test fun bothGsTypeOnceAndGapIsSilent() {
        val typed = mutableListOf<String>()
        val session = JiancaiSkinSession(
            KeyboardUiState(isFloatingMode = true),
            mock<KeyboardViewModel> { on { shiftMode } doReturn MutableStateFlow(ShiftMode.OFF) },
            KeyboardCallbacks(onKeyPress = { _, _ -> }, onCandidateSelect = {}),
            { typed.add(it) }, JiancaiPrefsState(showPressBubble = false),
        )
        val candidates = mutableStateOf(CandidateState())
        val split = mutableStateOf(true)
        rule.setContent {
            CompositionLocalProvider(LocalJiancaiThumbLayout provides split.value) {
                Box(Modifier.size(616.dp, 188.dp).testTag("letters")) {
                    JiancaiQwertyLayout(session, "回车", false, candidates, false, session.stableOnKeyPress)
                }
            }
        }
        fun tap(x: Float) {
            rule.onNodeWithTag("letters").performTouchInput { click(Offset(x.dp.toPx(), 71.dp.toPx())) }
            rule.waitForIdle()
        }
        tap(234f)
        assertEquals(listOf("g"), typed)
        tap(308f)
        assertEquals(listOf("g"), typed)
        tap(382f)
        assertEquals(listOf("g", "g"), typed)
        rule.runOnIdle { split.value = false }
        tap(308f)
        assertEquals(listOf("g", "g", "g"), typed)
    }
}
