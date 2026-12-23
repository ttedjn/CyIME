package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.rime.T9InputController
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.ui.keyboard.KeyboardCallbacks
import com.kingzcheung.xime.ui.keyboard.LocalKeyboardInputPreferences
import com.kingzcheung.xime.ui.keyboard.SideSymbolTarget
import com.kingzcheung.xime.ui.keyboard.t9Delete
import com.kingzcheung.xime.viewmodel.KeyboardUiState

@Immutable
private data class JiancaiT9DigitSpec(
    val digit: String,
    val centerDisplay: String,
    val leftLetter: String?,
    val centerLetter: String?,
    val rightLetter: String?,
    val downLetter: String?,
    val downActionId: String? = null,
    val downSymbol: String? = null,
    val flickItems: List<String>,
)

private val T9_GRID_SPECS = listOf(
    listOf(
        JiancaiT9DigitSpec("1", "分词", null, null, null, null, downSymbol = "（）", flickItems = listOf("1", "'")),
        JiancaiT9DigitSpec("2", "ABC", "a", "b", "c", null, downActionId = "clipboard", flickItems = listOf("a", "b", "c", "2")),
        JiancaiT9DigitSpec("3", "DEF", "d", "e", "f", null, downSymbol = "“”", flickItems = listOf("d", "e", "f", "3")),
    ),
    listOf(
        JiancaiT9DigitSpec("4", "GHI", "g", "h", "i", null, downActionId = "select_all", flickItems = listOf("g", "h", "i", "4")),
        JiancaiT9DigitSpec("5", "JKL", "j", "k", "l", null, downActionId = "cut", flickItems = listOf("j", "k", "l", "5")),
        JiancaiT9DigitSpec("6", "MNO", "m", "n", "o", null, downActionId = "copy", flickItems = listOf("m", "n", "o", "6")),
    ),
    listOf(
        JiancaiT9DigitSpec("7", "PQRS", "p", "q", "r", "s", flickItems = listOf("p", "q", "r", "s", "7")),
        JiancaiT9DigitSpec("8", "TUV", "t", "u", "v", null, downActionId = "paste", flickItems = listOf("t", "u", "v", "8")),
        JiancaiT9DigitSpec("9", "WXYZ", "w", "x", "y", "z", flickItems = listOf("w", "x", "y", "z", "9")),
    ),
)

private val T9_SIDE_SYMBOLS = listOf("？", "！", "、", "@", "#", "：", "；", "…")

/**
 * 简彩 9 键布局（严格对照 port/def_9.ini & port/en_9.ini，像素比例 891 : 153）：
 * - 左侧主区（891）：
 *   - 上 3 行：左列标点/音节栏(153) + 中间 3×3 九宫格(738，含自由拂动与编辑下滑)
 *   - 第 4 行：
 *     中文模式：123(153) | Ch(140) | ！(93) | 空格(272) | ？(93) | </>(140)
 *     英文模式：123(153) | En(160) | 空格(418) | </>(160)
 * - 右侧功能列（153）：
 *   - 退格(1行) | 清空/重输(1行) | 竖排大回车(2行)
 */
@Composable
internal fun JiancaiT9Layout(
    uiState: KeyboardUiState,
    controller: T9InputController,
    callbacks: KeyboardCallbacks,
    bridge: JiancaiActionBridge,
    candidateState: State<CandidateState>,
    isEnglish: Boolean,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
    prefs: JiancaiPrefsState = JiancaiPrefsState(),
) {
    val fontFamily = rememberJiancaiFont()
    val sideSymbols = LocalKeyboardInputPreferences.current.symbolsFor(SideSymbolTarget.T9) ?: T9_SIDE_SYMBOLS
    val options = controller.firstOptions
    val selectedOption = controller.selectedOption
    val isComposingDigits = options.isNotEmpty() || controller.inputBuffer.isNotEmpty()

    val flickLetter = remember(isEnglish, callbacks, controller, onKeyPress) {
        { letter: String ->
            if (isEnglish) {
                onKeyPress(letter)
            } else if (callbacks.onPreeditKeyInput?.invoke(letter) != true && !controller.onLetterFlicked(letter)) {
                onKeyPress(letter)
            }
        }
    }

    val tapDigit = remember(isEnglish, callbacks, controller, onKeyPress) {
        { digit: String ->
            if (isEnglish) {
                onKeyPress(digit)
            } else if (digit == "1") {
                if (callbacks.onPreeditKeyInput?.invoke("1") != true) {
                    controller.onDigitPressed("1", callbacks.onT9CommitIdleOne)
                }
            } else {
                if (callbacks.onPreeditKeyInput?.invoke(digit) != true) {
                    controller.onDigitPressed(digit)
                }
            }
        }
    }

    val dispatchDown = remember(flickLetter, bridge) {
        { spec: JiancaiT9DigitSpec ->
            when {
                spec.downLetter != null -> flickLetter(spec.downLetter)
                spec.downActionId == "clipboard" -> bridge.openClipboard()
                spec.downActionId != null -> bridge.editing(spec.downActionId)
                spec.downSymbol != null -> bridge.commitText(spec.downSymbol)
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        // ── 左+中主区域（891） ──
        Column(modifier = Modifier.weight(891f).fillMaxHeight()) {
            // 上 3 行：左列 + 九宫格
            Row(modifier = Modifier.fillMaxWidth().weight(3f)) {
                // 左列（153）
                Box(
                    modifier = Modifier
                        .weight(153f)
                        .fillMaxHeight()
                        .padding(JiancaiTokens.KeyPadding)
                        .clip(RoundedCornerShape(JiancaiTokens.KeyCornerRadius))
                        .background(JiancaiTokens.KeySpecialBg),
                ) {
                    if (isComposingDigits && options.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 3.dp),
                        ) {
                            options.forEach { opt ->
                                val isSelected = selectedOption?.pinyin == opt.pinyin && selectedOption.digitLength == opt.digitLength
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .clickable {
                                            bridge.pressSound("t9_opt")
                                            controller.onChoiceSelected(opt)
                                        }
                                        .background(if (isSelected) JiancaiTokens.KeyPressedBg.copy(alpha = 0.25f) else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = opt.label,
                                        color = if (isSelected) JiancaiTokens.CandidateHighlightPink else JiancaiTokens.TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                        fontFamily = fontFamily,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 3.dp),
                        ) {
                            sideSymbols.forEach { sym ->
                                val fontSize = when {
                                    sym.length <= 2 -> 16.sp
                                    sym.length <= 4 -> 13.sp
                                    else -> 11.5.sp
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .clickable {
                                            bridge.pressSound(sym)
                                            bridge.commitText(sym)
                                        }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = sym,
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
                }

                // 中间 3×3 九宫格（738 = 3×246）
                Column(modifier = Modifier.weight(738f).fillMaxHeight()) {
                    T9_GRID_SPECS.forEach { rowSpecs ->
                        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            rowSpecs.forEach { spec ->
                                JiancaiT9DigitKey(
                                    spec = spec,
                                    showHints = prefs.showSwipeHints,
                                    bridge = bridge,
                                    tapDigit = tapDigit,
                                    flickLetter = flickLetter,
                                    dispatchDown = dispatchDown,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // 底排（891）
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(153f),
                    centerLabel = "123",
                    centerIconName = "num_123",
                    centerIconHeight = 16.dp,
                    isSpecialKey = true,
                    showHints = prefs.showSwipeHints,
                    upText = "段首",
                    onTap = remember(bridge) { { bridge.openNumber() } },
                    onUp = remember(bridge) { { _: String -> bridge.paragraphHome() } },
                    onPress = remember(bridge) { { bridge.pressSound("number") } },
                    onRelease = remember(bridge) { { bridge.releaseSound("number") } },
                )

                JiancaiKeyCap(
                    modifier = Modifier.weight(if (isEnglish) 160f else 140f),
                    centerLabel = if (isEnglish) "En" else "Ch",
                    centerIconName = if (isEnglish) "lang_en" else "lang_ch",
                    centerIconHeight = 16.dp,
                    isSpecialKey = true,
                    showHints = prefs.showSwipeHints,
                    upText = "段尾",
                    onTap = remember(bridge) { { bridge.toggleChineseEnglish() } },
                    onUp = remember(bridge) { { _: String -> bridge.paragraphEnd() } },
                    onLongPress = remember(bridge) { { bridge.openSchemaList() } },
                    onPress = remember(bridge) { { bridge.pressSound("ime_switch") } },
                    onRelease = remember(bridge) { { bridge.releaseSound("ime_switch") } },
                )

                if (!isEnglish) {
                    JiancaiKeyCap(
                        modifier = Modifier.weight(93f),
                        centerLabel = "！",
                        centerIconName = "punct_bang",
                        centerIconHeight = 16.dp,
                        isSpecialKey = false,
                        showHints = prefs.showSwipeHints,
                        upText = ",",
                        onTap = remember(bridge) { { bridge.commitText("！") } },
                        onUp = remember(bridge) { { _: String -> bridge.commitText(",") } },
                        onPress = remember(bridge) { { bridge.pressSound("!") } },
                        onRelease = remember(bridge) { { bridge.releaseSound("!") } },
                    )
                }

                JiancaiT9SpaceKey(
                    modifier = Modifier.weight(if (isEnglish) 418f else 272f),
                    candidateState = candidateState,
                    isEnglish = isEnglish,
                    isSttEnabled = uiState.isSttEnabled,
                    prefs = prefs,
                    callbacks = callbacks,
                    bridge = bridge,
                    onKeyPress = onKeyPress,
                )

                if (!isEnglish) {
                    JiancaiKeyCap(
                        modifier = Modifier.weight(93f),
                        centerLabel = "？",
                        centerIconName = "punct_qmark",
                        centerIconHeight = 16.dp,
                        isSpecialKey = false,
                        showHints = prefs.showSwipeHints,
                        upText = ".",
                        onTap = remember(bridge) { { bridge.commitText("？") } },
                        onUp = remember(bridge) { { _: String -> bridge.commitText(".") } },
                        onPress = remember(bridge) { { bridge.pressSound("?") } },
                        onRelease = remember(bridge) { { bridge.releaseSound("?") } },
                    )
                }

                JiancaiKeyCap(
                    modifier = Modifier.weight(if (isEnglish) 160f else 140f),
                    centerLabel = "</>",
                    centerIconName = "sym_code",
                    centerIconHeight = 16.dp,
                    isSpecialKey = true,
                    showHints = prefs.showSwipeHints,
                    upText = "表情",
                    leftText = "面板",
                    onTap = remember(bridge) { { bridge.openSymbol() } },
                    onUp = remember(bridge) { { _: String -> bridge.openEmoji() } },
                    onLeft = remember(bridge) { { bridge.openBaiduPanel() } },
                    onPress = remember(bridge) { { bridge.pressSound("symbol") } },
                    onRelease = remember(bridge) { { bridge.releaseSound("symbol") } },
                )
            }
        }

        // ── 右侧功能列（153）：退格(1) + 清空(1) + 竖排大回车(2) ──
        Column(modifier = Modifier.weight(153f).fillMaxHeight()) {
            JiancaiDeleteKey(
                modifier = Modifier.fillMaxWidth().weight(1f),
                onDelete = remember(isEnglish, controller, callbacks, onKeyPress) {
                    {
                        if (isEnglish) onKeyPress("delete")
                        else t9Delete(controller, callbacks, onKeyPress)
                    }
                },
                onLeft = remember(bridge) { { bridge.commitText("（）") } },
                onUp = remember(bridge) { { bridge.selectAll() } },
                onPress = remember(bridge) { { bridge.pressSound("delete") } },
                onRelease = remember(bridge) { { bridge.releaseSound("delete") } },
            )

            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(1f),
                centerLabel = "重输",
                centerIconName = "clear_x",
                centerIconHeight = 16.dp,
                isSpecialKey = true,
                showHints = prefs.showSwipeHints,
                upText = "剪切",
                downText = "粘贴",
                leftText = "“”",
                onTap = remember(bridge) { { bridge.clearAll() } },
                onUp = remember(bridge) { { _: String -> bridge.cut() } },
                onDown = remember(bridge) { { _: String -> bridge.paste() } },
                onLeft = remember(bridge) { { bridge.commitText("“”") } },
                onPress = remember(bridge) { { bridge.pressSound("clear") } },
                onRelease = remember(bridge) { { bridge.releaseSound("clear") } },
            )

            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(2f),
                centerLabel = uiState.enterKeyText,
                centerIconName = "enter_send",
                centerIconHeight = 28.dp,
                isSpecialKey = true,
                showHints = prefs.showSwipeHints,
                upText = "历史",
                leftText = "换行",
                onTap = remember(onKeyPress) { { onKeyPress("enter") } },
                onUp = remember(bridge) { { _: String -> bridge.openClipboard() } },
                onLeft = remember(bridge) { { bridge.newline() } },
                onPress = remember(bridge) { { bridge.pressSound("enter") } },
                onRelease = remember(bridge) { { bridge.releaseSound("enter") } },
            )
        }
    }
}

@Composable
private fun JiancaiT9DigitKey(
    spec: JiancaiT9DigitSpec,
    showHints: Boolean,
    bridge: JiancaiActionBridge,
    tapDigit: (String) -> Unit,
    flickLetter: (String) -> Unit,
    dispatchDown: (JiancaiT9DigitSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    val downLabel = remember(spec) {
        spec.downLetter?.uppercase() ?: when (spec.downActionId) {
            "clipboard" -> "历史"
            "select_all" -> "全选"
            "cut" -> "剪切"
            "copy" -> "复制"
            "paste" -> "粘贴"
            else -> spec.downSymbol
        }
    }
    val leftText = remember(spec) { spec.leftLetter?.uppercase() }
    val rightText = remember(spec) { spec.rightLetter?.uppercase() }
    JiancaiKeyCap(
        modifier = modifier,
        centerLabel = spec.centerDisplay,
        centerFontSize = if (spec.digit == "1") 16.sp else 18.sp,
        topHint = spec.digit,
        bottomHint = if (spec.downActionId != null) downLabel else null,
        showHints = showHints,
        freeDirection = true,
        upText = spec.digit,
        downText = downLabel,
        leftText = leftText,
        rightText = rightText,
        longPressItems = spec.flickItems,
        onTap = remember(spec, tapDigit) { { tapDigit(spec.digit) } },
        onUp = remember(spec, bridge) { { _: String -> bridge.commitText(spec.digit) } },
        onDown = remember(spec, downLabel, dispatchDown) {
            if (downLabel != null) ({ _: String -> dispatchDown(spec) }) else null
        },
        onLeft = remember(spec, flickLetter) {
            spec.leftLetter?.let { l -> { flickLetter(l) } }
        },
        onRight = remember(spec, flickLetter) {
            spec.rightLetter?.let { r -> { flickLetter(r) } }
        },
        onLongPressSelect = remember(bridge, flickLetter) {
            { chosen: String ->
                if (chosen in "0".."9") bridge.commitText(chosen)
                else flickLetter(chosen.lowercase())
            }
        },
        onPress = remember(spec, bridge) { { bridge.pressSound(spec.digit) } },
        onRelease = remember(spec, bridge) { { bridge.releaseSound(spec.digit) } },
    )
}

/**
 * 将 `candidateState.value` 读取下沉到九键空格微组件内，避免打字/候选变化时重排其余 17 个九键按键。
 */
@Composable
private fun JiancaiT9SpaceKey(
    candidateState: State<CandidateState>,
    isEnglish: Boolean,
    isSttEnabled: Boolean,
    prefs: JiancaiPrefsState,
    callbacks: KeyboardCallbacks,
    bridge: JiancaiActionBridge,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val typing by remember(candidateState) {
        derivedStateOf {
            candidateState.value.let { it.isComposing || it.inputText.isNotEmpty() || it.preeditText.isNotEmpty() }
        }
    }
    JiancaiSpaceKey(
        modifier = modifier,
        isEnglish = isEnglish,
        topHint = if (prefs.showSwipeHints) "0" else null,
        onTap = remember(onKeyPress) { { onKeyPress("space") } },
        onSwipeUp = remember(typing, bridge) {
            if (!typing) ({ bridge.commitText("0") }) else null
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
}
