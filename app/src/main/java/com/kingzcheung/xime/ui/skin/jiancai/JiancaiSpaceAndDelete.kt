package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.kingzcheung.xime.ui.keyboard.KeyPressOrder
import com.kingzcheung.xime.ui.keyboard.LocalKeyboardInputPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 简彩空格键：
 * - 还原 `/////` 斜杠图标（中文红灰斜杠 / 英文橙灰斜杠，或数字键盘文本“空格”）；
 * - 点按输入空格（支持多指交叠不吞键）；
 * - 左右滑动连续移动光标（F51/F52）；
 * - 上滑可绑定“0”（九键）或“切换输入法”（英文 26 键 F25）；
 * - 长按不移动触发语音输入（F72）。
 */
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
    onLongPressVoice: (() -> Unit)? = null,
    onPress: (() -> Unit)? = null,
    onRelease: (() -> Unit)? = null,
    cornerRadius: Dp = JiancaiTokens.KeyCornerRadius,
    visualPadding: PaddingValues = JiancaiTokens.KeyPadding,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val prefs = LocalKeyboardInputPreferences.current
    val fontFamily = rememberJiancaiFont()
    val iconName = if (centerTextOverride != null) null else if (isEnglish) "space_en" else "space_cn"
    val iconBitmap = rememberJiancaiIcon(iconName)

    var pressed by remember { mutableStateOf(false) }
    var cursorMoving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val popScale = remember { Animatable(1f) }
    LaunchedEffect(pressed) {
        if (pressed) {
            popScale.snapTo(1.06f)
            popScale.animateTo(1f, tween(JiancaiTokens.POP_ANIM_MS, easing = LinearEasing))
        } else {
            popScale.snapTo(1f)
        }
    }

    val currentTap by rememberUpdatedState(onTap)
    val currentSwipeUp by rememberUpdatedState(onSwipeUp)
    val currentCursorMove by rememberUpdatedState(onCursorMove)
    val currentVoice by rememberUpdatedState(onLongPressVoice)
    val currentPress by rememberUpdatedState(onPress)
    val currentRelease by rememberUpdatedState(onRelease)

    val cursorStepPx = with(density) { prefs.cursorStepDp.coerceIn(6f, 24f).dp.toPx() }
    val upThresholdPx = with(density) { JiancaiTokens.SWIPE_VERTICAL_DP.dp.toPx() }
    val slopPx = with(density) { 10.dp.toPx() }

    val cornerPx = with(density) { cornerRadius.toPx() }
    val shadowOffsetPx = with(density) { 1.5.dp.toPx() }
    val bgBrush = remember(pressed, isSpecialKey) {
        when {
            pressed -> Brush.verticalGradient(listOf(JiancaiTokens.KeyPressedBg, Color(0xFF4B42BD)))
            isSpecialKey -> Brush.verticalGradient(listOf(JiancaiTokens.KeySpecialTop, JiancaiTokens.KeySpecialBg))
            else -> Brush.verticalGradient(listOf(JiancaiTokens.KeyNormalTop, JiancaiTokens.KeyNormalBg))
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(cursorStepPx, upThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    currentPress?.invoke()

                    var settled = false
                    var moved = false
                    var cursorTriggered = false
                    var upTriggered = false
                    var voiceTriggered = false
                    var accX = 0f
                    var prevX = down.position.x

                    val pressOrder = KeyPressOrder.begin {
                        if (!settled && !cursorTriggered && !upTriggered && !voiceTriggered) {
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
                            currentVoice?.invoke()
                        }
                    } else null

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                if (!settled) {
                                    KeyPressOrder.settleOlderThan(pressOrder)
                                    when {
                                        upTriggered -> currentSwipeUp?.invoke()
                                        cursorTriggered -> Unit
                                        !moved || abs(change.position.x - down.position.x) < slopPx -> {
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
                            if (!voiceTriggered && moved) {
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
                        pressed = false
                        cursorMoving = false
                        currentRelease?.invoke()
                    }
                }
            }
            .padding(visualPadding)
            .drawBehind {
                drawRoundRect(
                    color = JiancaiTokens.KeyShadow,
                    topLeft = Offset(0f, shadowOffsetPx),
                    size = size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgBrush),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!topHint.isNullOrEmpty()) {
                Text(
                    text = topHint,
                    color = if (pressed) JiancaiTokens.TextPressed.copy(alpha = 0.85f) else JiancaiTokens.HintText,
                    fontSize = 10.sp,
                    lineHeight = 10.sp,
                    fontFamily = fontFamily,
                    textAlign = TextAlign.Center,
                )
            } else {
                Box(Modifier.height(10.dp))
            }

            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (cursorMoving) {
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
                        color = if (pressed) JiancaiTokens.TextPressed else JiancaiTokens.TextPrimary,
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
 * - 左滑清空（F40）、上滑全选（F47）、下滑打开编辑数字复合面板（Z+baidu，九键下可自定义）；
 * - 按下首帧立即高亮（#574ED5）。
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
    val view = LocalView.current
    val prefs = LocalKeyboardInputPreferences.current
    val repeatIntervalMs = prefs.deleteRepeatSpeed.intervalMs.coerceAtLeast(35L)
    val iconBitmap = rememberJiancaiIcon("backspace")

    var pressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(pressed) {
        if (pressed) {
            popScale.snapTo(1.06f)
            popScale.animateTo(1f, tween(JiancaiTokens.POP_ANIM_MS, easing = LinearEasing))
        } else {
            popScale.snapTo(1f)
        }
    }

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
    val bgBrush = remember(pressed) {
        if (pressed) Brush.verticalGradient(listOf(JiancaiTokens.KeyPressedBg, Color(0xFF4B42BD)))
        else Brush.verticalGradient(listOf(JiancaiTokens.KeySpecialTop, JiancaiTokens.KeySpecialBg))
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(repeatIntervalMs, swipeThresholdPx, leftThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    currentPress?.invoke()

                    var moved = false
                    var repeating = false
                    var swipeDir = 0 // 0=none, 1=left, 2=up, 3=down

                    val repeatJob = scope.launch {
                        delay(340L)
                        if (!moved && swipeDir == 0) {
                            repeating = true
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                            while (true) {
                                currentDelete()
                                delay(repeatIntervalMs)
                            }
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                if (!repeating) {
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
                        repeatJob.cancel()
                        pressed = false
                        currentRelease?.invoke()
                    }
                }
            }
            .padding(visualPadding)
            .drawBehind {
                drawRoundRect(
                    color = JiancaiTokens.KeyShadow,
                    topLeft = Offset(0f, shadowOffsetPx),
                    size = size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgBrush),
        contentAlignment = Alignment.Center,
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = "删除",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(18.dp)
                    .graphicsLayer {
                        scaleX = popScale.value
                        scaleY = popScale.value
                    },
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
