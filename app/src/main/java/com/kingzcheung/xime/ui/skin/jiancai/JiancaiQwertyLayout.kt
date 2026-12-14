package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.ui.keyboard.KeyboardCallbacks
import com.kingzcheung.xime.viewmodel.KeyboardUiState
import com.kingzcheung.xime.viewmodel.KeyboardViewModel
import com.kingzcheung.xime.viewmodel.ShiftMode

@Immutable
private data class JiancaiQwertyKeySpec(
    val letter: String,
    val cnUp: String,
    val cnDown: String,
    val enUp: String = cnUp,
    val enDown: String = cnDown,
    val holdChars: List<String> = emptyList(),
    val bottomActionLabel: String? = null,
    val bottomActionId: String? = null,
)

private val ROW1_SPECS = listOf(
    JiancaiQwertyKeySpec("q", "1", "~"),
    JiancaiQwertyKeySpec("w", "2", "+"),
    JiancaiQwertyKeySpec("e", "3", "-", holdChars = listOf("E", "ē", "é", "ě", "è", "e")),
    JiancaiQwertyKeySpec("r", "4", "×"),
    JiancaiQwertyKeySpec("t", "5", "÷"),
    JiancaiQwertyKeySpec("y", "6", "/"),
    JiancaiQwertyKeySpec("u", "7", "\\", holdChars = listOf("U", "ū", "ú", "ǔ", "ù", "u")),
    JiancaiQwertyKeySpec("i", "8", "=", holdChars = listOf("I", "ī", "í", "ǐ", "ì", "i")),
    JiancaiQwertyKeySpec("o", "9", "←", holdChars = listOf("O", "ō", "ó", "ǒ", "ò", "o")),
    JiancaiQwertyKeySpec("p", "0", "→"),
)

private val ROW2_SPECS = listOf(
    JiancaiQwertyKeySpec("a", "^", "|", holdChars = listOf("A", "ā", "á", "ǎ", "à", "a")),
    JiancaiQwertyKeySpec("s", "@", "_"),
    JiancaiQwertyKeySpec("d", "$", "￥"),
    JiancaiQwertyKeySpec("f", "#", "*"),
    JiancaiQwertyKeySpec("g", "&", "•"),
    JiancaiQwertyKeySpec("h", "《", "（）", enUp = "<", enDown = "()"),
    JiancaiQwertyKeySpec("j", "》", "“”", enUp = ">", enDown = "\"\""),
    JiancaiQwertyKeySpec("k", "！", "、", enUp = "!", enDown = "、"),
    JiancaiQwertyKeySpec("l", "？", "‘", enUp = "?", enDown = "'"),
)

private val ROW3_SPECS = listOf(
    JiancaiQwertyKeySpec("z", "%", "全选", bottomActionLabel = "全选", bottomActionId = "select_all"),
    JiancaiQwertyKeySpec("x", "{", "剪切", bottomActionLabel = "剪切", bottomActionId = "cut"),
    JiancaiQwertyKeySpec("c", "}", "复制", bottomActionLabel = "复制", bottomActionId = "copy"),
    JiancaiQwertyKeySpec(
        "v",
        "【",
        "粘贴",
        enUp = "[",
        holdChars = listOf("V", "ǖ", "ǘ", "ǚ", "ǜ", "v"),
        bottomActionLabel = "粘贴",
        bottomActionId = "paste",
    ),
    JiancaiQwertyKeySpec("b", "】", "历史", enUp = "]", bottomActionLabel = "历史", bottomActionId = "clipboard"),
    JiancaiQwertyKeySpec(
        "n",
        "：",
        "段首",
        enUp = ":",
        holdChars = listOf("N", "ń", "ň", "n"),
        bottomActionLabel = "段首",
        bottomActionId = "home",
    ),
    JiancaiQwertyKeySpec("m", "；", "段尾", enUp = ";", bottomActionLabel = "段尾", bottomActionId = "end"),
)

/**
 * 简彩 26 键布局（严格对照 port/def_26.ini & port/en_26.ini）：
 * - 第一行 10 键（Q~P，1~0 / 符号）
 * - 第二行 9 键错位（A~L，左右各让出 30/1040 缩进）
 * - 第三行 Shift(139) + Z~M(7×109，下滑全选/剪切/复制/粘贴/历史/段首/段尾) + 退格(138)
 * - 第四行 123(139) | Ch/En(109) | </>(109) | 空格(327) | ，/.(109) | 回车(247)
 */
@Composable
internal fun JiancaiQwertyLayout(
    uiState: KeyboardUiState,
    viewModel: KeyboardViewModel,
    callbacks: KeyboardCallbacks,
    bridge: JiancaiActionBridge,
    candidateState: State<CandidateState>,
    isAsciiMode: Boolean,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shiftMode by viewModel.shiftMode.collectAsStateWithLifecycle()
    val isShifted = shiftMode.isShifted
    val isComposingChinese by remember(candidateState, isAsciiMode) {
        derivedStateOf {
            !isAsciiMode && candidateState.value.let { it.isComposing || it.inputText.isNotEmpty() }
        }
    }
    var lastShiftTapMs by remember { mutableLongStateOf(0L) }

    fun dispatchLetter(spec: JiancaiQwertyKeySpec) {
        onKeyPress(spec.letter)
    }

    fun dispatchDown(spec: JiancaiQwertyKeySpec) {
        when (spec.bottomActionId) {
            "clipboard" -> bridge.openClipboard()
            null -> bridge.commitText(if (isAsciiMode) spec.enDown else spec.cnDown)
            else -> bridge.editing(spec.bottomActionId)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        val rowHeightDp = maxHeight / 4
        val showHints = rowHeightDp >= 42.dp
        val letterFontSize = (rowHeightDp.value * 0.44f).coerceIn(13f, 21f).sp
        val hintFontSize = (rowHeightDp.value * 0.19f).coerceIn(8f, 10f).sp
        val actionHintSize = (rowHeightDp.value * 0.17f).coerceIn(7.5f, 9f).sp
        val iconScale = (rowHeightDp.value / 54f).coerceIn(0.68f, 1f)

        Column(modifier = Modifier.fillMaxSize()) {
        // 第 1 行：Q ~ P（10 键等宽 104）
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            ROW1_SPECS.forEach { spec ->
                val upVal = if (isAsciiMode) spec.enUp else spec.cnUp
                val downVal = if (isAsciiMode) spec.enDown else spec.cnDown
                val displayChar = spec.letter.uppercase()
                JiancaiKeyCap(
                    modifier = Modifier.weight(104f),
                    centerLabel = displayChar,
                    centerFontSize = letterFontSize,
                    topHint = upVal,
                    bottomHint = downVal,
                    topHintSize = hintFontSize,
                    bottomHintSize = hintFontSize,
                    showHints = showHints,
                    showPressBubble = true,
                    longPressItems = spec.holdChars,
                    longPressCenterItems = if (isShifted) listOf(spec.letter.uppercase(), spec.letter.lowercase())
                    else listOf(spec.letter.lowercase(), spec.letter.uppercase()),
                    onTap = { dispatchLetter(spec) },
                    onUp = { bridge.commitText(upVal) },
                    onDown = { bridge.commitText(downVal) },
                    onLongPressSelect = { selected -> bridge.commitText(selected) },
                    onPress = { bridge.pressSound(spec.letter) },
                    onRelease = { bridge.releaseSound(spec.letter) },
                )
            }
        }

        // 第 2 行：A ~ L（两侧缩进 30，9 键各 109，共 1041）
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Spacer(modifier = Modifier.weight(30f))
            ROW2_SPECS.forEach { spec ->
                val upVal = if (isAsciiMode) spec.enUp else spec.cnUp
                val downVal = if (isAsciiMode) spec.enDown else spec.cnDown
                val displayChar = spec.letter.uppercase()
                JiancaiKeyCap(
                    modifier = Modifier.weight(109f),
                    centerLabel = displayChar,
                    centerFontSize = letterFontSize,
                    topHint = upVal,
                    bottomHint = downVal,
                    topHintSize = hintFontSize,
                    bottomHintSize = hintFontSize,
                    showHints = showHints,
                    showPressBubble = true,
                    longPressItems = spec.holdChars,
                    longPressCenterItems = if (isShifted) listOf(spec.letter.uppercase(), spec.letter.lowercase())
                    else listOf(spec.letter.lowercase(), spec.letter.uppercase()),
                    onTap = { dispatchLetter(spec) },
                    onUp = { bridge.commitText(upVal) },
                    onDown = { bridge.commitText(downVal) },
                    onLongPressSelect = { selected -> bridge.commitText(selected) },
                    onPress = { bridge.pressSound(spec.letter) },
                    onRelease = { bridge.releaseSound(spec.letter) },
                )
            }
            Spacer(modifier = Modifier.weight(30f))
        }

        // 第 3 行：Shift/Esc(139) + Z~M(7×109) + Backspace(138)
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (isComposingChinese) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(139f),
                    centerLabel = "Esc",
                    centerTextColor = JiancaiTokens.EscGreen,
                    centerFontSize = 15.sp,
                    centerFontWeight = FontWeight.Medium,
                    isSpecialKey = true,
                    onTap = { bridge.clearAll() },
                    onPress = { bridge.pressSound("esc") },
                    onRelease = { bridge.releaseSound("esc") },
                )
            } else {
                val shiftIcon = when (shiftMode) {
                    ShiftMode.OFF -> "shift_lower"
                    ShiftMode.SINGLE -> "shift_single"
                    ShiftMode.CAPS, ShiftMode.HELD -> "shift_caps"
                }
                JiancaiKeyCap(
                    modifier = Modifier.weight(139f),
                    centerLabel = "Shift",
                    centerIconName = shiftIcon,
                    centerIconHeight = (19f * iconScale).dp,
                    isSpecialKey = true,
                    isHighlighted = shiftMode == ShiftMode.CAPS || shiftMode == ShiftMode.HELD,
                    upText = "↑",
                    downText = "↓",
                    onTap = {
                        val now = android.os.SystemClock.uptimeMillis()
                        if (now - lastShiftTapMs <= 360L && shiftMode == ShiftMode.SINGLE) {
                            lastShiftTapMs = 0L
                            onKeyPress("shift_caps")
                        } else {
                            lastShiftTapMs = now
                            onKeyPress("shift")
                        }
                    },
                    onUp = { bridge.moveCursorUp() },
                    onDown = { bridge.moveCursorDown() },
                    onLongPress = { onKeyPress("shift_caps") },
                    onPress = { bridge.pressSound("shift") },
                    onRelease = { bridge.releaseSound("shift") },
                )
            }

            ROW3_SPECS.forEach { spec ->
                val upVal = if (isAsciiMode) spec.enUp else spec.cnUp
                val downLabel = spec.bottomActionLabel ?: if (isAsciiMode) spec.enDown else spec.cnDown
                val displayChar = spec.letter.uppercase()
                JiancaiKeyCap(
                    modifier = Modifier.weight(109f),
                    centerLabel = displayChar,
                    centerFontSize = letterFontSize,
                    topHint = upVal,
                    bottomHint = downLabel,
                    topHintSize = hintFontSize,
                    bottomHintSize = if (spec.bottomActionLabel != null) actionHintSize else hintFontSize,
                    showHints = showHints,
                    showPressBubble = true,
                    longPressItems = spec.holdChars,
                    longPressCenterItems = if (isShifted) listOf(spec.letter.uppercase(), spec.letter.lowercase())
                    else listOf(spec.letter.lowercase(), spec.letter.uppercase()),
                    onTap = { dispatchLetter(spec) },
                    onUp = { bridge.commitText(upVal) },
                    onDown = { dispatchDown(spec) },
                    onLongPressSelect = { selected -> bridge.commitText(selected) },
                    onPress = { bridge.pressSound(spec.letter) },
                    onRelease = { bridge.releaseSound(spec.letter) },
                )
            }

            JiancaiDeleteKey(
                modifier = Modifier.weight(138f),
                onDelete = { onKeyPress("delete") },
                onLeft = { bridge.clearAll() },
                onUp = { bridge.selectAll() },
                onPress = { bridge.pressSound("delete") },
                onRelease = { bridge.releaseSound("delete") },
            )
        }

        // 第 4 行（底排）：123/'(139) | En/Ch(109) | </>(109) | 空格(327) | ，/.(109) | 回车(247)
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (isComposingChinese) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(139f),
                    centerLabel = "'",
                    centerTextColor = JiancaiTokens.SplitOrange,
                    centerFontSize = (22f * iconScale).coerceAtLeast(15f).sp,
                    centerFontWeight = FontWeight.Bold,
                    isSpecialKey = true,
                    showHints = showHints,
                    upText = "段首",
                    onTap = { onKeyPress("'") },
                    onUp = { bridge.paragraphHome() },
                    onPress = { bridge.pressSound("'") },
                    onRelease = { bridge.releaseSound("'") },
                )
            } else {
                JiancaiKeyCap(
                    modifier = Modifier.weight(139f),
                    centerLabel = "123",
                    centerIconName = "num_123",
                    centerIconHeight = (16f * iconScale).dp,
                    isSpecialKey = true,
                    showHints = showHints,
                    upText = "段首",
                    onTap = { bridge.openNumber() },
                    onUp = { bridge.paragraphHome() },
                    onPress = { bridge.pressSound("number") },
                    onRelease = { bridge.releaseSound("number") },
                )
            }

            JiancaiKeyCap(
                modifier = Modifier.weight(109f),
                centerLabel = if (isAsciiMode) "Ch" else "En",
                centerIconName = if (isAsciiMode) "lang_ch" else "lang_en",
                centerIconHeight = (16f * iconScale).dp,
                isSpecialKey = true,
                showHints = showHints,
                upText = "段尾",
                onTap = { bridge.toggleChineseEnglish() },
                onUp = { bridge.paragraphEnd() },
                onLongPress = { bridge.openSchemaList() },
                onPress = { bridge.pressSound("ime_switch") },
                onRelease = { bridge.releaseSound("ime_switch") },
            )

            JiancaiKeyCap(
                modifier = Modifier.weight(109f),
                centerLabel = "</>",
                centerIconName = "sym_code",
                centerIconHeight = (16f * iconScale).dp,
                isSpecialKey = false,
                showHints = showHints,
                upText = "表情",
                onTap = { bridge.openSymbol() },
                onUp = { bridge.openEmoji() },
                onPress = { bridge.pressSound("symbol") },
                onRelease = { bridge.releaseSound("symbol") },
            )

            JiancaiSpaceKey(
                modifier = Modifier.weight(327f),
                isEnglish = isAsciiMode,
                onTap = { onKeyPress("space") },
                onSwipeUp = if (isAsciiMode) ({ bridge.showImePicker() }) else null,
                onCursorMove = callbacks.onCursorMove,
                onLongPressVoice = if (uiState.isSttEnabled) ({ bridge.toggleVoice() }) else null,
                onPress = { bridge.pressSound("space") },
                onRelease = { bridge.releaseSound("space") },
            )

            val punctCenter = if (isAsciiMode) "." else "，"
            val punctUp = if (isAsciiMode) "," else "。"
            val punctLeft = if (isAsciiMode) "，" else ","
            val punctRight = if (isAsciiMode) "。" else "."
            JiancaiKeyCap(
                modifier = Modifier.weight(109f),
                centerLabel = punctCenter,
                centerIconName = if (isAsciiMode) "punct_dot" else "punct_comma",
                centerIconHeight = (14f * iconScale).dp,
                isSpecialKey = false,
                showHints = showHints,
                upText = punctUp,
                leftText = punctLeft,
                rightText = punctRight,
                onTap = { bridge.commitText(punctCenter) },
                onUp = { bridge.commitText(punctUp) },
                onLeft = { bridge.commitText(punctLeft) },
                onRight = { bridge.commitText(punctRight) },
                onPress = { bridge.pressSound(punctCenter) },
                onRelease = { bridge.releaseSound(punctCenter) },
            )

            JiancaiKeyCap(
                modifier = Modifier.weight(247f),
                centerLabel = uiState.enterKeyText,
                centerIconName = "enter_send",
                centerIconHeight = (24f * iconScale).dp,
                isSpecialKey = true,
                upText = "收起",
                leftText = "换行",
                onTap = { onKeyPress("enter") },
                onUp = { bridge.hideKeyboard() },
                onLeft = { bridge.newline() },
                onPress = { bridge.pressSound("enter") },
                onRelease = { bridge.releaseSound("enter") },
            )
        }
        }
    }
}
