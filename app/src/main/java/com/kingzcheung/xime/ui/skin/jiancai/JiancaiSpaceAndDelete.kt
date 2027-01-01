package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.keyboard.RepeatInput
import com.kingzcheung.xime.ui.keyboard.KeyPressOrder
import com.kingzcheung.xime.ui.keyboard.LocalKeyboardInputActions
import com.kingzcheung.xime.ui.keyboard.LocalKeyboardInputPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 简彩空格键：
 * - 还原 `/////` 斜杠图标（中文红灰斜杠 / 英文橙灰斜杠，或数字键盘文本“空格”）；
 * - 按压态在 drawBehind 绘制阶段读取，按下/松手零重组；
 * - 点按输入空格（支持多指交叠不吞键）；
 * - 左右滑动连续移动光标（F51/F52）；
 * - 上滑可绑定“0”（九键）或“切换输入法”（英文 26 键 F25）；
 * - 长按不移动触发语音输入（F72）。
 */
private val VoiceCancelKeyBrush: Brush = Brush.verticalGradient(
    listOf(Color(0xFFE5534B), Color(0xFFC9413A)),
)

/**
 * 空格键松手时是否应判定为“点按输入空格”：
 * - 任一方向（水平或垂直）曾超出 slop 或本次抬手位移超出 slop，一律视为滑动（如上滑切应用/返回桌面、横滑移光标），不输入空格；
 * - 若抬手/移动事件已被系统手势或上层消费，同样取消空格点击。
 */
internal fun shouldTapSpaceOnRelease(
    moved: Boolean,
    dx: Float,
    dy: Float,
    slopPx: Float,
    consumed: Boolean,
): Boolean {
    if (consumed || moved) return false
    return abs(dx) < slopPx && abs(dy) < slopPx
}

@Composable
internal fun JiancaiSpaceKey(
    modifier: Modifier = Modifier,
    isEnglish: Boolean = false,
    centerTextOverride: String? = null,
    topHint: String? = null,
    isSpecialKey: Boolean = false,
    onTap: () -> Unit,
    onSwipeUp: (() -> Unit)? = null,
    onCursorMove: ((Int) -> Unit)? = null,
    onLongPressVoice: (() -> Boolean)? = null,
    onVoiceHoldEnd: (() -> Unit)? = null,
    onVoiceHoldCancel: (() -> Unit)? = null,
    onVoiceCancelArmedChange: ((Boolean) -> Unit)? = null,
    onPress: (() -> Unit)? = null,
    onRelease: (() -> Unit)? = null,
    cornerRadius: Dp = JiancaiTokens.KeyCornerRadius,
    visualPadding: PaddingValues = JiancaiTokens.KeyPadding,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val prefs = LocalKeyboardInputPreferences.current
    val inputActions = LocalKeyboardInputActions.current
    val fontFamily = rememberJiancaiFont()
    val iconName = if (centerTextOverride != null) null else if (isEnglish) "space_en" else "space_cn"
    val iconBitmap = rememberJiancaiIcon(iconName)

    val pressedState = remember { mutableStateOf(false) }
    var cursorMoving by remember { mutableStateOf(false) }
    var voiceHoldActive by remember { mutableStateOf(false) }
    var voiceCancelArmedState by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val currentTap by rememberUpdatedState(onTap)
    val currentSwipeUp by rememberUpdatedState(onSwipeUp)
    val currentCursorMove by rememberUpdatedState(onCursorMove)
    val currentVoice by rememberUpdatedState(onLongPressVoice)
    val currentVoiceEnd by rememberUpdatedState(onVoiceHoldEnd)
    val currentVoiceCancel by rememberUpdatedState(onVoiceHoldCancel)
    val currentVoiceCancelArmedChange by rememberUpdatedState(onVoiceCancelArmedChange)
    val currentPress by rememberUpdatedState(onPress)
    val currentRelease by rememberUpdatedState(onRelease)

    DisposableEffect(Unit) {
        onDispose {
            if (voiceHoldActive) {
                currentVoiceCancelArmedChange?.invoke(false)
            }
        }
    }

    val cursorStepPx = with(density) { prefs.cursorStepDp.coerceIn(6f, 24f).dp.toPx() }
    val upThresholdPx = with(density) { JiancaiTokens.SWIPE_VERTICAL_DP.dp.toPx() }
    val slopPx = with(density) { 10.dp.toPx() }

    val cornerPx = with(density) { cornerRadius.toPx() }
    val shadowOffsetPx = with(density) { 1.5.dp.toPx() }
    val translucent = LocalJiancaiThumbLayout.current
    val restBrush = if (isSpecialKey) JiancaiTokens.SpecialKeyBrush else JiancaiTokens.NormalKeyBrush
    val clipShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(cursorStepPx, upThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressedState.value = true
                    currentPress?.invoke()

                    var settled = false
                    var moved = false
                    var cursorTriggered = false
                    var upTriggered = false
                    var voiceTriggered = false
                    var startedVoiceHold = false
                    var voiceCancelArmed = false
                    var accX = 0f
                    var prevX = down.position.x

                    val pressOrder = KeyPressOrder.begin {
                        if (!settled && !moved && !cursorTriggered && !upTriggered && !voiceTriggered) {
                            settled = true
                            currentTap()
                        }
                    }

                    val voiceJob = if (currentVoice != null) scope.launch {
                        delay(420L)
                        if (!moved && !settled && !cursorTriggered && !upTriggered) {
                            voiceTriggered = true
                            settled = true
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                            startedVoiceHold = currentVoice?.invoke() == true
                            if (startedVoiceHold) {
                                voiceHoldActive = true
                                voiceCancelArmedState = false
                            }
                        }
                    } else null

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            if (!change.pressed) {
                                change.consume()
                                if (!settled) {
                                    KeyPressOrder.settleOlderThan(pressOrder)
                                    when {
                                        upTriggered -> currentSwipeUp?.invoke()
                                        cursorTriggered -> Unit
                                        shouldTapSpaceOnRelease(
                                            moved = moved,
                                            dx = change.position.x - down.position.x,
                                            dy = change.position.y - down.position.y,
                                            slopPx = slopPx,
                                            consumed = false,
                                        ) -> {
                                            settled = true
                                            currentTap()
                                        }
                                    }
                                }
                                break
                            }

                            val dx = change.position.x - down.position.x
                            val dy = change.position.y - down.position.y
                            if (!moved && (abs(dx) > slopPx || abs(dy) > slopPx)) {
                                moved = true
                                voiceJob?.cancel()
                            }
                            if (voiceTriggered && startedVoiceHold) {
                                val armed = dy < -upThresholdPx && abs(dy) > abs(dx) * 1.15f
                                if (armed != voiceCancelArmed) {
                                    voiceCancelArmed = armed
                                    voiceCancelArmedState = armed
                                    currentVoiceCancelArmedChange?.invoke(armed)
                                    if (armed) view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                                }
                                change.consume()
                            } else if (!voiceTriggered && moved) {
                                if (!cursorTriggered && currentSwipeUp != null && dy < -upThresholdPx && abs(dy) > abs(dx) * 1.15f) {
                                    upTriggered = true
                                    change.consume()
                                } else if (currentCursorMove != null && (cursorTriggered || (abs(dx) > slopPx && abs(dx) > abs(dy) * 1.1f))) {
                                    cursorTriggered = true
                                    cursorMoving = true
                                    upTriggered = false
                                    val deltaX = change.position.x - prevX
                                    accX += deltaX
                                    val steps = (accX / cursorStepPx).toInt()
                                    if (steps != 0) {
                                        accX -= steps * cursorStepPx
                                        currentCursorMove?.invoke(steps)
                                    }
                                    change.consume()
                                }
                            }
                            prevX = change.position.x
                        }
                    } finally {
                        KeyPressOrder.end(pressOrder)
                        voiceJob?.cancel()
                        if (startedVoiceHold) {
                            if (voiceCancelArmed) currentVoiceCancel?.invoke()
                            else currentVoiceEnd?.invoke()
                        }
                        if (startedVoiceHold || voiceCancelArmed) {
                            currentVoiceCancelArmedChange?.invoke(false)
                        }
                        voiceHoldActive = false
                        voiceCancelArmedState = false
                        pressedState.value = false
                        cursorMoving = false
                        currentRelease?.invoke()
                    }
                }
            }
            .padding(visualPadding)
            .graphicsLayer()
            .drawBehind {
                drawRoundRect(
                    color = if (translucent) JiancaiTokens.ThumbShadow else JiancaiTokens.KeyShadow,
                    topLeft = Offset(0f, shadowOffsetPx),
                    size = size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
                drawRoundRect(
                    brush = when {
                        voiceHoldActive && inputActions.isVoiceMode && voiceCancelArmedState -> VoiceCancelKeyBrush
                        voiceHoldActive && inputActions.isVoiceMode -> JiancaiTokens.PressedKeyBrush
                        pressedState.value -> JiancaiTokens.PressedKeyBrush
                        else -> restBrush
                    },
                    alpha = if (translucent && !pressedState.value && !voiceHoldActive) JiancaiTokens.ThumbKeyAlpha else 1f,
                    size = size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
            }
            .clip(clipShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!topHint.isNullOrEmpty()) {
                Text(
                    text = topHint,
                    color = JiancaiTokens.HintText,
                    fontSize = 10.sp,
                    lineHeight = 10.sp,
                    fontFamily = fontFamily,
                    textAlign = TextAlign.Center,
                )
            } else {
                Box(Modifier.height(10.dp))
            }

            val showVoiceHoldFace = voiceHoldActive && inputActions.isVoiceMode
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (showVoiceHoldFace) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (voiceCancelArmedState) Icons.Default.Close else Icons.Default.Mic,
                            contentDescription = if (voiceCancelArmedState) "松手取消语音输入" else "正在语音输入",
                            tint = JiancaiTokens.TextPressed,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (voiceCancelArmedState) "松手取消" else "正在语音输入",
                            color = JiancaiTokens.TextPressed,
                            fontSize = 13.sp,
                            fontFamily = fontFamily,
                            maxLines = 1,
                        )
                    }
                } else if (cursorMoving) {
                    Text(
                        text = "◀  移动光标  ▶",
                        color = JiancaiTokens.TextPressed,
                        fontSize = 12.sp,
                        fontFamily = fontFamily,
                    )
                } else if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = "空格",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(22.dp),
                    )
                } else if (!centerTextOverride.isNullOrEmpty()) {
                    Text(
                        text = centerTextOverride,
                        color = JiancaiTokens.TextPrimary,
                        fontSize = 15.sp,
                        fontFamily = fontFamily,
                    )
                }
            }

            Box(Modifier.height(10.dp))
        }
    }
}

/**
 * 简彩退格键：
 * - 点按退格 + 按住连续退格（跟随 CyIME 退格速度设置）；
 * - 按压态仅在 drawBehind 绘制阶段读取，按下/松手零重组。
 */
@Composable
internal fun JiancaiDeleteKey(
    modifier: Modifier = Modifier,
    onDelete: () -> Unit,
    onLeft: (() -> Unit)? = null,
    onUp: (() -> Unit)? = null,
    onDown: (() -> Unit)? = null,
    onPress: (() -> Unit)? = null,
    onRelease: (() -> Unit)? = null,
    cornerRadius: Dp = JiancaiTokens.KeyCornerRadius,
    visualPadding: PaddingValues = JiancaiTokens.KeyPadding,
) {
    val density = LocalDensity.current
    val prefs = LocalKeyboardInputPreferences.current
    val repeatIntervalMs = prefs.deleteRepeatSpeed.intervalMs.coerceAtLeast(35L)
    val iconBitmap = rememberJiancaiIcon("backspace")

    val pressedState = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val currentDelete by rememberUpdatedState(onDelete)
    val currentLeft by rememberUpdatedState(onLeft)
    val currentUp by rememberUpdatedState(onUp)
    val currentDown by rememberUpdatedState(onDown)
    val currentPress by rememberUpdatedState(onPress)
    val currentRelease by rememberUpdatedState(onRelease)

    val swipeThresholdPx = with(density) { JiancaiTokens.SWIPE_VERTICAL_DP.dp.toPx() }
    val leftThresholdPx = with(density) { JiancaiTokens.SWIPE_HORIZONTAL_DP.dp.toPx() }
    val slopPx = with(density) { 10.dp.toPx() }

    val cornerPx = with(density) { cornerRadius.toPx() }
    val shadowOffsetPx = with(density) { 1.5.dp.toPx() }
    val translucent = LocalJiancaiThumbLayout.current
    val clipShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(repeatIntervalMs, swipeThresholdPx, leftThresholdPx) {
                var resetHighlight: kotlinx.coroutines.Job? = null
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    resetHighlight?.cancel()
                    val highlightedAt = android.os.SystemClock.uptimeMillis()
                    pressedState.value = true
                    currentPress?.invoke()

                    var moved = false
                    var repeating = false
                    var settled = false
                    var swipeDir = 0 // 0=none, 1=left, 2=up, 3=down
                    val repeat = RepeatInput()
                    lateinit var repeatJob: kotlinx.coroutines.Job
                    val pressOrder = KeyPressOrder.begin {
                        if (!settled && !repeating && !moved && swipeDir == 0) {
                            settled = true
                            repeat.stop()
                            repeatJob.cancel()
                            currentDelete()
                        }
                    }

                    repeatJob = scope.launch {
                        delay(340L)
                        if (!settled && !moved && swipeDir == 0) {
                            repeating = true
                            KeyPressOrder.settleOlderThan(pressOrder)
                            while (repeat.isActive) {
                                repeat.dispatch {
                                    currentPress?.invoke()
                                    currentDelete()
                                }
                                delay(repeatIntervalMs)
                            }
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (settled) {
                                change.consume()
                                if (!change.pressed) break
                                continue
                            }
                            if (!change.pressed) {
                                change.consume()
                                if (!repeating) {
                                    KeyPressOrder.settleOlderThan(pressOrder)
                                    when (swipeDir) {
                                        1 -> currentLeft?.invoke()
                                        2 -> currentUp?.invoke()
                                        3 -> currentDown?.invoke()
                                        else -> currentDelete()
                                    }
                                }
                                break
                            }
                            val dx = change.position.x - down.position.x
                            val dy = change.position.y - down.position.y
                            if (!moved && (abs(dx) > slopPx || abs(dy) > slopPx)) {
                                moved = true
                                repeat.stop()
                                repeatJob.cancel()
                            }
                            if (!repeating && moved) {
                                swipeDir = when {
                                    currentLeft != null && dx < -leftThresholdPx && abs(dx) > abs(dy) -> 1
                                    currentUp != null && dy < -swipeThresholdPx && abs(dy) >= abs(dx) -> 2
                                    currentDown != null && dy > swipeThresholdPx && abs(dy) >= abs(dx) -> 3
                                    else -> 0
                                }
                                if (swipeDir != 0) change.consume()
                            }
                        }
                    } finally {
                        repeat.stop()
                        repeatJob.cancel()
                        KeyPressOrder.end(pressOrder)
                        // 快速点按可能在同一帧内按下又松手。只延长高亮，不延迟删除或抬手回调。
                        if (!moved && !repeating && android.os.SystemClock.uptimeMillis() - highlightedAt < 70L) {
                            resetHighlight = scope.launch {
                                androidx.compose.runtime.withFrameNanos { }
                                delay(70L)
                                pressedState.value = false
                            }
                        } else pressedState.value = false
                        currentRelease?.invoke()
                    }
                }
            }
            .padding(visualPadding)
            .graphicsLayer()
            .drawBehind {
                drawRoundRect(
                    color = if (translucent) JiancaiTokens.ThumbShadow else JiancaiTokens.KeyShadow,
                    topLeft = Offset(0f, shadowOffsetPx),
                    size = size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
                drawRoundRect(
                    brush = if (pressedState.value) JiancaiTokens.PressedKeyBrush else JiancaiTokens.SpecialKeyBrush,
                    alpha = if (translucent && !pressedState.value) JiancaiTokens.ThumbKeyAlpha else 1f,
                    size = size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
            }
            .clip(clipShape),
        contentAlignment = Alignment.Center,
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = "删除",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(18.dp),
            )
        } else {
            Text(
                text = "⌫",
                color = JiancaiTokens.TextPrimary,
                fontSize = 18.sp,
            )
        }
    }
}
