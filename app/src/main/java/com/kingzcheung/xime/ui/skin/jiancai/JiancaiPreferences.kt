package com.kingzcheung.xime.ui.skin.jiancai

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.kingzcheung.xime.settings.SettingsPreferences

@Immutable
internal data class JiancaiPrefsState(
    val enabled: Boolean = true,
    val deleteSkipsAssociation: Boolean = true,
    val showPressBubble: Boolean = true,
    val showSwipeHints: Boolean = true,
    val spaceLongPressVoice: Boolean = true,
    val reboundEnabled: Boolean = defaultJiancaiRebound,
    val clipboardTheme: ClipboardTheme = ClipboardTheme.MIST,
    val clipboardHatch: Boolean = true,
    val colorfulToolbar: Boolean = true,
    val dualCandidateButtons: Boolean = true,
    val shiftCycleOnTap: Boolean = true,
    val composingMorphLeftKeys: Boolean = true,
)

/**
 * 简彩皮肤独立配置域：
 * 所有简彩专属开关均使用 `jiancai_*` 独立键名，与 CyIME 原生偏好完全隔离；
 * 开启简彩皮肤时由本配置接管皮肤相关外观与交互，关闭后 CyIME 原生设置原封不动生效。
 */
internal object JiancaiPreferences {
    const val KEY_SKIN_ENABLED = SettingsPreferences.KEY_JIANCAI_SKIN
    const val KEY_DELETE_SKIPS_ASSOCIATION = "jiancai_delete_skips_association"
    const val KEY_SHOW_PRESS_BUBBLE = "jiancai_show_press_bubble"
    const val KEY_SHOW_SWIPE_HINTS = "jiancai_show_swipe_hints"
    const val KEY_SPACE_LONG_PRESS_VOICE = "jiancai_space_long_press_voice"
    private const val KEY_REBOUND = "jiancai_show_rebound"
    private const val KEY_CLIPBOARD_THEME = "jiancai_clipboard_theme"
    private const val KEY_CLIPBOARD_HATCH = "jiancai_clipboard_hatch"
    private const val KEY_DUAL_CANDIDATE_BUTTONS = "jiancai_dual_candidate_buttons"
    const val KEY_COLORFUL_TOOLBAR = "jiancai_colorful_toolbar"
    const val KEY_SHIFT_CYCLE_ON_TAP = "jiancai_shift_cycle_on_tap"
    const val KEY_COMPOSING_MORPH_LEFT_KEYS = "jiancai_composing_morph_left_keys"

    private fun prefs(context: Context): SharedPreferences =
        SettingsPreferences.getPrefsPublic(context)

    fun isSkinEnabled(context: Context): Boolean =
        SettingsPreferences.isJiancaiSkinEnabled(context)

    fun setSkinEnabled(context: Context, enabled: Boolean) {
        SettingsPreferences.setJiancaiSkinEnabled(context, enabled)
    }

    fun isDeleteSkipsAssociation(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DELETE_SKIPS_ASSOCIATION, true)

    fun setDeleteSkipsAssociation(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DELETE_SKIPS_ASSOCIATION, enabled).apply()
    }

    fun isShowPressBubble(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_PRESS_BUBBLE, true)

    fun setShowPressBubble(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_PRESS_BUBBLE, enabled).apply()
    }

    fun isShowSwipeHints(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_SWIPE_HINTS, true)

    fun setShowSwipeHints(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_SWIPE_HINTS, enabled).apply()
    }

    fun isSpaceLongPressVoice(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SPACE_LONG_PRESS_VOICE, true)

    fun setSpaceLongPressVoice(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SPACE_LONG_PRESS_VOICE, enabled).apply()
    }

    fun isReboundEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_REBOUND, defaultJiancaiRebound)

    fun setReboundEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_REBOUND, enabled).apply()
    }

    fun setClipboardTheme(context: Context, theme: ClipboardTheme) {
        prefs(context).edit().putString(KEY_CLIPBOARD_THEME, theme.name).apply()
    }

    fun setClipboardHatch(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_CLIPBOARD_HATCH, enabled).apply()
    }

    fun dualCandidateButtons(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DUAL_CANDIDATE_BUTTONS, true)

    fun setDualCandidateButtons(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DUAL_CANDIDATE_BUTTONS, enabled).apply()
    }

    fun isColorfulToolbar(context: Context): Boolean =
        prefs(context).getBoolean(KEY_COLORFUL_TOOLBAR, true)

    fun setColorfulToolbar(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_COLORFUL_TOOLBAR, enabled).apply()
    }

    fun isShiftCycleOnTap(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHIFT_CYCLE_ON_TAP, true)

    fun setShiftCycleOnTap(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHIFT_CYCLE_ON_TAP, enabled).apply()
    }

    fun isComposingMorphLeftKeys(context: Context): Boolean =
        prefs(context).getBoolean(KEY_COMPOSING_MORPH_LEFT_KEYS, true)

    fun setComposingMorphLeftKeys(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_COMPOSING_MORPH_LEFT_KEYS, enabled).apply()
    }

    fun read(context: Context): JiancaiPrefsState = JiancaiPrefsState(
        enabled = isSkinEnabled(context),
        deleteSkipsAssociation = isDeleteSkipsAssociation(context),
        showPressBubble = isShowPressBubble(context),
        showSwipeHints = isShowSwipeHints(context),
        spaceLongPressVoice = isSpaceLongPressVoice(context),
        reboundEnabled = isReboundEnabled(context),
        clipboardTheme = ClipboardTheme.from(prefs(context).getString(KEY_CLIPBOARD_THEME, null)),
        clipboardHatch = prefs(context).getBoolean(KEY_CLIPBOARD_HATCH, true),
        colorfulToolbar = isColorfulToolbar(context),
        dualCandidateButtons = dualCandidateButtons(context),
        shiftCycleOnTap = isShiftCycleOnTap(context),
        composingMorphLeftKeys = isComposingMorphLeftKeys(context),
    )

    fun isManagedKey(key: String?): Boolean =
        key == null || key == KEY_SKIN_ENABLED || key.startsWith("jiancai_")

    /**
     * 仅在开启简彩皮肤时使用简彩独立配置的“退格跳过联想”，
     * 关闭简彩皮肤时完全回落到 CyIME 原生 `SettingsPreferences.isDeleteSkipsAssociation`。
     */
    fun effectiveDeleteSkipsAssociation(context: Context): Boolean =
        if (isSkinEnabled(context)) isDeleteSkipsAssociation(context)
        else SettingsPreferences.isDeleteSkipsAssociation(context)
}
