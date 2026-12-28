package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.AutoAwesome
import androidx.compose.material.icons.twotone.GraphicEq
import androidx.compose.material.icons.twotone.Keyboard
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Swipe
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material.icons.twotone.TypeSpecimen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.settings.SettingsChoiceRow
import com.kingzcheung.xime.ui.settings.SettingsSegmented
import com.kingzcheung.xime.ui.settings.SettingsNote
import com.kingzcheung.xime.ui.settings.SettingsRowDivider
import com.kingzcheung.xime.ui.settings.SettingsSection
import com.kingzcheung.xime.ui.settings.SettingsToggleItem

/**
 * 集中式简彩皮肤设置区（挂载于 ThemeSettingsScreen 单一入口，避免侵入上游多个设置页面）。
 * 所有开关均写入独立的 `jiancai_*` 键名，不改动或覆盖 CyIME 原生偏好值。
 */
@Composable
internal fun JiancaiSettingsSection(
    prefsState: JiancaiPrefsState,
    onConfigChanged: () -> Unit,
) {
    val context = LocalContext.current
    val enabled = prefsState.enabled
    val sttEnabled = remember(context) { SettingsPreferences.isSttEnabled(context) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSection(title = "简彩皮肤") {
            SettingsToggleItem(
                icon = Icons.TwoTone.AutoAwesome,
                title = "简彩丨深 Amk 皮肤",
                subtitle = if (enabled) {
                    "使用简彩配色、键位和手势。关闭后恢复原生外观设置，以下选项会保留。"
                } else {
                    "开启后可设置简彩工具栏、气泡、角标和手势。原生设置会保留。"
                },
                checked = enabled,
                onCheckedChange = { checked ->
                    JiancaiPreferences.setSkinEnabled(context, checked)
                    onConfigChanged()
                },
            )

            if (enabled) {
                if (supportsJiancaiRebound) {
                    SettingsRowDivider()
                    SettingsToggleItem(
                        icon = Icons.TwoTone.Tune,
                        title = "减轻键盘弹出回弹",
                        subtitle = "小米竖屏固定键盘实验功能。调整弹出末段和底边，下次弹出时生效。如出现错位请关闭。",
                        checked = prefsState.reboundEnabled,
                        onCheckedChange = { checked ->
                            JiancaiPreferences.setReboundEnabled(context, checked)
                            onConfigChanged()
                        },
                    )
                }
                SettingsRowDivider()
                SettingsChoiceRow("剪贴板配色", "普通面板和全屏浏览使用相同配色") {
                    SettingsSegmented(ClipboardTheme.entries, prefsState.clipboardTheme,
                        label = { it.label }, tag = "jiancai-clipboard-theme") {
                        JiancaiPreferences.setClipboardTheme(context, it)
                        onConfigChanged()
                    }
                }
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.Tune,
                    title = "剪贴板图片斜纹",
                    subtitle = "在图片预览上显示斜线，不影响粘贴的原图",
                    checked = prefsState.clipboardHatch,
                    onCheckedChange = {
                        JiancaiPreferences.setClipboardHatch(context, it)
                        onConfigChanged()
                    },
                )
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.Palette,
                    title = "工具栏彩色图标",
                    subtitle = "空闲工具栏功能图标使用简彩彩色配图；关闭则使用原生单色图标",
                    checked = prefsState.colorfulToolbar,
                    onCheckedChange = { checked ->
                        JiancaiPreferences.setColorfulToolbar(context, checked)
                        onConfigChanged()
                    },
                )
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.TypeSpecimen,
                    title = "点按弹出气泡",
                    subtitle = "简彩 26 键与数字键盘按下时在键上方显示放大预览气泡",
                    checked = prefsState.showPressBubble,
                    onCheckedChange = { checked ->
                        JiancaiPreferences.setShowPressBubble(context, checked)
                        onConfigChanged()
                    },
                )
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.Swipe,
                    title = "键面上下滑角标",
                    subtitle = "在简彩键帽上下显示对应的符号与快捷编辑提示字",
                    checked = prefsState.showSwipeHints,
                    onCheckedChange = { checked ->
                        JiancaiPreferences.setShowSwipeHints(context, checked)
                        onConfigChanged()
                    },
                )
            }
        }

        if (enabled) {
            SettingsSection(title = "简彩键位与手势（独立于原生）") {
                SettingsToggleItem(
                    icon = Icons.TwoTone.Keyboard,
                    title = "打拼音时 Shift / 123 变形",
                    subtitle = "开启后中文打拼音时左侧 Shift 变为「Esc 清空」、左下 123 变为「' 分词」；关闭后固定保留 Shift 与 123",
                    checked = prefsState.composingMorphLeftKeys,
                    onCheckedChange = { checked ->
                        JiancaiPreferences.setComposingMorphLeftKeys(context, checked)
                        onConfigChanged()
                    },
                )
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.Tune,
                    title = "Shift 点按循环三态",
                    subtitle = if (prefsState.shiftCycleOnTap) {
                        "单击依次切换：小写 → 单次大写 → 锁定大写 → 小写（与原生「双击锁定」不同）"
                    } else {
                        "已切换为原生手感：单击单次大写、双击锁定大写"
                    },
                    checked = prefsState.shiftCycleOnTap,
                    onCheckedChange = { checked ->
                        JiancaiPreferences.setShiftCycleOnTap(context, checked)
                        onConfigChanged()
                    },
                )
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.GraphicEq,
                    title = "长按空格触发语音",
                    subtitle = "按住空格不放进入语音输入并显示声波浮窗，上滑取消，左右滑仍移动光标（不会连发空格）",
                    checked = sttEnabled && prefsState.spaceLongPressVoice,
                    lockMessage = if (!sttEnabled) "需先在「语音转文本」中开启语音功能" else null,
                    onCheckedChange = { checked ->
                        JiancaiPreferences.setSpaceLongPressVoice(context, checked)
                        onConfigChanged()
                    },
                )
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.Tune,
                    title = "退格直接删编码/字（跳过联想）",
                    subtitle = "有联想词时直接删字并清除联想。关闭皮肤后恢复「按键与手势」中的退格设置。",
                    checked = prefsState.deleteSkipsAssociation,
                    onCheckedChange = { checked ->
                        JiancaiPreferences.setDeleteSkipsAssociation(context, checked)
                        onConfigChanged()
                    },
                )
            }

            SettingsSection(title = "与原生设置的差异对照") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "已由简彩皮肤固定接管（原生设置页原值已保留，关闭简彩即可恢复）：\n" +
                            "• 外观：显示模式、配色方案、玻璃材质、顶部圆角、键帽大小写、字号\n" +
                            "• 键位：26 键底排（123/!@# 对调、逗号句号显隐）、中排分号、分体键盘与数字行、九键/笔画 0 键与大回车、数字盘 789 顺序\n" +
                            "• 手势与候选：键上滑动与角标输入方式、字母键滑动符号、长按空格模式、退格下滑方向、回车左滑换行/上滑收起、候选字号与拼音注释",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "九键、数字和笔画键盘可自定义侧栏符号。以下选项仍跟随原生设置：Rime 方案与双拼、辅助码、语音识别引擎与模型、剪贴板、手写、词库、振动与音效、连删速度、光标拖动灵敏度。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

/**
 * 原生主题页在简彩开启时的只读占位卡片。
 */
@Composable
internal fun JiancaiNativeAppearanceLockedCard() {
    SettingsNote("如需修改原生配色、玻璃效果、背景图或按键形状，请先关闭上方的简彩皮肤。桌面图标可独立设置。")
}

@Composable
internal fun JiancaiTakeoverBanner(scopeLabel: String) {
    val detail = when (scopeLabel) {
        "键盘布局" -> "简彩使用固定底排和数字键顺序。九键、数字和笔画键盘仍可自定义侧栏符号。"
        "按键与手势" -> "简彩使用固定滑动手势。角标、Shift、长按空格和退格可在简彩设置中调整。"
        "候选词" -> "简彩候选栏使用固定字号、间距和编码条样式。"
        else -> "部分选项仅适用于原生键盘。"
    }
    SettingsNote(
        text = detail + "前往「主题与外观」调整或关闭简彩皮肤。",
        jumps = listOf("主题与外观"),
    )
}
