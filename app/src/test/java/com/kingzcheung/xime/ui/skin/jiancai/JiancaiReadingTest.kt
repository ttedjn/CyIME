package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Color
import com.kingzcheung.xime.ui.keyboard.FloatingKeyboardContainer
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.service.KeyboardReadingLock
import com.kingzcheung.xime.ui.keyboard.KeyboardCallbacks
import com.kingzcheung.xime.ui.keyboard.LocalCorrectedCandidates
import com.kingzcheung.xime.viewmodel.KeyboardUiState
import com.kingzcheung.xime.viewmodel.KeyboardViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w840dp-h400dp-land-mdpi")
class JiancaiReadingTest {
    @get:Rule val rule = createComposeRule()

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun preeditFillsOnlyTheCornersItTouches() {
        val text = mutableStateOf("")
        val editing = mutableStateOf(false)
        lateinit var view: android.view.View
        rule.setContent {
            view = androidx.compose.ui.platform.LocalView.current
            Box(Modifier.size(720.dp, 360.dp).background(Color.White)) {
                FloatingKeyboardContainer(isFloatingMode = true, scaleFactor = .5f, contentHeightDp = 180,
                    offsetX = 0, offsetY = 40, toolbarMoveHandle = true, onDrag = { _, _ -> }, onDragEnd = {}) {
                    Box(Modifier.fillMaxSize().background(Color.Black)) {
                        JiancaiPreeditPopup(preedit = text.value, isEditing = editing.value, onClick = {})
                    }
                }
            }
        }
        fun checkCorners(left: Int, right: Int) {
            rule.waitForIdle()
            val bounds = rule.onNodeWithTag("floating-keyboard-card").fetchSemanticsNode().boundsInRoot
            rule.runOnIdle {
                val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
                view.draw(android.graphics.Canvas(bitmap))
                val y = bounds.top.toInt() + 1
                assertEquals(left, bitmap.getPixel(bounds.left.toInt() + 1, y))
                assertEquals(right, bitmap.getPixel(bounds.right.toInt() - 2, y))
            }
        }
        checkCorners(android.graphics.Color.WHITE, android.graphics.Color.WHITE)
        rule.runOnIdle { text.value = "gih" }
        checkCorners(android.graphics.Color.BLACK, android.graphics.Color.WHITE)
        rule.runOnIdle { editing.value = true }
        checkCorners(android.graphics.Color.BLACK, android.graphics.Color.BLACK)
        rule.runOnIdle { text.value = "" }
        checkCorners(android.graphics.Color.WHITE, android.graphics.Color.WHITE)
    }

    @Test fun onlyFiveShowsItsActualDirections() {
        val show = mutableStateOf(true)
        val session = JiancaiSkinSession(KeyboardUiState(), mock<KeyboardViewModel>(),
            KeyboardCallbacks(onKeyPress = { _, _ -> }, onCandidateSelect = {}), {})
        rule.setContent {
            CompositionLocalProvider(LocalJiancaiThumbLayout provides true) {
                Box(Modifier.size(616.dp, 188.dp)) {
                    JiancaiNumberLayout(session.currentUiState, session.callbacks, session.bridge, {},
                        prefs = JiancaiPrefsState(showSwipeHints = show.value))
                }
            }
        }
        val hints = listOf("⑤", "❺", "伍", "㊄")
        for (hint in hints) rule.onNodeWithText(hint, useUnmergedTree = true).assertExists()
        rule.onNodeWithText("④", useUnmergedTree = true).assertDoesNotExist()
        rule.runOnIdle { show.value = false }
        for (hint in hints) rule.onNodeWithText(hint, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText("5", useUnmergedTree = true).assertExists()
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w620dp-h320dp-land-xhdpi")
    fun correctedWordKeepsOriginalClickIndexAndReadingLockAllowsManualHide() {
        val lock = KeyboardReadingLock()
        lock.toggle()
        var picked = -1
        var hides = 0
        val session = JiancaiSkinSession(KeyboardUiState(), mock<KeyboardViewModel>(),
            KeyboardCallbacks(onKeyPress = { _, _ -> }, onCandidateSelect = {},
                readingLocked = { lock.active }, onHideKeyboard = { hides++ }), {})
        val state = mutableStateOf(com.kingzcheung.xime.service.CandidateState(
            candidates = listOf("你好", "你", "好"), isComposing = true))
        lateinit var view: android.view.View
        rule.setContent {
            view = androidx.compose.ui.platform.LocalView.current
            CompositionLocalProvider(LocalJiancaiThumbLayout provides true,
                LocalCorrectedCandidates provides mapOf("你好" to "ni hso=hao")) {
                Column(Modifier.size(616.dp, 240.dp)
                    .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(
                        androidx.compose.ui.graphics.Color(0xFF274976), androidx.compose.ui.graphics.Color(0xFFAA6E40))))
                    .background(JiancaiTokens.WindowBg.copy(alpha = .68f))) {
                    JiancaiCandidateBar(state, session.bridge, onToggleExpandCandidates = {},
                        onCandidateSelect = { picked = it }, onAssociationSelect = {})
                    JiancaiNumberLayout(session.currentUiState, session.callbacks, session.bridge, {})
                }
            }
        }
        rule.waitForIdle()
        System.getenv("CYIME_RENDER_OUT")?.takeIf { it.isNotBlank() }?.let { out ->
            rule.runOnIdle {
                val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
                view.draw(android.graphics.Canvas(bitmap))
                java.io.File(out, "jiancai-controls.png").outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
        rule.onNodeWithText("ni hao").performClick()
        assertEquals(0, picked)
        rule.runOnIdle { session.bridge.hideKeyboard(fromSwipe = true) }
        assertEquals(0, hides)
        rule.onNodeWithContentDescription("关闭输入法").performClick()
        assertEquals(1, hides)
    }

    @Test fun correctionVisibleOnlyForMatchingComposition() {
        val enabled = mutableStateOf(true)
        val composing = mutableStateOf(true)
        rule.setContent {
            CompositionLocalProvider(LocalCorrectedCandidates provides
                if (enabled.value) mapOf("你好" to "ni hso=hao") else emptyMap()) {
                JiancaiCandidateLabel("你好", true, FontFamily.Default, composing.value)
            }
        }
        rule.onNodeWithText("ni hao").assertExists()
        rule.runOnIdle { enabled.value = false }
        rule.onNodeWithText("ni hao").assertDoesNotExist()
        rule.runOnIdle { enabled.value = true; composing.value = false }
        rule.onNodeWithText("ni hao").assertDoesNotExist()
        rule.onNodeWithText("你好").assertExists()
    }

    @Test fun lockCanMoveFromSavedMenuToToolbarAndStayRemoved() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefs = com.kingzcheung.xime.settings.SettingsPreferences
        val id = com.kingzcheung.xime.keyboard.ToolbarButton.READING_LOCK.id
        prefs.setJiancaiSkinEnabled(context, true)
        prefs.setQuickActions(context, com.kingzcheung.xime.keyboard.QuickActionLayout(listOf("emoji"), listOf("settings", "arrange")))
        val menu = prefs.getMenuButtons(context)
        assertEquals(1, menu.count { it == id })
        prefs.setQuickActions(context, com.kingzcheung.xime.keyboard.QuickActionLayout(listOf(id, "emoji"), menu - id))
        assertEquals(id, prefs.getToolbarButtons(context).first())
        assertFalse(id in prefs.getMenuButtons(context))
        prefs.setQuickActions(context, com.kingzcheung.xime.keyboard.QuickActionLayout(listOf("emoji"), menu - id))
        assertFalse(id in prefs.getMenuButtons(context))
    }

    @Test fun readingLockRespectsDismissalFocusAndRepeatedHide() {
        val lock = KeyboardReadingLock()
        assertNull(lock.hidden())
        lock.toggle()
        val stale = lock.hidden()!!
        lock.release()
        lock.toggle()
        assertFalse(lock.shouldRestore(stale, true, 0))
        assertTrue(lock.shouldRestore(lock.hidden()!!, true, 1000))
        assertFalse(lock.shouldRestore(lock.hidden()!!, true, 1100))
        assertFalse(lock.active)
        lock.toggle()
        assertFalse(lock.shouldRestore(lock.hidden()!!, false, 2000))
        assertFalse(lock.active)
    }
}
