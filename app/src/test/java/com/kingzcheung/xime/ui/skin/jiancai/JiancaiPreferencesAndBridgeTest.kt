package com.kingzcheung.xime.ui.skin.jiancai

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.keyboard.KeyboardCallbacks
import com.kingzcheung.xime.viewmodel.KeyboardUiState
import com.kingzcheung.xime.viewmodel.KeyboardViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class JiancaiPreferencesAndBridgeTest {
    @Test fun keyTypeFitsNormalCompactAndNarrowKeys() {
        assertEquals(22f, JiancaiKeyType.letterPx(22f, 37f, 59f, true), 0.01f)
        assertEquals(10.5f, JiancaiKeyType.hintPx(10.5f, 37f, 59f), 0.01f)
        for (w in listOf(12f, 24f, 37f)) for (h in listOf(23f, 37f, 59f)) {
            val main = JiancaiKeyType.letterPx(44f, w, h, true)
            val small = JiancaiKeyType.hintPx(21f, w, h)
            assertTrue(main < w && small * 2 < w)
            assertTrue(main + small * 2 <= h * 0.81f)
            assertTrue(JiancaiKeyType.letterPx(44f, w, h, false) >= main)
        }
    }

    private lateinit var context: Context

    @Test
    fun `search targets visible settings for each skin state`() {
        val active = jiancaiSearchIndex(true, reboundSupported = false)
        val native = jiancaiSearchIndex(false)
        val toggle = "简彩丨深 Amk 皮肤"
        assertTrue(native.any { it.title == toggle })
        val matches = com.kingzcheung.xime.ui.settings.searchSettings("简彩", active)
        assertEquals(toggle, matches.first().title)
        assertEquals(10, matches.size)
        assertTrue(matches.all { it.anchor == it.title })
        assertEquals(toggle, active.single { it.title == "玻璃效果" }.anchor)
        assertEquals("玻璃效果", native.single { it.title == "玻璃效果" }.anchor)
        assertEquals("图标设置", active.single { it.title == "图标设置" }.anchor)
        assertEquals(1, active.count { it.title == "点按弹出气泡" })
        assertFalse(native.any { it.title == "工具栏彩色图标" })
        val delete = com.kingzcheung.xime.ui.settings.searchSettings("退格直接删字", active).first()
        assertEquals(com.kingzcheung.xime.ui.settings.SettingsRoutes.Theme, delete.target)
        assertEquals("退格直接删编码/字（跳过联想）", delete.anchor)
        assertTrue(native.single { it.title == "退格直接删字" }.target.endsWith("page=gestures"))
    }

    @Test
    fun clipboardAppearanceIsScopedToSkin() {
        fun style() = JiancaiPreferences.read(context).clipboardStyle()
        assertEquals(ClipboardTheme.MIST, style().theme)
        assertEquals(ClipboardTheme.MIST, ClipboardTheme.from("unknown"))
        assertTrue(style().hatch)
        JiancaiPreferences.setClipboardHatch(context, false)
        for (theme in ClipboardTheme.entries) {
            JiancaiPreferences.setClipboardTheme(context, theme)
            assertEquals(ClipboardStyle(theme, false), style())
        }
        JiancaiPreferences.setSkinEnabled(context, false)
        assertEquals(ClipboardStyle(), style())
        JiancaiPreferences.setSkinEnabled(context, true)
        assertEquals(ClipboardStyle(ClipboardTheme.WARM, false), style())
    }

    @Test
    fun reboundMatchesRecordingAndSettlesOnce() {
        assertEquals(6, reboundDistancePx(1280))
        assertEquals(8, reboundDistancePx(3000))
        assertEquals(0f, reboundDrawOffset(6, 1f), 0f)
        val frames = (0..100).map { reboundDrawOffset(6, it / 100f) }
        assertTrue(frames.zipWithNext().all { (a, b) -> a >= b && b >= 0f })
        // 微信录屏 16..21 帧，间隔约 41ms。验证回落阶段可见按键不会再次下移超过 1px。
        val visible = listOf(1823, 1812, 1811, 1814, 1815, 1817).mapIndexed { i, top ->
            top + reboundDrawOffset(6, (160 + 41 * i).toFloat() / SHOW_SETTLE_MS)
        }
        assertTrue(visible.zipWithNext().all { (a, b) -> b - a <= 1f })
        assertEquals(1817f, visible.last(), .5f)
    }

    @Test
    fun bottomMarginOnlyAccountsForActualWindowOverhang() {
        assertEquals(8, measuredOverhang(2780, 2772, 8))
        assertEquals(0, measuredOverhang(2772, 2772, 8))
        assertEquals(0, measuredOverhang(2710, 2772, 8))
        assertEquals(0, measuredOverhang(2772, 1280, 8))
        assertEquals(0, measuredOverhang(2780, 2772, 0))
    }

    @Test
    fun reboundSkipsFloatingAndSpecialPanels() {
        val fixed = com.kingzcheung.xime.service.InputUIState()
        assertTrue(needsRebound(fixed))
        assertFalse(needsRebound(fixed.copy(isFloatingMode = true)))
        assertFalse(needsRebound(fixed.copy(voiceCollapsed = true)))
        assertFalse(needsRebound(fixed.copy(handwritingExpanded = true)))
        assertFalse(needsRebound(fixed.copy(showKeyboardResize = true)))
        assertTrue(needsRebound(fixed.copy(keyboardOpacity = 0.7f)))
    }

    @Test
    fun reboundIsIndependentAndSearchableOnlyWhenSupported() {
        JiancaiPreferences.setReboundEnabled(context, true)
        assertTrue(JiancaiPreferences.read(context).reboundEnabled)
        JiancaiPreferences.setReboundEnabled(context, false)
        assertFalse(JiancaiPreferences.read(context).reboundEnabled)
        assertTrue(JiancaiPreferences.isSkinEnabled(context))
        for (skin in listOf(true, false)) for (supported in listOf(true, false)) {
            assertEquals(skin && supported, jiancaiSearchIndex(skin, supported).any { it.title == "减轻键盘弹出回弹" })
        }
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        SettingsPreferences.getPrefsPublic(context).edit().clear().commit()
    }

    @Test
    fun `jiancai defaults and round trips persist independently`() {
        val initial = JiancaiPreferences.read(context)
        assertTrue(initial.enabled)
        assertTrue(initial.deleteSkipsAssociation)
        assertTrue(initial.showPressBubble)
        assertTrue(initial.showSwipeHints)
        assertTrue(initial.spaceLongPressVoice)
        assertTrue(initial.colorfulToolbar)
        assertTrue(initial.shiftCycleOnTap)
        assertTrue(initial.composingMorphLeftKeys)

        JiancaiPreferences.setSkinEnabled(context, false)
        JiancaiPreferences.setDeleteSkipsAssociation(context, false)
        JiancaiPreferences.setShowPressBubble(context, false)
        JiancaiPreferences.setShowSwipeHints(context, false)
        JiancaiPreferences.setSpaceLongPressVoice(context, false)
        JiancaiPreferences.setColorfulToolbar(context, false)
        JiancaiPreferences.setShiftCycleOnTap(context, false)
        JiancaiPreferences.setComposingMorphLeftKeys(context, false)

        val updated = JiancaiPreferences.read(context)
        assertFalse(updated.enabled)
        assertFalse(updated.deleteSkipsAssociation)
        assertFalse(updated.showPressBubble)
        assertFalse(updated.showSwipeHints)
        assertFalse(updated.spaceLongPressVoice)
        assertFalse(updated.colorfulToolbar)
        assertFalse(updated.shiftCycleOnTap)
        assertFalse(updated.composingMorphLeftKeys)
    }

    @Test
    fun `jiancai delete setting never mutates native SettingsPreferences`() {
        // Native default remains false even when Jiancai skin is enabled by default.
        assertTrue(JiancaiPreferences.isSkinEnabled(context))
        assertFalse(SettingsPreferences.isDeleteSkipsAssociation(context))
        assertTrue(JiancaiPreferences.effectiveDeleteSkipsAssociation(context))

        // Toggling Jiancai delete option only affects Jiancai mode.
        JiancaiPreferences.setDeleteSkipsAssociation(context, false)
        assertFalse(JiancaiPreferences.effectiveDeleteSkipsAssociation(context))
        assertFalse(SettingsPreferences.isDeleteSkipsAssociation(context))

        // Enabling native option takes effect only when Jiancai skin is disabled.
        SettingsPreferences.setDeleteSkipsAssociation(context, true)
        assertFalse(JiancaiPreferences.effectiveDeleteSkipsAssociation(context))
        JiancaiPreferences.setSkinEnabled(context, false)
        assertTrue(JiancaiPreferences.effectiveDeleteSkipsAssociation(context))
    }

    @Test
    fun `managed key filter isolates jiancai keys from native keys`() {
        assertTrue(JiancaiPreferences.isManagedKey(null))
        assertTrue(JiancaiPreferences.isManagedKey(JiancaiPreferences.KEY_SKIN_ENABLED))
        assertTrue(JiancaiPreferences.isManagedKey(JiancaiPreferences.KEY_COLORFUL_TOOLBAR))
        assertFalse(JiancaiPreferences.isManagedKey(SettingsPreferences.KEY_SHOW_PRESS_BUBBLE))
        assertFalse(JiancaiPreferences.isManagedKey(SettingsPreferences.KEY_ROUNDED_KEYBOARD_TOP))
    }

    @Test
    fun `voice hold state machine starts ends and cancels reliably`() {
        var uiState = KeyboardUiState(isVoiceMode = false, voiceSticky = false)
        var stickyToggles = 0
        var commitBeforeModeChange = 0
        var holdEnds = 0
        var holdCancels = 0
        val bridge = JiancaiActionBridge(
            viewModel = mock<KeyboardViewModel>(),
            callbacks = KeyboardCallbacks(
                onKeyPress = { _, _ -> },
                onCandidateSelect = {},
                onVoiceStickyToggle = { stickyToggles++ },
                onCommitCandidateBeforeModeChange = { commitBeforeModeChange++ },
                onVoiceHoldEnd = { holdEnds++ },
                onVoiceHoldCancel = { holdCancels++ },
            ),
            uiStateProvider = { uiState },
            onKeyPress = {},
            onOpenOverlay = {},
        )

        assertTrue(bridge.beginVoiceHold())
        assertTrue(bridge.voiceHoldActive)
        assertFalse(bridge.voiceHoldCancelArmed)
        assertEquals(1, stickyToggles)
        assertEquals(1, commitBeforeModeChange)

        bridge.updateVoiceHoldCancelArmed(true)
        assertTrue(bridge.voiceHoldCancelArmed)
        bridge.cancelVoiceHold()
        assertFalse(bridge.voiceHoldActive)
        assertFalse(bridge.voiceHoldCancelArmed)
        assertEquals(1, holdCancels)

        assertTrue(bridge.beginVoiceHold())
        bridge.endVoiceHold()
        assertFalse(bridge.voiceHoldActive)
        assertEquals(1, holdEnds)

        // When voice was already active before space hold, bridge does not claim new hold ownership.
        uiState = KeyboardUiState(isVoiceMode = true, voiceSticky = true)
        assertFalse(bridge.beginVoiceHold())
        assertFalse(bridge.voiceHoldActive)
    }

    @Test
    fun `voice motion smoothing is frame-rate independent and asymmetric`() {
        var at60 = 0f
        repeat(6) {
            at60 = smoothTowards(at60, 1f, 1f / 60f, attackRate = 20f, releaseRate = 8f)
        }
        var at120 = 0f
        repeat(12) {
            at120 = smoothTowards(at120, 1f, 1f / 120f, attackRate = 20f, releaseRate = 8f)
        }
        assertEquals(at60, at120, 0.001f)

        val attackStep = smoothTowards(0f, 1f, 1f / 60f, attackRate = 20f, releaseRate = 8f)
        val releaseStep = 1f - smoothTowards(1f, 0f, 1f / 60f, attackRate = 20f, releaseRate = 8f)
        assertTrue(attackStep > releaseStep)
    }

    @Test
    fun `voice spectrum mapping is symmetric and safe on empty input`() {
        assertEquals(0.42f, sampleSymmetricBand(FloatArray(0), 0, JIANCAI_VOICE_BAR_COUNT, 0.42f), 0.0001f)
        val spectrum = floatArrayOf(0.9f, 0.8f, 0.7f, 0.6f, 0.5f, 0.4f, 0.3f, 0.2f, 0.1f)
        val center = sampleSymmetricBand(spectrum, 5, JIANCAI_VOICE_BAR_COUNT, 0f)
        assertEquals(0.9f, center, 0.001f)
        for (i in 0 until JIANCAI_VOICE_BAR_COUNT / 2) {
            val left = sampleSymmetricBand(spectrum, i, JIANCAI_VOICE_BAR_COUNT, 0f)
            val right = sampleSymmetricBand(spectrum, JIANCAI_VOICE_BAR_COUNT - 1 - i, JIANCAI_VOICE_BAR_COUNT, 0f)
            assertEquals(left, right, 0.0001f)
        }
    }

    @Test
    fun `space tap is blocked on vertical swipe up or consumed system gesture`() {
        val slop = 30f
        assertTrue(shouldTapSpaceOnRelease(moved = false, dx = 4f, dy = -6f, slopPx = slop, consumed = false))
        assertFalse(shouldTapSpaceOnRelease(moved = true, dx = 2f, dy = -4f, slopPx = slop, consumed = false))
        assertFalse(shouldTapSpaceOnRelease(moved = false, dx = 2f, dy = -80f, slopPx = slop, consumed = false))
        assertFalse(shouldTapSpaceOnRelease(moved = false, dx = 35f, dy = 0f, slopPx = slop, consumed = false))
        assertFalse(shouldTapSpaceOnRelease(moved = false, dx = 0f, dy = 0f, slopPx = slop, consumed = true))
    }
}
