package com.kingzcheung.xime.ui.menubar

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.clipboard.ClipboardItem
import com.kingzcheung.xime.ui.keyboard.KeyboardPopupBack
import com.kingzcheung.xime.ui.keyboard.LocalClipboardFullscreen
import com.kingzcheung.xime.ui.keyboard.rememberClipboardFullscreen
import com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences
import com.kingzcheung.xime.ui.keyboard.LocalKeyboardInputPreferences
import com.kingzcheung.xime.ui.theme.KeyboardThemes
import com.kingzcheung.xime.ui.theme.XimeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 剪贴板面板点击分类标签、顶栏按钮与记录卡片时统一触发按键反馈（声音/振动）。 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w420dp-h800dp-hdpi")
class ClipboardFeedbackTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun readerKeepsLongTextIntact() {
        val text = "测".repeat(2047) + "😀" + "长文本\n".repeat(3000)
        val chunks = readerChunks(text)
        assertEquals(text, chunks.joinToString(""))
        org.junit.Assert.assertTrue(chunks.none { it.last().isHighSurrogate() })
    }

    @Test fun fullscreenRestoresWithButtonOrBackAndKeepsActionFeedback() {
        KeyboardThemes.initFromConfig(rule.activity)
        var feedbacks = 0
        var selectedText: String? = null
        val items = listOf(ClipboardItem(1L, "测试剪贴板反馈", timestamp = 1000L)) +
            (2L..60L).map { ClipboardItem(it, "剪贴板记录 $it", timestamp = 1000L - it) }
        rule.setContent {
            XimeTheme(darkTheme = false) {
                val full = rememberClipboardFullscreen(true, 1L)!!
                CompositionLocalProvider(LocalKeyboardInputPreferences provides KeyboardInputPreferences(),
                    LocalClipboardFullscreen provides full) {
                    Box(Modifier.width(360.dp).height(if (full.value) 720.dp else 300.dp)) {
                        ClipboardBoardView(
                            textItems = items,
                            images = emptyList(),
                            initialImages = false,
                            expanded = false,
                            pins = emptySet(),
                            photoAccess = false,
                            failure = null,
                            onBack = {},
                            onQuickSend = {},
                            onSelectText = { selectedText = it },
                            onSelectImage = {},
                            onSplit = { _, _ -> },
                            onAddQuick = {},
                            onPinsChange = {},
                            onRemove = {},
                            onPhotoAccess = {},
                            onPick = {},
                            onSystemPaste = {},
                            onShare = { _, _ -> },
                            onPullRemote = null,
                            onFeedback = { feedbacks++ },
                        )
                    }
                }
            }
        }
        fun boardHeight() = rule.onNodeWithTag("clipboard-records-region").fetchSemanticsNode().size.height
        fun visibleCards() = rule.onAllNodes(androidx.compose.ui.test.SemanticsMatcher("clipboard cards") { node ->
            node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag)
                ?.startsWith("clipboard-card:text:") == true
        }).fetchSemanticsNodes().size
        val normal = boardHeight()
        val normalCount = visibleCards()
        rule.onNodeWithTag("clipboard-fullscreen").performClick()
        org.junit.Assert.assertTrue(boardHeight() > normal)
        org.junit.Assert.assertTrue(visibleCards() > normalCount)
        rule.runOnIdle { org.junit.Assert.assertTrue(KeyboardPopupBack.dismissTop()) }
        assertEquals(normal, boardHeight())
        rule.onNodeWithTag("clipboard-fullscreen").performClick()
        rule.onNodeWithTag("clipboard-fullscreen").performClick()
        assertEquals(normal, boardHeight())
        assertEquals(3, feedbacks)
        feedbacks = 0
        rule.onNodeWithTag("clipboard-filter:TEXT").performClick()
        assertEquals(1, feedbacks)
        rule.onNodeWithTag("clipboard-card:text:1").performClick()
        assertEquals(2, feedbacks)
        assertEquals("测试剪贴板反馈", selectedText)
        rule.onNodeWithTag("clipboard-read:text:1").performClick()
        rule.onNodeWithTag("clipboard-reader").assertExists()
        rule.runOnIdle { org.junit.Assert.assertTrue(KeyboardPopupBack.dismissTop()) }
        rule.onNodeWithTag("clipboard-reader").assertDoesNotExist()
        selectedText = null
        rule.onNodeWithTag("clipboard-read:text:1").performClick()
        rule.onNodeWithTag("clipboard-reader-paste").performClick()
        assertEquals("测试剪贴板反馈", selectedText)
        rule.onNodeWithTag("clipboard-more").performClick()
        assertEquals(5, feedbacks)
    }
}
