package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.ui.keyboard.KeyboardCallbacks
import com.kingzcheung.xime.ui.keyboard.LocalKeyboardInputPreferences
import com.kingzcheung.xime.ui.keyboard.SideSymbolTarget
import com.kingzcheung.xime.viewmodel.KeyboardUiState

private data class JiancaiNumSpec(
    val digit: String,
    val up: String,
    val down: String,
    val left: String,
    val right: String,
    val hold: List<String>,
)

// 四个提示直接取滑动映射。按键较矮时等比缩小，所有标记都在本键内。
@Composable
private fun FiveLabel(spec: JiancaiNumSpec) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 1.dp)) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val unit = minOf(maxHeight / 4.2f, maxWidth / 5f, 11.dp)
        @Composable
        fun label(text: String, align: Alignment, scale: Float, main: Boolean = false) {
            val size = with(density) { (unit * scale).toSp() }
            Text(text, Modifier.align(align),
                color = if (main) JiancaiTokens.TextPrimary else JiancaiTokens.TextPrimary.copy(alpha = .74f),
                fontSize = size, lineHeight = size, maxLines = 1, overflow = TextOverflow.Visible)
        }
        label(spec.digit, Alignment.Center, 2.05f, main = true)
        label(spec.up, Alignment.TopCenter, 1f)
        label(spec.down, Alignment.BottomCenter, 1f)
        label(spec.left, Alignment.CenterStart, 1.1f)
        label(spec.right, Alignment.CenterEnd, 1.15f)
    }
}

private val NUM_GRID_SPECS = listOf(
    listOf(
        JiancaiNumSpec("1", "①", "❶", "壹", "㊀", listOf("¹", "⑴", "Ⅰ", "㈠", "₁")),
        JiancaiNumSpec("2", "②", "❷", "贰", "㊁", listOf("²", "⑵", "Ⅱ", "㈡", "₂")),
        JiancaiNumSpec("3", "③", "❸", "叁", "㊂", listOf("³", "⑶", "Ⅲ", "㈢", "₃")),
    ),
    listOf(
        JiancaiNumSpec("4", "④", "❹", "肆", "㊃", listOf("⁴", "⑷", "Ⅳ", "㈣", "₄")),
        JiancaiNumSpec("5", "⑤", "❺", "伍", "㊄", listOf("⁵", "⑸", "Ⅴ", "㈤", "₅")),
        JiancaiNumSpec("6", "⑥", "❻", "陆", "㊅", listOf("⁶", "⑹", "Ⅵ", "㈥", "₆")),
    ),
    listOf(
        JiancaiNumSpec("7", "⑦", "❼", "柒", "㊆", listOf("⁷", "⑺", "Ⅶ", "㈦", "₇")),
        JiancaiNumSpec("8", "⑧", "❽", "捌", "㊇", listOf("⁸", "⑻", "Ⅷ", "㈧", "₈")),
        JiancaiNumSpec("9", "⑨", "❾", "玖", "㊈", listOf("⁹", "⑼", "Ⅸ", "㈨", "₉")),
    ),
)

private val NUM_LEFT_OPS = listOf("+", "-", "*", "/", "(", ")", "@", "%")

/**
 * 简彩数字键盘（严格对照 port/num_9.ini & port/num_26.ini）：
 * - 左侧运算符栏(153)：+ - * / ( ) @ %
 * - 中间 3×3 数字 1~9（含四向中文大写/圆圈数字 + 长按角标）
 * - 右侧栏(153)：退格 | </>(长按勾选框) | =(上滑±/长按数学关系符) | 回车(enter_num)
 * - 底排：返回(esc_green) | 空格(上下滑移动光标/长按语音) | 0(上滑零/左右滑光标/长按特殊0) | .(上滑,/左。/右，/长按符号) | 回车
 */
@Composable
internal fun JiancaiNumberLayout(
    uiState: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    bridge: JiancaiActionBridge,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
    prefs: JiancaiPrefsState = JiancaiPrefsState(),
) {
    val fontFamily = rememberJiancaiFont()
    val customLeftSymbols = LocalKeyboardInputPreferences.current.symbolsFor(SideSymbolTarget.NUMBER)
    val leftRailItems = customLeftSymbols ?: NUM_LEFT_OPS

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        // 上 3 行（总宽 1044：左列 153 + 3×246=738 + 右列 153）
        Row(modifier = Modifier.fillMaxWidth().weight(3f)) {
            // 左侧侧栏（153）：优先跟随「自定义按键 -> 数字侧栏」，未自定义时沿用默认运算符
            BoxWithConstraints(
                modifier = Modifier
                    .weight(153f)
                    .fillMaxHeight()
                    .padding(JiancaiTokens.KeyPadding)
                    .clip(RoundedCornerShape(JiancaiTokens.KeyCornerRadius))
                    .background(jiancaiRailColor()),
            ) {
                val itemHeight = if (leftRailItems.size <= 4) {
                    (maxHeight / leftRailItems.size.coerceAtLeast(1)).coerceAtLeast(36.dp)
                } else {
                    (maxHeight / 4f).coerceAtLeast(36.dp)
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    leftRailItems.forEach { op ->
                        val fontSize = when {
                            op.length <= 2 -> 18.sp
                            op.length <= 4 -> 13.sp
                            else -> 11.5.sp
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight)
                                .clickable {
                                    bridge.pressSound(op)
                                    bridge.commitText(op)
                                }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = op,
                                color = JiancaiTokens.TextPrimary,
                                fontSize = fontSize,
                                fontFamily = fontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // 中间 3×3 数字区（738）
            Column(modifier = Modifier.weight(738f).fillMaxHeight()) {
                NUM_GRID_SPECS.forEach { rowSpecs ->
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        rowSpecs.forEach { spec ->
                            JiancaiKeyCap(
                                modifier = Modifier.weight(1f),
                                centerLabel = spec.digit,
                                customLabel = if (spec.digit == "5" && prefs.showSwipeHints) {
                                    { FiveLabel(spec) }
                                } else null,
                                centerFontSize = 23.sp,
                                showPressBubble = prefs.showPressBubble,
                                showHints = prefs.showSwipeHints,
                                upText = spec.up,
                                downText = spec.down,
                                leftText = spec.left,
                                rightText = spec.right,
                                longPressItems = spec.hold,
                                onTap = { onKeyPress(spec.digit) },
                                onUp = { bridge.commitText(spec.up) },
                                onDown = { bridge.commitText(spec.down) },
                                onLeft = { bridge.commitText(spec.left) },
                                onRight = { bridge.commitText(spec.right) },
                                onLongPressSelect = { bridge.commitText(it) },
                                onPress = { bridge.pressSound(spec.digit) },
                                onRelease = { bridge.releaseSound(spec.digit) },
                            )
                        }
                    }
                }
            }

            // 右侧列（153）：退格 / </> / =
            Column(modifier = Modifier.weight(153f).fillMaxHeight()) {
                JiancaiDeleteKey(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    onDelete = { onKeyPress("delete") },
                    onLeft = { bridge.clearAll() },
                    onUp = { bridge.selectAll() },
                    onPress = { bridge.pressSound("delete") },
                    onRelease = { bridge.releaseSound("delete") },
                )

                JiancaiKeyCap(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    centerLabel = "</>",
                    centerIconName = "sym_code",
                    centerIconHeight = 16.dp,
                    isSpecialKey = true,
                    showHints = prefs.showSwipeHints,
                    upText = "表情",
                    longPressItems = listOf("✔", "✖", "☑", "☒", "❒", "■", "□"),
                    onTap = { bridge.openSymbol() },
                    onUp = { bridge.openEmoji() },
                    onLongPressSelect = { bridge.commitText(it) },
                    onPress = { bridge.pressSound("symbol") },
                    onRelease = { bridge.releaseSound("symbol") },
                )

                JiancaiKeyCap(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    centerLabel = "=",
                    centerFontSize = 24.sp,
                    centerTextColor = JiancaiTokens.HintText,
                    isSpecialKey = true,
                    showPressBubble = prefs.showPressBubble,
                    showHints = prefs.showSwipeHints,
                    upText = "±",
                    longPressItems = listOf("≅", "≇", "≌", "≈", "≠", "<", ">", "≤", "≥"),
                    onTap = { bridge.commitText("=") },
                    onUp = { bridge.commitText("±") },
                    onLongPressSelect = { bridge.commitText(it) },
                    onPress = { bridge.pressSound("=") },
                    onRelease = { bridge.releaseSound("=") },
                )
            }
        }

        // 第 4 行（总宽 1044：153 | 246 | 246 | 246 | 153）
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            JiancaiKeyCap(
                modifier = Modifier.weight(153f),
                centerLabel = "返回",
                centerIconName = JiancaiTokens.EscIcon,
                centerIconHeight = JiancaiTokens.EscIconHeight,
                isSpecialKey = true,
                showHints = prefs.showSwipeHints,
                upText = "段首",
                onTap = { bridge.backToText() },
                onUp = { bridge.paragraphHome() },
                onPress = { bridge.pressSound("abc") },
                onRelease = { bridge.releaseSound("abc") },
            )

            JiancaiKeyCap(
                modifier = Modifier.weight(246f),
                centerLabel = "空格",
                centerFontSize = 15.sp,
                isSpecialKey = true,
                showHints = prefs.showSwipeHints,
                upText = "↑",
                downText = "↓",
                onTap = { onKeyPress("space") },
                onUp = { bridge.moveCursorUp() },
                onDown = { bridge.moveCursorDown() },
                onLongPress = if (uiState.isSttEnabled && prefs.spaceLongPressVoice) ({ bridge.toggleVoice() }) else null,
                onPress = { bridge.pressSound("space") },
                onRelease = { bridge.releaseSound("space") },
            )

            JiancaiKeyCap(
                modifier = Modifier.weight(246f),
                centerLabel = "0",
                centerFontSize = 23.sp,
                showPressBubble = prefs.showPressBubble,
                showHints = prefs.showSwipeHints,
                upText = "零",
                leftText = "◀",
                rightText = "▶",
                longPressItems = listOf("⁰", "⑩", "⑽", "Ⅹ", "㈩", "❿", "㊉", "₀"),
                onTap = { onKeyPress("0") },
                onUp = { bridge.commitText("零") },
                onLeft = { bridge.moveCursorLeft() },
                onRight = { bridge.moveCursorRight() },
                onLongPressSelect = { bridge.commitText(it) },
                onPress = { bridge.pressSound("0") },
                onRelease = { bridge.releaseSound("0") },
            )

            JiancaiKeyCap(
                modifier = Modifier.weight(246f),
                centerLabel = ".",
                centerFontSize = 24.sp,
                isSpecialKey = true,
                showPressBubble = prefs.showPressBubble,
                showHints = prefs.showSwipeHints,
                upText = ",",
                leftText = "。",
                rightText = "，",
                longPressItems = listOf("%", "№", "#", "*", "¥", "︰", "$", "@", "\\", "&", "/", "‰"),
                onTap = { bridge.commitText(".") },
                onUp = { bridge.commitText(",") },
                onLeft = { bridge.commitText("。") },
                onRight = { bridge.commitText("，") },
                onLongPressSelect = { bridge.commitText(it) },
                onPress = { bridge.pressSound(".") },
                onRelease = { bridge.releaseSound(".") },
            )

            JiancaiKeyCap(
                modifier = Modifier.weight(153f),
                centerLabel = uiState.enterKeyText,
                centerIconName = "enter_num",
                centerIconHeight = 24.dp,
                isSpecialKey = true,
                onTap = { onKeyPress("enter") },
                onLeft = { bridge.newline() },
                onPress = { bridge.pressSound("enter") },
                onRelease = { bridge.releaseSound("enter") },
            )
        }
    }
}
