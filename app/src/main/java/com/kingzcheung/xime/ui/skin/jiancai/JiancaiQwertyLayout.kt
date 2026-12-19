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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingzcheung.xime.service.CandidateState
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
 * - 26 个字母键使用百度皮肤原版 `en26d_n` / `en26dd_n` 图集与 `84/140=0.60` 高度比例；
 * - 将 `candidateState` 与 `shiftMode` 的状态读取下沉到左侧 Esc/Shift 与底栏左下角两个微组件，
 *   确保开始打字、选词、切大小写时其余 28 个键零重组。
 */
@Composable
internal fun JiancaiQwertyLayout(
    session: JiancaiSkinSession,
    enterKeyText: String,
    isSttEnabled: Boolean,
    candidateState: State<CandidateState>,
    isAsciiMode: Boolean,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bridge = session.bridge
    val viewModel = session.viewModel
    val callbacks = session.callbacks
    val prefs = session.prefs
    val shiftModeState = viewModel.shiftMode.collectAsStateWithLifecycle()
    val dispatchDown = remember(bridge, isAsciiMode) {
        { spec: JiancaiQwertyKeySpec ->
            when (spec.bottomActionId) {
                "clipboard" -> bridge.openClipboard()
                null -> bridge.commitText(if (isAsciiMode) spec.enDown else spec.cnDown)
                else -> bridge.editing(spec.bottomActionId)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        val rowHeightDp = maxHeight / 4
        val showHints = prefs.showSwipeHints && rowHeightDp >= 42.dp
        val showPressBubble = prefs.showPressBubble
        val letterTileHeight = (rowHeightDp * 0.60f).coerceIn(20.dp, 36.dp)
        val letterFontSize = (rowHeightDp.value * 0.44f).coerceIn(13f, 21f).sp
        val hintFontSize = (rowHeightDp.value * 0.19f).coerceIn(8f, 10f).sp
        val actionHintSize = (rowHeightDp.value * 0.17f).coerceIn(7.5f, 9f).sp
        val iconScale = (rowHeightDp.value / 54f).coerceIn(0.68f, 1f)

        Column(modifier = Modifier.fillMaxSize()) {
            // 第 1 行：Q ~ P（10 键等宽 104）
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                ROW1_SPECS.forEach { spec ->
                    JiancaiQwertyLetterKey(
                        spec = spec,
                        isAsciiMode = isAsciiMode,
                        shiftModeState = shiftModeState,
                        bridge = bridge,
                        onKeyPress = onKeyPress,
                        onDownAction = dispatchDown,
                        letterTileHeight = letterTileHeight,
                        letterFontSize = letterFontSize,
                        topHintSize = hintFontSize,
                        bottomHintSize = hintFontSize,
                        showHints = showHints,
                        showPressBubble = showPressBubble,
                        modifier = Modifier.weight(104f),
                    )
                }
            }

            // 第 2 行：A ~ L（两侧缩进 30，9 键各 109，共 1041）
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Spacer(modifier = Modifier.weight(30f))
                ROW2_SPECS.forEach { spec ->
                    JiancaiQwertyLetterKey(
                        spec = spec,
                        isAsciiMode = isAsciiMode,
                        shiftModeState = shiftModeState,
                        bridge = bridge,
                        onKeyPress = onKeyPress,
                        onDownAction = dispatchDown,
                        letterTileHeight = letterTileHeight,
                        letterFontSize = letterFontSize,
                        topHintSize = hintFontSize,
                        bottomHintSize = hintFontSize,
                        showHints = showHints,
                        showPressBubble = showPressBubble,
                        modifier = Modifier.weight(109f),
                    )
                }
                Spacer(modifier = Modifier.weight(30f))
            }

            // 第 3 行：Shift/Esc(139) + Z~M(7×109) + Backspace(138)
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiLeftShiftOrEscKey(
                    viewModel = viewModel,
                    candidateState = candidateState,
                    bridge = bridge,
                    isAsciiMode = isAsciiMode,
                    iconScale = iconScale,
                    morphOnComposing = prefs.composingMorphLeftKeys,
                    cycleOnTap = prefs.shiftCycleOnTap,
                    onKeyPress = onKeyPress,
                    modifier = Modifier.weight(139f),
                )

                ROW3_SPECS.forEach { spec ->
                    JiancaiQwertyLetterKey(
                        spec = spec,
                        isAsciiMode = isAsciiMode,
                        shiftModeState = shiftModeState,
                        bridge = bridge,
                        onKeyPress = onKeyPress,
                        onDownAction = dispatchDown,
                        letterTileHeight = letterTileHeight,
                        letterFontSize = letterFontSize,
                        topHintSize = hintFontSize,
                        bottomHintSize = if (spec.bottomActionLabel != null) actionHintSize else hintFontSize,
                        showHints = showHints,
                        showPressBubble = showPressBubble,
                        modifier = Modifier.weight(109f),
                    )
                }

                JiancaiDeleteKey(
                    modifier = Modifier.weight(138f),
                    onDelete = remember(onKeyPress) { { onKeyPress("delete") } },
                    onLeft = remember(bridge) { { bridge.clearAll() } },
                    onUp = remember(bridge) { { bridge.selectAll() } },
                    onPress = remember(bridge) { { bridge.pressSound("delete") } },
                    onRelease = remember(bridge) { { bridge.releaseSound("delete") } },
                )
            }

            // 第 4 行（底排）：123/'(139) | En/Ch(109) | </>(109) | 空格(327) | ，/.(109) | 回车(247)
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiBottomLeftModeKey(
                    candidateState = candidateState,
                    bridge = bridge,
                    isAsciiMode = isAsciiMode,
                    iconScale = iconScale,
                    showHints = showHints,
                    morphOnComposing = prefs.composingMorphLeftKeys,
                    onKeyPress = onKeyPress,
                    modifier = Modifier.weight(139f),
                )

                JiancaiKeyCap(
                    modifier = Modifier.weight(109f),
                    centerLabel = if (isAsciiMode) "Ch" else "En",
                    centerIconName = if (isAsciiMode) "lang_ch" else "lang_en",
                    centerIconHeight = (16f * iconScale).dp,
                    isSpecialKey = true,
                    showHints = showHints,
                    upText = "段尾",
                    onTap = remember(bridge) { { bridge.toggleChineseEnglish() } },
                    onUp = remember(bridge) { { bridge.paragraphEnd() } },
                    onLongPress = remember(bridge) { { bridge.openSchemaList() } },
                    onPress = remember(bridge) { { bridge.pressSound("ime_switch") } },
                    onRelease = remember(bridge) { { bridge.releaseSound("ime_switch") } },
                )

                JiancaiKeyCap(
                    modifier = Modifier.weight(109f),
                    centerLabel = "</>",
                    centerIconName = "sym_code",
                    centerIconHeight = (16f * iconScale).dp,
                    isSpecialKey = false,
                    showHints = showHints,
                    upText = "表情",
                    onTap = remember(bridge) { { bridge.openSymbol() } },
                    onUp = remember(bridge) { { bridge.openEmoji() } },
                    onPress = remember(bridge) { { bridge.pressSound("symbol") } },
                    onRelease = remember(bridge) { { bridge.releaseSound("symbol") } },
                )

                JiancaiSpaceKey(
                    modifier = Modifier.weight(327f),
                    isEnglish = isAsciiMode,
                    onTap = remember(onKeyPress) { { onKeyPress("space") } },
                    onSwipeUp = remember(isAsciiMode, bridge) {
                        if (isAsciiMode) ({ bridge.showImePicker() }) else null
                    },
                    onCursorMove = callbacks.onCursorMove,
                    onLongPressVoice = remember(isSttEnabled, prefs.spaceLongPressVoice, bridge) {
                        if (isSttEnabled && prefs.spaceLongPressVoice) ({ bridge.beginVoiceHold() }) else null
                    },
                    onVoiceHoldEnd = remember(bridge) { { bridge.endVoiceHold() } },
                    onVoiceHoldCancel = remember(bridge) { { bridge.cancelVoiceHold() } },
                    onVoiceCancelArmedChange = remember(bridge) { { bridge.updateVoiceHoldCancelArmed(it) } },
                    onPress = remember(bridge) { { bridge.pressSound("space") } },
                    onRelease = remember(bridge) { { bridge.releaseSound("space") } },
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
                    onTap = remember(bridge, punctCenter) { { bridge.commitText(punctCenter) } },
                    onUp = remember(bridge, punctUp) { { bridge.commitText(punctUp) } },
                    onLeft = remember(bridge, punctLeft) { { bridge.commitText(punctLeft) } },
                    onRight = remember(bridge, punctRight) { { bridge.commitText(punctRight) } },
                    onPress = remember(bridge, punctCenter) { { bridge.pressSound(punctCenter) } },
                    onRelease = remember(bridge, punctCenter) { { bridge.releaseSound(punctCenter) } },
                )

                JiancaiKeyCap(
                    modifier = Modifier.weight(247f),
                    centerLabel = enterKeyText,
                    centerIconName = "enter_send",
                    centerIconHeight = (24f * iconScale).dp,
                    isSpecialKey = true,
                    upText = "收起",
                    leftText = "换行",
                    onTap = remember(onKeyPress) { { onKeyPress("enter") } },
                    onUp = remember(bridge) { { bridge.hideKeyboard() } },
                    onLeft = remember(bridge) { { bridge.newline() } },
                    onPress = remember(bridge) { { bridge.pressSound("enter") } },
                    onRelease = remember(bridge) { { bridge.releaseSound("enter") } },
                )
            }
        }
    }
}

@Composable
private fun JiancaiQwertyLetterKey(
    spec: JiancaiQwertyKeySpec,
    isAsciiMode: Boolean,
    shiftModeState: State<ShiftMode>,
    bridge: JiancaiActionBridge,
    onKeyPress: (String) -> Unit,
    onDownAction: (JiancaiQwertyKeySpec) -> Unit,
    letterTileHeight: Dp,
    letterFontSize: TextUnit,
    topHintSize: TextUnit,
    bottomHintSize: TextUnit,
    showHints: Boolean,
    showPressBubble: Boolean,
    modifier: Modifier = Modifier,
) {
    val upVal = if (isAsciiMode) spec.enUp else spec.cnUp
    val downLabel = spec.bottomActionLabel ?: if (isAsciiMode) spec.enDown else spec.cnDown
    val isLowercase = isAsciiMode && shiftModeState.value == ShiftMode.OFF
    val displayChar = remember(spec.letter, isLowercase) {
        if (isLowercase) spec.letter.lowercase() else spec.letter.uppercase()
    }
    val tileChar = if (isLowercase) null else spec.letter[0]
    val centerItems = remember(spec.letter) { listOf(spec.letter.lowercase(), spec.letter.uppercase()) }
    val onTap = remember(spec.letter, onKeyPress) { { onKeyPress(spec.letter) } }
    val onUp = remember(bridge, upVal) { { _: String -> bridge.commitText(upVal) } }
    val onDown = remember(spec, onDownAction) { { _: String -> onDownAction(spec) } }
    val onLongPressSelect = remember(bridge) { { selected: String -> bridge.commitText(selected) } }
    val onPress = remember(bridge, spec.letter) { { bridge.pressSound(spec.letter) } }
    val onRelease = remember(bridge, spec.letter) { { bridge.releaseSound(spec.letter) } }

    JiancaiKeyCap(
        modifier = modifier,
        centerLabel = displayChar,
        letterTileChar = tileChar,
        letterTileHeight = letterTileHeight,
        centerFontSize = if (isLowercase) (letterFontSize.value * 1.06f).sp else letterFontSize,
        topHint = upVal,
        bottomHint = downLabel,
        topHintSize = topHintSize,
        bottomHintSize = bottomHintSize,
        showHints = showHints,
        showPressBubble = showPressBubble,
        longPressItems = spec.holdChars,
        longPressCenterItems = centerItems,
        onTap = onTap,
        onUp = onUp,
        onDown = onDown,
        onLongPressSelect = onLongPressSelect,
        onPress = onPress,
        onRelease = onRelease,
    )
}

@Composable
private fun JiancaiLeftShiftOrEscKey(
    viewModel: KeyboardViewModel,
    candidateState: State<CandidateState>,
    bridge: JiancaiActionBridge,
    isAsciiMode: Boolean,
    iconScale: Float,
    morphOnComposing: Boolean,
    cycleOnTap: Boolean,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shiftMode by viewModel.shiftMode.collectAsStateWithLifecycle()
    val isComposingChinese by remember(candidateState, isAsciiMode, morphOnComposing) {
        derivedStateOf {
            morphOnComposing && !isAsciiMode && candidateState.value.let { it.isComposing || it.inputText.isNotEmpty() }
        }
    }

    if (isComposingChinese) {
        JiancaiKeyCap(
            modifier = modifier,
            centerLabel = "Esc",
            centerTextColor = JiancaiTokens.EscGreen,
            centerFontSize = 15.sp,
            centerFontWeight = FontWeight.Medium,
            isSpecialKey = true,
            onTap = remember(bridge) { { bridge.clearAll() } },
            onPress = remember(bridge) { { bridge.pressSound("esc") } },
            onRelease = remember(bridge) { { bridge.releaseSound("esc") } },
        )
    } else {
        val shiftIcon = when (shiftMode) {
            ShiftMode.OFF -> "shift_lower"
            ShiftMode.SINGLE -> "shift_single"
            ShiftMode.CAPS, ShiftMode.HELD -> "shift_caps"
        }
        val onShiftTap = remember(cycleOnTap, shiftMode, onKeyPress) {
            {
                if (cycleOnTap) {
                    when (shiftMode) {
                        ShiftMode.OFF -> onKeyPress("shift_single")
                        ShiftMode.SINGLE -> onKeyPress("shift_caps")
                        ShiftMode.CAPS, ShiftMode.HELD -> onKeyPress("shift")
                    }
                } else {
                    onKeyPress("shift")
                }
            }
        }
        JiancaiKeyCap(
            modifier = modifier,
            centerLabel = "Shift",
            centerIconName = shiftIcon,
            centerIconHeight = (19f * iconScale).dp,
            isSpecialKey = true,
            isHighlighted = shiftMode == ShiftMode.CAPS || shiftMode == ShiftMode.HELD,
            upText = "↑",
            downText = "↓",
            onTap = onShiftTap,
            onUp = remember(bridge) { { _: String -> bridge.moveCursorUp() } },
            onDown = remember(bridge) { { _: String -> bridge.moveCursorDown() } },
            onLongPress = remember(onKeyPress) { { onKeyPress("shift_caps") } },
            onPress = remember(bridge) { { bridge.pressSound("shift") } },
            onRelease = remember(bridge) { { bridge.releaseSound("shift") } },
        )
    }
}

@Composable
private fun JiancaiBottomLeftModeKey(
    candidateState: State<CandidateState>,
    bridge: JiancaiActionBridge,
    isAsciiMode: Boolean,
    iconScale: Float,
    showHints: Boolean,
    morphOnComposing: Boolean,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isComposingChinese by remember(candidateState, isAsciiMode, morphOnComposing) {
        derivedStateOf {
            morphOnComposing && !isAsciiMode && candidateState.value.let { it.isComposing || it.inputText.isNotEmpty() }
        }
    }

    if (isComposingChinese) {
        JiancaiKeyCap(
            modifier = modifier,
            centerLabel = "'",
            centerTextColor = JiancaiTokens.SplitOrange,
            centerFontSize = (22f * iconScale).coerceAtLeast(15f).sp,
            centerFontWeight = FontWeight.Bold,
            isSpecialKey = true,
            showHints = showHints,
            upText = "段首",
            onTap = remember(onKeyPress) { { onKeyPress("'") } },
            onUp = remember(bridge) { { _: String -> bridge.paragraphHome() } },
            onPress = remember(bridge) { { bridge.pressSound("'") } },
            onRelease = remember(bridge) { { bridge.releaseSound("'") } },
        )
    } else {
        JiancaiKeyCap(
            modifier = modifier,
            centerLabel = "123",
            centerIconName = "num_123",
            centerIconHeight = (16f * iconScale).dp,
            isSpecialKey = true,
            showHints = showHints,
            upText = "段首",
            onTap = remember(bridge) { { bridge.openNumber() } },
            onUp = remember(bridge) { { _: String -> bridge.paragraphHome() } },
            onPress = remember(bridge) { { bridge.pressSound("number") } },
            onRelease = remember(bridge) { { bridge.releaseSound("number") } },
        )
    }
}
