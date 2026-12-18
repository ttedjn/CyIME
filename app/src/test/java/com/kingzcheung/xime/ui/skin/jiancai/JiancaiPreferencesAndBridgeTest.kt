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
    private lateinit var context: Context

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

        JiancaiPreferences.setSkinEnabled(context, false)
        JiancaiPreferences.setDeleteSkipsAssociation(context, false)
        JiancaiPreferences.setShowPressBubble(context, false)
        JiancaiPreferences.setShowSwipeHints(context, false)
        JiancaiPreferences.setSpaceLongPressVoice(context, false)
        JiancaiPreferences.setColorfulToolbar(context, false)

        val updated = JiancaiPreferences.read(context)
        assertFalse(updated.enabled)
        assertFalse(updated.deleteSkipsAssociation)
        assertFalse(updated.showPressBubble)
        assertFalse(updated.showSwipeHints)
        assertFalse(updated.spaceLongPressVoice)
        assertFalse(updated.colorfulToolbar)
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
}
