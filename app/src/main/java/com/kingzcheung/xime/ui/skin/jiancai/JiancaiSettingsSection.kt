package com.kingzcheung.xime.ui.skin.jiancai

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.settings.SettingsPreferences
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
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onConfigChanged: () -> Unit,
) {
    val context = LocalContext.current
    var prefsState by remember(context) { mutableStateOf(JiancaiPreferences.read(context)) }
    val sttEnabled = remember(context) { SettingsPreferences.isSttEnabled(context) }

    Column {
        SettingsSection(title = "皮肤移植（独立配置）") {
            SettingsToggleItem(
                icon = Icons.TwoTone.AutoAwesome,
                title = "简彩丨深 Amk 皮肤",
                subtitle = if (enabled) {
                    "已开启：由简彩接管键盘外观、配色、固定滑动手势与以下独立设置；关闭后立即恢复 CyIME 原生外观与全部自由配置。"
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
                SettingsRowDivider()
                SettingsToggleItem(
                    icon = Icons.TwoTone.GraphicEq,
                    title = "长按空格触发语音",
                    subtitle = "按住空格不放进入语音输入并显示悬浮提示，上滑取消，左右滑仍移动光标",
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
        }

        if (enabled) {
            SettingsNote(
                text = "当前由简彩皮肤独立接管：下方原版「显示模式 / 材质效果 / 配色方案 / 视觉样式 / 键帽大小写 / 键盘顶部圆角 / 26键与9键固定滑动映射」已自动隐藏且保留原值。" +
                    "Rime 方案、双拼、语音识别、剪贴板、辅助码、手写与词库仍由 CyIME 原生提供；日语假名、注音、全屏手写等专用布局会自动回落原生皮肤。",
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/**
 * 在非主题页或原生外观不可见时复用的只读提示卡片，保留给后续扩展用。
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
