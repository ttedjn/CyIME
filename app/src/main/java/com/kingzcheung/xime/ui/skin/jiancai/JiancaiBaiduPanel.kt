package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.ui.keyboard.KeyboardCallbacks
import com.kingzcheung.xime.viewmodel.KeyboardUiState

/**
 * 简彩快捷编辑与选词面板（去除右侧数字与退格列，将左侧选词/编辑按键展平铺满整个键盘区，不透明底色防止透出底层主键盘）：
 * - 行 1：全选 | 复制 | 剪切 | 粘贴
 * - 行 2：撤销 | 重做 | 历史
 * - 行 3：段首 | ▲ | 段尾
 * - 行 4：◀ | ▼ | ▶
 * - 行 5：返回 | 选择 | 清空
 */
@Composable
internal fun JiancaiBaiduPanel(
    uiState: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    bridge: JiancaiActionBridge,
    onClose: () -> Unit,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selecting by remember { mutableStateOf(false) }

    fun moveDir(dir: String) {
        val action = when (dir) {
            "left" -> if (selecting) "select_arrow_left" else "arrow_left"
            "right" -> if (selecting) "select_arrow_right" else "arrow_right"
            "up" -> if (selecting) "select_arrow_up" else "arrow_up"
            "down" -> if (selecting) "select_arrow_down" else "arrow_down"
            "home" -> if (selecting) "select_paragraph_start" else "home"
            else -> if (selecting) "select_paragraph_end" else "end"
        }
        bridge.editing(action)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JiancaiTokens.WindowBg)
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        // 行 1：全选 | 复制 | 剪切 | 粘贴
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "全选",
                centerFontSize = 15.sp,
                onTap = { bridge.selectAll() },
                onPress = { bridge.pressSound("select_all") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "复制",
                centerFontSize = 15.sp,
                onTap = { bridge.copy() },
                onPress = { bridge.pressSound("copy") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "剪切",
                centerFontSize = 15.sp,
                onTap = { bridge.cut() },
                onPress = { bridge.pressSound("cut") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "粘贴",
                centerFontSize = 15.sp,
                onTap = { bridge.paste() },
                onPress = { bridge.pressSound("paste") },
            )
        }

        // 行 2：撤销 | 重做 | 历史
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "撤销",
                centerFontSize = 15.sp,
                onTap = { bridge.editing("undo") },
                onPress = { bridge.pressSound("undo") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "重做",
                centerFontSize = 15.sp,
                onTap = { bridge.editing("redo") },
                onPress = { bridge.pressSound("redo") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "历史",
                centerFontSize = 15.sp,
                onTap = { bridge.openClipboard() },
                onPress = { bridge.pressSound("clipboard") },
            )
        }

        // 行 3：段首 | ▲ | 段尾
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "段首",
                centerFontSize = 15.sp,
                onTap = { moveDir("home") },
                onPress = { bridge.pressSound("home") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "▲",
                centerFontSize = 17.sp,
                onTap = { moveDir("up") },
                onPress = { bridge.pressSound("up") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "段尾",
                centerFontSize = 15.sp,
                onTap = { moveDir("end") },
                onPress = { bridge.pressSound("end") },
            )
        }

        // 行 4：◀ | ▼ | ▶
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "◀",
                centerFontSize = 17.sp,
                onTap = { moveDir("left") },
                onPress = { bridge.pressSound("left") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "▼",
                centerFontSize = 17.sp,
                onTap = { moveDir("down") },
                onPress = { bridge.pressSound("down") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "▶",
                centerFontSize = 17.sp,
                onTap = { moveDir("right") },
                onPress = { bridge.pressSound("right") },
            )
        }

        // 行 5：返回 | 选择 | 清空
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "返回",
                centerIconName = JiancaiTokens.EscIcon,
                centerIconHeight = JiancaiTokens.EscIconHeight,
                isSpecialKey = true,
                onTap = onClose,
                onPress = { bridge.pressSound("esc") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = if (selecting) "取消" else "选择",
                centerFontSize = 15.sp,
                isSpecialKey = true,
                isHighlighted = selecting,
                onTap = {
                    selecting = !selecting
                    bridge.editing(if (selecting) "select_begin" else "select_end")
                },
                onPress = { bridge.pressSound("select") },
            )
            JiancaiKeyCap(
                modifier = Modifier.weight(1f),
                centerLabel = "清空",
                centerIconName = "clear_x",
                centerIconHeight = 16.dp,
                isSpecialKey = true,
                onTap = { bridge.clearAll() },
                onPress = { bridge.pressSound("clear") },
            )
        }
    }
}
