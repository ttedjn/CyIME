package com.kingzcheung.xime.ui.skin.jiancai

import android.content.Context
import android.content.SharedPreferences
import com.kingzcheung.xime.model.DefaultModelInstaller
import com.kingzcheung.xime.model.SetupGuide
import com.kingzcheung.xime.rime.RimeConfigHelper
import com.kingzcheung.xime.settings.KeysConfigHelper
import com.kingzcheung.xime.settings.QwertySwipeSymbols
import com.kingzcheung.xime.settings.SchemaManager
import com.kingzcheung.xime.settings.SpellingPatches
import com.kingzcheung.xime.settings.SettingsPreferences

/** 首次设置时明确选择才写入。只列可移植的界面、输入和功能偏好，不复制备份文件。 */
internal object JiancaiTemplate {
    private const val APPLIED = "jiancai_template_applied_v1"

    fun isApplied(context: Context) = SettingsPreferences.getPrefsPublic(context).getBoolean(APPLIED, false)

    private const val PLUGINS_PENDING = "jiancai_template_plugins_pending"
    fun needsPlugins(context: Context) = SettingsPreferences.getPrefsPublic(context).getBoolean(PLUGINS_PENDING, false)

    private const val PENDING = "jiancai_template_prepare_rime"
    internal val models = setOf(
        "ochwpro", "handwriting-rare", "t9-ngram-small",
        "paraformer-zh-en-int8", "sensevoice-multilingual-int8", "xasr-zh-en-punct-int8",
        "ocr-engine", "ocr-ppocr-v5", "translate-zh-en", "translate-en-zh",
    )

    fun needsPreparation(context: Context) = SettingsPreferences.getPrefsPublic(context).getBoolean(PENDING, false)

    // 只在原生首次复制和准备完成后改方案，避免和解包争写。失败保留标记，向导可以重试。
    suspend fun finishPreparation(context: Context) {
        if (!needsPreparation(context)) return
        val schemes = listOf("rime_ice", "t9_pinyin")
        SchemaManager.setEnabledSchemas(context, schemes)
        SettingsPreferences.setCurrentSchema(context, schemes.first())
        SpellingPatches.apply(context)
        check(RimeConfigHelper.redeploy(context))
        check(SchemaManager.getEnabledSchemas(context).containsAll(schemes))
        check(SettingsPreferences.getPrefsPublic(context).edit().remove(PENDING).commit())
    }

    suspend fun apply(context: Context): List<String> {
        if (!isApplied(context)) {
            writeKeyboard(context)
            KeysConfigHelper.loadConfig(context)
            // 听写沿用自动调度，模型未齐时仍能使用已就绪的引擎。
            DefaultModelInstaller.requestGuided(context, models, allowMetered = false)
            SetupGuide.markShown(context)
            check(SettingsPreferences.getPrefsPublic(context).edit()
                .putBoolean(APPLIED, true).putBoolean(PENDING, true).putBoolean(PLUGINS_PENDING, true).commit())
        }
        val pending = JiancaiTemplatePlugins.prepare(context)
        if (pending.isEmpty()) SettingsPreferences.getPrefsPublic(context).edit().remove(PLUGINS_PENDING).apply()
        return pending
    }

    internal fun writeKeyboard(context: Context) {
        check(context.getSharedPreferences("clipboard_board", Context.MODE_PRIVATE).edit().apply {
            putInt("jiancai_reader_size", 20)
            putBoolean("list_layout", false)
            putFloat("panel_pull_share", 0.60591966f)
        }.commit())
        // 屏宽分桶由当前设备生成，竖屏铺满可用宽度，横屏位置由悬浮容器约束。
        SettingsPreferences.setFixedHorizontalGeometry(context, 0, 0, landscape = false)
        SettingsPreferences.setFixedHorizontalGeometry(context, 0, 0, landscape = true)
        SettingsPreferences.setKeyboardHeightDp(context, 295)
        SettingsPreferences.setCurrentSchema(context, "rime_ice")
        check(SettingsPreferences.getPrefsPublic(context).edit().apply {
            appearance()
            typing()
            gestures()
        }.commit())
    }

    private fun SharedPreferences.Editor.appearance() {
        putInt("candidate_text_size", 19)
        putString("cyime_icon_style", "original")
        putString("cyime_visual_style", "original")
        putInt("dark_mode", 1)
        putInt("floating_height_dp_landscape", 242)
        putFloat("floating_keyboard_opacity", 1.0f)
        putFloat("floating_keyboard_opacity_landscape", 1.0f)
        putBoolean("floating_mode", false)
        putBoolean("floating_mode_landscape", true)
        putInt("floating_offset_x_landscape", -101)
        putInt("floating_offset_y_landscape", 40)
        putInt("floating_width_dp_landscape", 464)
        putFloat("frosted_glass_background_opacity_dark", 0.8f)
        putFloat("frosted_glass_background_opacity_light", 0.2f)
        putFloat("frosted_glass_blur_radius_dp_dark", 10.0f)
        putFloat("frosted_glass_blur_radius_dp_light", 10.0f)
        putBoolean("frosted_glass_enabled", false)
        putFloat("frosted_glass_key_opacity_dark", 0.2f)
        putFloat("frosted_glass_key_opacity_light", 0.8f)
        putBoolean("frosted_glass_opacity_split", true)
        putString("haptic_mode", "disabled")
        putString("haptic_mode_before_mute", "following_system")
        putBoolean("hide_function_key_hints", false)
        putBoolean("jiancai_clipboard_hatch", false)
        putString("jiancai_clipboard_theme", "MIST")
        putBoolean("jiancai_colorful_toolbar", true)
        putBoolean("jiancai_composing_morph_left_keys", true)
        putBoolean("jiancai_dual_candidate_buttons", true)
        putBoolean("jiancai_shift_cycle_on_tap", true)
        putBoolean("jiancai_show_press_bubble", true)
        putBoolean("jiancai_show_rebound", true)
        putBoolean("jiancai_skin_enabled", true)
        putBoolean("key_animation_enabled", true)
        putBoolean("key_glow_enabled", false)
        putBoolean("key_press_highlight", true)
        putFloat("key_text_scale", 1.18f)
        putBoolean("keyboard_bottom_row", false)
        putFloat("keyboard_opacity", 1.0f)
        putFloat("keyboard_opacity_landscape", 1.0f)
        putString("keyboard_theme", "pure_black")
        putStringSet("layout_menu_hidden_zh", setOf("t9"))
        putString("menu_buttons",
            "settings,voice,float,ocr,sound,glass,day_night,incognito,full_shape,floating,reading_lock," +
                "one_handed,traditional,t9_flick,fourteen_swipe,kana_hints,flick_disc,glide," +
                "${JiancaiTemplatePlugins.TRANSLATE}:open,arrange,phrases")
        putBoolean("number_row", false)
        putBoolean("show_press_bubble_v2", true)
        putBoolean("sound_enabled", false)
        putBoolean("split_keyboard_enabled", false)
        putBoolean("split_keyboard_right_g", false)
        putString("toolbar_buttons", "schema,emoji,edit,clipboard,handwriting_lookup")
    }

    private fun SharedPreferences.Editor.typing() {
        putBoolean("address_fields_english", true)
        putBoolean("association_single_mode", true)
        putBoolean("blind_typing", false)
        putBoolean("candidate_close_on_right", false)
        putBoolean("candidate_emoji_v2", true)
        putBoolean("candidate_right_hides", true)
        putBoolean("cantonese_characters", false)
        putBoolean("caption_plugin_active", false)
        putBoolean("chemical_formula_candidates", false)
        putBoolean("chinese_prediction_enabled", true)
        putInt("clipboard_keep_days", 0)
        putInt("clipboard_max_count", 0)
        putBoolean("cylm_long_alternative", false)
        putBoolean("datetime_candidates", false)
        putBoolean("digit_phrase_candidates", true)
        putBoolean("direct_word_completion_enabled", true)
        putBoolean("double_pinyin_abbreviation", false)
        putBoolean("double_pinyin_key_hints", false)
        putBoolean("double_pinyin_neighbor_correction", false)
        putBoolean("double_pinyin_semicolon_on_shift", false)
        putBoolean("email_suffix_candidates_on", true)
        putStringSet("enabled_input_languages", setOf("en", "und", "zh"))
        putBoolean("english_auto_space", false)
        putBoolean("english_capital_i", false)
        putBoolean("english_punctuation_space", false)
        putBoolean("english_sentence_caps", false)
        putBoolean("english_typo_correction", false)
        putStringSet("fuzzy_pinyin", setOf("ian_iang", "s_sh", "an_ang", "z_zh", "en_eng", "uan_uang", "c_ch", "in_ing"))
        putBoolean("fuzzy_pinyin_double_pinyin", true)
        putBoolean("fuzzy_pinyin_t9_digits", false)
        putBoolean("glide_preview", false)
        putBoolean("greek_letter_candidates_v2", true)
        putString("handwriting_formula_delimiter", "DOLLAR")
        putFloat("handwriting_pause_seconds_v2", 0.5f)
        putBoolean("handwriting_recognize_while_writing", false)
        putBoolean("japanese_kanji", false)
        putString("japanese_long_vowel_key", "L_KEY")
        putBoolean("kana_direction_hints", false)
        putBoolean("korean_hanja", false)
        putBoolean("language_key_ime_picker", false)
        putBoolean("launch_ad_easter_egg", false)
        putBoolean("mixed_input", false)
        putBoolean("neighbor_correction", true)
        putString("one_handed_side", "right")
        putBoolean("paired_symbols", true)
        putBoolean("pen_auto_handwriting", true)
        putBoolean("pen_keyboard_ink", true)
        putBoolean("performance_profile_auto", false)
        putBoolean("punctuation_full_width", true)
        putBoolean("qwerty_comma_key", true)
        putBoolean("qwerty_period_key_v2", true)
        putBoolean("qwerty_semicolon_key", false)
        putString("qwerty_stagger_mode", "AUTO")
        putBoolean("qwerty_symbol_fixed_preset_adopted", true)
        putBoolean("qwerty_symbol_variants_adopted", true)
        putBoolean("rare_characters", false)
        putBoolean("shift_syllable_split", false)
        putBoolean("shift_tap_locks", false)
        putBoolean("show_correction_marks", false)
        putBoolean("sms_code_enabled", true)
        putBoolean("stroke_merge_zero_enter", false)
        putBoolean("stt_auto_punctuation", true)
        putBoolean("stt_enabled", true)
        putInt("stt_engine_idle_minutes", 1)
        putBoolean("stt_keep_engine_alive", false)
        putInt("stt_refiner_idle_minutes", 1)
        putBoolean("stt_use_local", true)
        putString("stt_whole_finalizer", "xasr-zh-en-punct-int8")
        putBoolean("stt_whole_sentence", true)
        putBoolean("stylus_field_handwriting", true)
        putBoolean("swap_mode_keys", false)
        putBoolean("syllable_split_key", false)
        putString("symbol_input_mode", "SWIPE_UP")
        putBoolean("symbol_name_candidates", true)
        putFloat("t9_candidate_drag_percent", 50.0f)
        putBoolean("t9_merge_zero_enter", false)
        putBoolean("t9_typing_correction", false)
        putBoolean("traditional_output", false)
        putBoolean("typo_extra_letter_correction", true)
        putBoolean("typo_omission_correction", true)
        putBoolean("typo_transposition_correction", true)
        putBoolean("zhuyin_aligned_layout", false)
    }

    private fun SharedPreferences.Editor.gestures() {
        putBoolean("bottom_lift_cursor", false)
        putBoolean("bottom_punctuation_swipe_up_v3", true)
        putBoolean("candidate_swipe_expand", true)
        putBoolean("chinese_uppercase_key_labels", false)
        putBoolean("clear_all_while_composing", false)
        putBoolean("clear_before_cursor_only", false)
        putFloat("clear_swipe_percent", 100.0f)
        putFloat("corner_hint_opacity", 0.55f)
        putFloat("corner_hint_scale", 1.0f)
        putBoolean("corner_long_only_bubble", true)
        putBoolean("corner_symbol_input", true)
        putString("cursor_gesture_mode", "NONE")
        putFloat("cursor_hold_seconds", 0.2f)
        putFloat("cursor_step_dp", 10.0f)
        putBoolean("cursor_step_haptic", true)
        putBoolean("cursor_step_sound", false)
        putFloat("cursor_swipe_lines", 1.0f)
        putBoolean("delete_chinese_glide_word", false)
        putString("delete_repeat_speed", "STANDARD")
        putBoolean("double_pinyin_key_hints_with_corners", false)
        putBoolean("flick_direction_disc_v2", true)
        putFloat("fourteen_letter_swipe_dp", 24.0f)
        putBoolean("jiancai_delete_skips_association", true)
        putBoolean("jiancai_show_swipe_hints", true)
        putBoolean("jiancai_space_long_press_voice", true)
        putString("key_corner_mode_chinese_letters", "SWIPE_BUBBLE")
        putString("key_corner_mode_merged", "SWIPE_BUBBLE")
        putString("key_corner_mode_other_letters", "SWIPE_BUBBLE")
        putString("key_corner_mode_t9", "SWIPE_BUBBLE")
        putBoolean("key_corner_modes_v1", true)
        putString("key_gesture_layouts", "")
        putString("key_slide_chinese_letters", "CORNER")
        putString("key_slide_merged", "CORNER+CURSOR")
        putString("key_slide_other_letters", "CORNER+CURSOR")
        putBoolean("key_slide_sets", true)
        putString("key_slide_t9", "CORNER+CURSOR")
        putBoolean("keyboard_edge_gesture_exclusion", false)
        putFloat("language_key_hold_seconds_v2", 0.15f)
        putBoolean("letter_long_press_menu", true)
        putStringSet("letter_swipes_zh", setOf("z.down\tselect_all", "x.down\tcut", "c.down\tcopy", "v.down\tpaste", "b.down\tclipboard", "n.down\thome", "m.down\tend"))
        putBoolean("long_press_scales_all", false)
        putBoolean("other_pages_corners", true)
        putStringSet("qwerty_symbol_follow_zh_", emptySet())
        // 旧机这套上下角标仅上滑 B、N 两格与中文内置布局不同。
        val up = QwertySwipeSymbols.up + mapOf("b" to "[", "n" to "]")
        for ((key, value) in up) putString("qwerty_symbols_zh_up.$key", value)
        for ((key, value) in QwertySwipeSymbols.down) putString("qwerty_symbols_zh_down.$key", value)
        putBoolean("reverse_delete_swipe", true)
        putBoolean("reverse_symbol_swipe", true)
        putBoolean("space_cursor_overlay", true)
        putString("space_hold_action", "VOICE_TOGGLE")
        putBoolean("space_name_fade", true)
        putBoolean("swipe_distance_delete", true)
        putBoolean("swipe_down_hints_enabled", true)
        putBoolean("swipe_up_hints_enabled", true)
        putFloat("symbol_key_hold_seconds", 1.0f)
        putFloat("symbol_long_press_seconds_v2", 0.5f)
        putFloat("symbol_swipe_dp", 50.0f)
        putBoolean("t9_space_up_zero", false)
        putBoolean("uppercase_key_labels", false)
        putBoolean("voice_swipe_cancel", false)
    }
}
