package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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

private data class BaiduNumPadCell(
    val digit: String,
    val up: String,
    val down: String,
    val left: String,
    val right: String,
    val hold: List<String>,
)

private val BAIDU_PAD_ROWS = listOf(
    listOf(
        BaiduNumPadCell("1", "①", "❶", "壹", "㊀", listOf("¹", "⑴", "Ⅰ", "㈠", "₁")),
        BaiduNumPadCell("2", "②", "❷", "贰", "㊁", listOf("²", "⑵", "Ⅱ", "㈡", "₂")),
        BaiduNumPadCell("3", "③", "❸", "叁", "㊂", listOf("³", "⑶", "Ⅲ", "㈢", "₃")),
    ),
    listOf(
        BaiduNumPadCell("4", "④", "❹", "肆", "㊃", listOf("⁴", "⑷", "Ⅳ", "㈣", "₄")),
        BaiduNumPadCell("5", "⑤", "❺", "伍", "㊄", listOf("⁵", "⑸", "Ⅴ", "㈤", "₅")),
        BaiduNumPadCell("6", "⑥", "❻", "陆", "㊅", listOf("⁶", "⑹", "Ⅵ", "㈥", "₆")),
    ),
    listOf(
        BaiduNumPadCell("7", "⑦", "❼", "柒", "㊆", listOf("⁷", "⑺", "Ⅶ", "㈦", "₇")),
        BaiduNumPadCell("8", "⑧", "❽", "捌", "㊇", listOf("⁸", "⑻", "Ⅷ", "㈧", "₈")),
        BaiduNumPadCell("9", "⑨", "❾", "玖", "㊈", listOf("⁹", "⑼", "Ⅸ", "㈨", "₉")),
    ),
)

/**
 * 简彩快捷编辑 + 小数字复合面板（对照 port/baidu.ini，26 键退格下滑 / 9 键符号左滑 / 顶栏铅笔打开）：
 * - 左侧编辑区（544）：全选/复制/剪切/粘贴/撤销/重做/历史/选择/方向键/段首/段尾/返回
 * - 右侧数字区（504）：1~9 四向数字小键盘 + [] / 0 / , + </> / 空格 / 发送 + 退格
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

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        // ── 左侧编辑区（544） ──
        Column(modifier = Modifier.weight(544f).fillMaxHeight()) {
            // 行 1：全选 | 复制 | 剪切 | 粘贴
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "全选",
                    centerFontSize = 14.sp,
                    onTap = { bridge.selectAll() },
                    onPress = { bridge.pressSound("select_all") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "复制",
                    centerFontSize = 14.sp,
                    onTap = { bridge.copy() },
                    onPress = { bridge.pressSound("copy") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "剪切",
                    centerFontSize = 14.sp,
                    onTap = { bridge.cut() },
                    onPress = { bridge.pressSound("cut") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "粘贴",
                    centerFontSize = 14.sp,
                    onTap = { bridge.paste() },
                    onPress = { bridge.pressSound("paste") },
                )
            }

            // 行 2：撤销 | 重做 | 历史
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "撤销",
                    centerFontSize = 14.sp,
                    onTap = { bridge.editing("undo") },
                    onPress = { bridge.pressSound("undo") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "重做",
                    centerFontSize = 14.sp,
                    onTap = { bridge.editing("redo") },
                    onPress = { bridge.pressSound("redo") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "历史",
                    centerFontSize = 14.sp,
                    onTap = { bridge.openClipboard() },
                    onPress = { bridge.pressSound("clipboard") },
                )
            }

            // 行 3：段首 | ▲ | 段尾
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "段首",
                    centerFontSize = 14.sp,
                    onTap = { moveDir("home") },
                    onPress = { bridge.pressSound("home") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "▲",
                    centerFontSize = 16.sp,
                    onTap = { moveDir("up") },
                    onPress = { bridge.pressSound("up") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "段尾",
                    centerFontSize = 14.sp,
                    onTap = { moveDir("end") },
                    onPress = { bridge.pressSound("end") },
                )
            }

            // 行 4：◀ | ▼ | ▶
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "◀",
                    centerFontSize = 16.sp,
                    onTap = { moveDir("left") },
                    onPress = { bridge.pressSound("left") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "▼",
                    centerFontSize = 16.sp,
                    onTap = { moveDir("down") },
                    onPress = { bridge.pressSound("down") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "▶",
                    centerFontSize = 16.sp,
                    onTap = { moveDir("right") },
                    onPress = { bridge.pressSound("right") },
                )
            }

            // 行 5：返回 | 选择 | 清空
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "返回",
                    centerIconName = "esc_green",
                    centerIconHeight = 15.dp,
                    isSpecialKey = true,
                    onTap = onClose,
                    onPress = { bridge.pressSound("esc") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = if (selecting) "取消" else "选择",
                    centerFontSize = 14.sp,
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
                    centerIconHeight = 15.dp,
                    isSpecialKey = true,
                    onTap = { bridge.clearAll() },
                    onPress = { bridge.pressSound("clear") },
                )
            }
        }

        // ── 右侧小数字区（504） ──
        Column(modifier = Modifier.weight(504f).fillMaxHeight()) {
            // 顶部 1 格：删除键横跨（对应 port/baidu.ini KEY6）
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "</>",
                    centerIconName = "sym_code",
                    centerIconHeight = 15.dp,
                    isSpecialKey = true,
                    onTap = { bridge.openSymbol() },
                    onUp = { bridge.openEmoji() },
                    onPress = { bridge.pressSound("symbol") },
                )
                JiancaiDeleteKey(
                    modifier = Modifier.weight(2f),
                    onDelete = { onKeyPress("delete") },
                    onLeft = { bridge.clearAll() },
                    onUp = { bridge.selectAll() },
                    onPress = { bridge.pressSound("delete") },
                    onRelease = { bridge.releaseSound("delete") },
                )
            }

            BAIDU_PAD_ROWS.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    row.forEach { cell ->
                        JiancaiKeyCap(
                            modifier = Modifier.weight(1f),
                            centerLabel = cell.digit,
                            centerFontSize = 19.sp,
                            showPressBubble = true,
                            upText = cell.up,
                            downText = cell.down,
                            leftText = cell.left,
                            rightText = cell.right,
                            longPressItems = cell.hold,
                            onTap = { bridge.commitText(cell.digit) },
                            onUp = { bridge.commitText(cell.up) },
                            onDown = { bridge.commitText(cell.down) },
                            onLeft = { bridge.commitText(cell.left) },
                            onRight = { bridge.commitText(cell.right) },
                            onLongPressSelect = { bridge.commitText(it) },
                            onPress = { bridge.pressSound(cell.digit) },
                        )
                    }
                }
            }

            // 底排：[] | 0 | ,/.   和下方 空格 | 发送
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "[]",
                    centerFontSize = 15.sp,
                    isSpecialKey = true,
                    upText = "=",
                    downText = "_",
                    leftText = "-",
                    onTap = { bridge.commitText("[]") },
                    onUp = { bridge.commitText("=") },
                    onDown = { bridge.commitText("_") },
                    onLeft = { bridge.commitText("-") },
                    onPress = { bridge.pressSound("[]") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = "0",
                    centerFontSize = 19.sp,
                    showPressBubble = true,
                    upText = "⑩",
                    leftText = "零",
                    rightText = "㊉",
                    longPressItems = listOf("⁰", "⑩", "⑽", "Ⅹ", "㈩", "❿", "₀"),
                    onTap = { bridge.commitText("0") },
                    onUp = { bridge.commitText("⑩") },
                    onLeft = { bridge.commitText("零") },
                    onRight = { bridge.commitText("㊉") },
                    onLongPressSelect = { bridge.commitText(it) },
                    onPress = { bridge.pressSound("0") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = ",",
                    centerFontSize = 18.sp,
                    isSpecialKey = true,
                    upText = ".",
                    leftText = "？",
                    onTap = { bridge.commitText(",") },
                    onUp = { bridge.commitText(".") },
                    onLeft = { bridge.commitText("？") },
                    onPress = { bridge.pressSound(",") },
                )
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiSpaceKey(
                    modifier = Modifier.weight(2f),
                    centerTextOverride = "空格",
                    isSpecialKey = true,
                    onTap = { bridge.commitText(" ") },
                    onCursorMove = callbacks.onCursorMove,
                    onLongPressVoice = if (uiState.isSttEnabled) ({ bridge.toggleVoice() }) else null,
                    onPress = { bridge.pressSound("space") },
                )
                JiancaiKeyCap(
                    modifier = Modifier.weight(1f),
                    centerLabel = uiState.enterKeyText,
                    centerIconName = "enter_send",
                    centerIconHeight = 20.dp,
                    isSpecialKey = true,
                    leftText = "换行",
                    onTap = { onKeyPress("enter") },
                    onLeft = { bridge.newline() },
                    onPress = { bridge.pressSound("enter") },
                )
            }
        }
    }
}
