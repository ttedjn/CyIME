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

private data class JiancaiStrokeKeySpec(
    val value: String,
    val label: String,
    val iconName: String?,
    val upDigit: String,
    val downLabel: String? = null,
    val downActionId: String? = null,
    val downCommit: String? = null,
)

private val STROKE_GRID_SPECS = listOf(
    listOf(
        JiancaiStrokeKeySpec("h", "一", "stroke_1", "1", downLabel = "（）", downCommit = "（）"),
        JiancaiStrokeKeySpec("s", "丨", "stroke_2", "2", downLabel = "历史", downActionId = "clipboard"),
        JiancaiStrokeKeySpec("p", "丿", "stroke_3", "3", downLabel = "“”", downCommit = "“”"),
    ),
    listOf(
        JiancaiStrokeKeySpec("n", "丶", "stroke_4", "4", downLabel = "全选", downActionId = "select_all"),
        JiancaiStrokeKeySpec("z", "乛", "stroke_5", "5", downLabel = "剪切", downActionId = "cut"),
        JiancaiStrokeKeySpec("*", "通配", null, "6", downLabel = "复制", downActionId = "copy"),
    ),
    listOf(
        JiancaiStrokeKeySpec("'", "分词", null, "7"),
        JiancaiStrokeKeySpec("：", "：", null, "8", downLabel = "粘贴", downActionId = "paste"),
        JiancaiStrokeKeySpec("；", "；", null, "9"),
    ),
)

private val STROKE_SIDE_SYMBOLS = listOf("？", "！", "、", "@", "#", "：", "；", "…")

/**
 * 简彩笔画键盘（严格对照 port/bh.ini）：
 * - 左侧标点列(153) + 3×3 笔画主区(738，含毛笔笔画图标 stroke_1..5 与上滑数字/下滑编辑)
 * - 右侧功能列(153)：退格 / 清空 / 竖排大回车
 * - 底排：123 | Ch | ！ | 空格(上滑0) | ？ | </> | [回车延伸]
 */
@Composable
internal fun JiancaiStrokeLayout(
    uiState: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    bridge: JiancaiActionBridge,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
    prefs: JiancaiPrefsState = JiancaiPrefsState(),
) {
    val fontFamily = rememberJiancaiFont()
    val sideSymbols = LocalKeyboardInputPreferences.current.symbolsFor(SideSymbolTarget.STROKE) ?: STROKE_SIDE_SYMBOLS

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        Column(modifier = Modifier.weight(891f).fillMaxHeight()) {
            Row(modifier = Modifier.fillMaxWidth().weight(3f)) {
                Box(
                    modifier = Modifier
                        .weight(153f)
                        .fillMaxHeight()
                        .padding(JiancaiTokens.KeyPadding)
                        .clip(RoundedCornerShape(JiancaiTokens.KeyCornerRadius))
                        .background(jiancaiRailColor()),
                ) {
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

                Column(modifier = Modifier.weight(738f).fillMaxHeight()) {
                    STROKE_GRID_SPECS.forEach { rowSpecs ->
                        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            rowSpecs.forEach { spec ->
                                JiancaiKeyCap(
                                    modifier = Modifier.weight(1f),
                                    centerLabel = spec.label,
                                    centerIconName = spec.iconName,
                                    centerIconHeight = 20.dp,
                                    centerFontSize = if (spec.label.length > 1) 15.sp else 20.sp,
                                    topHint = spec.upDigit,
                                    bottomHint = spec.downLabel,
                                    showHints = prefs.showSwipeHints,
                                    onTap = {
                                        if (spec.value in listOf("h", "s", "p", "n", "z", "*", "'")) {
                                            onKeyPress(spec.value)
                                        } else {
                                            bridge.commitText(spec.value)
                                        }
                                    },
                                    onUp = { bridge.commitText(spec.upDigit) },
                                    onDown = when {
                                        spec.downActionId == "clipboard" -> ({ bridge.openClipboard() })
                                        spec.downActionId != null -> ({ bridge.editing(spec.downActionId) })
                                        spec.downCommit != null -> ({ bridge.commitText(spec.downCommit) })
                                        else -> null
                                    },
                                    onPress = { bridge.pressSound(spec.value) },
                                    onRelease = { bridge.releaseSound(spec.value) },
                                )
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                JiancaiKeyCap(
                    modifier = Modifier.weight(153f),
                    centerLabel = "123",
                    centerIconName = "num_123",
                    centerIconHeight = 16.dp,
                    isSpecialKey = true,
                    showHints = prefs.showSwipeHints,
                    upText = "段首",
                    onTap = { bridge.openNumber() },
                    onUp = { bridge.paragraphHome() },
                    onPress = { bridge.pressSound("number") },
                    onRelease = { bridge.releaseSound("number") },
                )

                JiancaiKeyCap(
                    modifier = Modifier.weight(140f),
                    centerLabel = "Ch",
                    centerIconName = "lang_ch",
                    centerIconHeight = 16.dp,
                    isSpecialKey = true,
                    showHints = prefs.showSwipeHints,
                    upText = "段尾",
                    onTap = { bridge.toggleChineseEnglish() },
                    onUp = { bridge.paragraphEnd() },
                    onLongPress = { bridge.openSchemaList() },
                    onPress = { bridge.pressSound("ime_switch") },
                    onRelease = { bridge.releaseSound("ime_switch") },
                )

                JiancaiKeyCap(
                    modifier = Modifier.weight(93f),
                    centerLabel = "！",
                    centerIconName = "punct_bang",
                    centerIconHeight = 16.dp,
                    showHints = prefs.showSwipeHints,
                    upText = ",",
                    onTap = { bridge.commitText("！") },
                    onUp = { bridge.commitText(",") },
                    onPress = { bridge.pressSound("!") },
                    onRelease = { bridge.releaseSound("!") },
                )

                JiancaiSpaceKey(
                    modifier = Modifier.weight(272f),
                    isEnglish = false,
                    topHint = if (prefs.showSwipeHints) "0" else null,
                    onTap = { onKeyPress("space") },
                    onSwipeUp = { bridge.commitText("0") },
                    onCursorMove = callbacks.onCursorMove,
                    onLongPressVoice = if (uiState.isSttEnabled && prefs.spaceLongPressVoice) ({ bridge.beginVoiceHold() }) else null,
                    onVoiceHoldEnd = { bridge.endVoiceHold() },
                    onVoiceHoldCancel = { bridge.cancelVoiceHold() },
                    onVoiceCancelArmedChange = { bridge.updateVoiceHoldCancelArmed(it) },
                    onPress = { bridge.pressSound("space") },
                    onRelease = { bridge.releaseSound("space") },
                )

                JiancaiKeyCap(
                    modifier = Modifier.weight(93f),
                    centerLabel = "？",
                    centerIconName = "punct_qmark",
                    centerIconHeight = 16.dp,
                    showHints = prefs.showSwipeHints,
                    upText = ".",
                    onTap = { bridge.commitText("？") },
                    onUp = { bridge.commitText(".") },
                    onPress = { bridge.pressSound("?") },
                    onRelease = { bridge.releaseSound("?") },
                )

                JiancaiKeyCap(
                    modifier = Modifier.weight(140f),
                    centerLabel = "</>",
                    centerIconName = "sym_code",
                    centerIconHeight = 16.dp,
                    isSpecialKey = true,
                    showHints = prefs.showSwipeHints,
                    upText = "表情",
                    onTap = { bridge.openSymbol() },
                    onUp = { bridge.openEmoji() },
                    onPress = { bridge.pressSound("symbol") },
                    onRelease = { bridge.releaseSound("symbol") },
                )
            }
        }

        Column(modifier = Modifier.weight(153f).fillMaxHeight()) {
            JiancaiDeleteKey(
                modifier = Modifier.fillMaxWidth().weight(1f),
                onDelete = { onKeyPress("delete") },
                onLeft = { bridge.clearAll() },
                onUp = { bridge.showImePicker() },
                onPress = { bridge.pressSound("delete") },
                onRelease = { bridge.releaseSound("delete") },
            )

            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(1f),
                centerLabel = "重输",
                centerIconName = "clear_x",
                centerIconHeight = 16.dp,
                isSpecialKey = true,
                showHints = prefs.showSwipeHints,
                upText = "↑",
                downText = "↓",
                onTap = { bridge.clearAll() },
                onUp = { bridge.moveCursorUp() },
                onDown = { bridge.moveCursorDown() },
                onPress = { bridge.pressSound("clear") },
                onRelease = { bridge.releaseSound("clear") },
            )

            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(2f),
                centerLabel = uiState.enterKeyText,
                centerIconName = "enter_send",
                centerIconHeight = 28.dp,
                isSpecialKey = true,
                showHints = prefs.showSwipeHints,
                upText = "收起",
                leftText = "换行",
                onTap = { onKeyPress("enter") },
                onUp = { bridge.hideKeyboard(fromSwipe = true) },
                onLeft = { bridge.newline() },
                onPress = { bridge.pressSound("enter") },
                onRelease = { bridge.releaseSound("enter") },
            )
        }
    }
}
