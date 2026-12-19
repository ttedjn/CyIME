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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.settings.SettingsItem
import com.kingzcheung.xime.ui.settings.SettingsNote
import com.kingzcheung.xime.ui.settings.SettingsRowDivider
import com.kingzcheung.xime.ui.settings.SettingsSection
import com.kingzcheung.xime.ui.settings.SettingsStatusTone
import com.kingzcheung.xime.ui.settings.SettingsToggleItem

/**
 * 集中式简彩皮肤设置区（挂载于 ThemeSettingsScreen 单一入口，避免侵入上游多个设置页面）。
 * 所有开关均写入独立的 `jiancai_*` 键名，不改动或覆盖 CyIME 原生偏好值。
 */
@Composable
internal fun JiancaiSettingsSection(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onConfigChanged: () -> Unit,
) {
    val context = LocalContext.current
    var prefsState by remember(context) { mutableStateOf(JiancaiPreferences.read(context)) }
    val sttEnabled = remember(context) { SettingsPreferences.isSttEnabled(context) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSection(title = "皮肤移植（独立外观）") {
            SettingsToggleItem(
                icon = Icons.TwoTone.AutoAwesome,
                title = "简彩丨深 Amk 皮肤",
                subtitle = if (enabled) {
                    "已开启：由简彩独立接管键盘外观、键位比例、固定滑动手势与以下专属配置；关闭后立即恢复 CyIME 原生外观与全部自由设置。"
                } else {
                    "完整还原百度输入法「简彩丨深 Amk」全套键盘比例、配色、图标与四向滑动手势（长按顶栏设置按钮仍可打开 CyIME 工具菜单）"
                },
                checked = enabled,
                onCheckedChange = { checked ->
                    JiancaiPreferences.setSkinEnabled(context, checked)
                    prefsState = JiancaiPreferences.read(context)
                    onEnabledChange(checked)
                },
            )

            if (enabled) {
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.Palette,
                    title = "工具栏彩色图标",
                    subtitle = "空闲工具栏功能图标使用简彩彩色配图；关闭则使用原生单色图标",
                    checked = prefsState.colorfulToolbar,
                    onCheckedChange = { checked ->
                        JiancaiPreferences.setColorfulToolbar(context, checked)
                        prefsState = prefsState.copy(colorfulToolbar = checked)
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
                        prefsState = prefsState.copy(showPressBubble = checked)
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
                        prefsState = prefsState.copy(showSwipeHints = checked)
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
                        prefsState = prefsState.copy(composingMorphLeftKeys = checked)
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
                        prefsState = prefsState.copy(shiftCycleOnTap = checked)
                        onConfigChanged()
                    },
                )
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.GraphicEq,
                    title = "长按空格触发语音",
                    subtitle = "按住空格不放进入语音输入并显示声波浮窗，上滑取消，左右滑仍移动光标（不会连发空格）",
                    checked = prefsState.spaceLongPressVoice,
                    lockMessage = if (!sttEnabled) "需先在「语音转文本」中开启语音功能" else null,
                    onCheckedChange = { checked ->
                        JiancaiPreferences.setSpaceLongPressVoice(context, checked)
                        prefsState = prefsState.copy(spaceLongPressVoice = checked)
                        onConfigChanged()
                    },
                )
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.Tune,
                    title = "退格直接删编码/字（跳过联想）",
                    subtitle = "有联想词时按退格或清空键直接删字并消除联想，不影响原生「输入体验」中的对应开关",
                    checked = prefsState.deleteSkipsAssociation,
                    onCheckedChange = { checked ->
                        JiancaiPreferences.setDeleteSkipsAssociation(context, checked)
                        prefsState = prefsState.copy(deleteSkipsAssociation = checked)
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
                            "• 手势与候选：键上滑动与角标输入方式、自定义符号、长按空格模式、退格下滑方向、回车左滑换行/上滑收起、候选字号与拼音注释",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "仍跟随 CyIME 原生设置：Rime 方案与双拼、辅助码、语音识别引擎与模型、剪贴板、手写、词库、振动与音效、连删速度、光标拖动灵敏度。",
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
    SettingsSection(title = "原生外观与配色") {
        SettingsToggleItem(
            icon = Icons.TwoTone.Keyboard,
            title = "已由「简彩丨深 Amk 皮肤」接管",
            subtitle = "关闭上方「简彩丨深 Amk 皮肤」总开关后，即可恢复调节原生显示模式、玻璃材质、配色方案、背景图与按键形状。",
            checked = false,
            enabled = false,
            onCheckedChange = {},
        )
    }
}

/**
 * 在「键盘布局 / 按键与手势 / 候选词」顶部展示的轻量提示条，避免用户在原生设置页里误调未生效项。
 */
@Composable
internal fun JiancaiTakeoverBanner(
    scopeLabel: String,
    onOpenSettings: (() -> Unit)? = null,
) {
    val detail = when (scopeLabel) {
        "键盘布局" -> "26 键底排/分号/分体/数字行、九键与笔画 0 键及数字盘 789 顺序当前由简彩接管；相关可调项已集中到「主题与外观」。"
        "按键与手势" -> "键上滑动、角标输入方式、自定义符号与长按空格/退格下滑手势当前由简彩接管；相关独立开关已集中到「主题与外观」。"
        "候选词" -> "候选字号、间距、拼音注释及上方编码条当前由简彩接管（日语假名/注音/全屏手写仍用原生）。"
        else -> "当前页面的部分设置项由「简彩丨深 Amk 皮肤」接管；关闭简彩即可恢复原生设置。"
    }
    if (onOpenSettings != null) {
        SettingsSection(title = "简彩皮肤接管提示") {
            SettingsItem(
                icon = Icons.TwoTone.AutoAwesome,
                title = "部分「$scopeLabel」项暂由简彩接管",
                subtitle = detail,
                status = "已接管",
                statusTone = SettingsStatusTone.WARNING,
                onClick = onOpenSettings,
                showArrow = true,
            )
        }
    } else {
        SettingsNote(
            text = "提示：「简彩丨深 Amk 皮肤」开启中，$detail",
        )
    }
}
