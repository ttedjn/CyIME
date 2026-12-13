package com.kingzcheung.xime.ui.skin.jiancai

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.kingzcheung.xime.ui.keyboard.KeyGestureActions
import com.kingzcheung.xime.ui.keyboard.LETTER_BUBBLE_LONG_PRESS_MS
import com.kingzcheung.xime.ui.keyboard.SwipeState
import com.kingzcheung.xime.ui.keyboard.detectExclusiveKeyGestures
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * 简彩丨深 Amk v220320a 视觉规范、资源缓存与高速响应按键容器。
 */
internal object JiancaiTokens {
    // 背景与面板颜色（取样自 bj.png / cand.png / default.css）
    val WindowBg = Color(0xFF090909)
    val PanelBg = Color(0xFF171717)
    val PanelBorder = Color(0xFF282828)

    // 按键表面颜色（取样自 26jb4.png / 9jb4.png）
    val KeyNormalBg = Color(0xFF282828)
    val KeyNormalTop = Color(0xFF2D2D2D)
    val KeySpecialBg = Color(0xFF232323)
    val KeySpecialTop = Color(0xFF272727)
    val KeyPressedBg = Color(0xFF574ED5)
    val KeyShadow = Color(0xAA000000)

    // 文字与候选颜色（取样自 default.css）
    val TextPrimary = Color(0xFFD2D2D2)
    val TextPressed = Color(0xFFFAFAFA)
    val HintText = Color(0xFF989898)
    val EditHintText = Color(0xFF989898)
    val AccentPurple = Color(0xFF584ED3)
    val CandidateFirst = Color(0xFFA5ADF6)
    val CandidateNormal = Color(0xFFD2D2D2)
    val CandidateHighlightPink = Color(0xFFFF718A)

    // 触控与动效参数（对齐百度皮肤手感的短阈值 + 80ms 轻量动效）
    const val SWIPE_VERTICAL_DP = 30f
    const val SWIPE_HORIZONTAL_DP = 28f
    const val LONG_PRESS_MS = 280L
    const val POP_ANIM_MS = 80
    val KeyCornerRadius = 7.dp
    val KeyPadding = PaddingValues(horizontal = 2.dp, vertical = 2.5.dp)
}

internal object JiancaiAssets {
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    @Volatile
    private var cachedFont: FontFamily? = null

    fun fontFamily(context: Context): FontFamily {
        cachedFont?.let { return it }
        val loaded = runCatching {
            val tf = Typeface.createFromAsset(context.assets, "skins/jiancai/font.ttf")
            FontFamily(tf)
        }.getOrElse { FontFamily.Default }
        cachedFont = loaded
        return loaded
    }

    fun icon(context: Context, name: String): ImageBitmap? {
        iconCache[name]?.let { return it }
        val bmp = runCatching {
            context.assets.open("skins/jiancai/icons/$name.png").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull() ?: return null
        iconCache[name] = bmp
        return bmp
    }
}

@Composable
internal fun rememberJiancaiFont(): FontFamily {
    val context = LocalContext.current
    return remember(context) { JiancaiAssets.fontFamily(context) }
}

@Composable
internal fun rememberJiancaiIcon(name: String?): ImageBitmap? {
    if (name == null) return null
    val context = LocalContext.current
    return remember(context, name) { JiancaiAssets.icon(context, name) }
}

/**
 * 简彩皮肤通用高速响应按键：
 * - 热区（pointerInput）位于视觉 padding 之前，实现零死区无缝衔接；
 * - 复用 CyIME 的 detectExclusiveKeyGestures + KeyPressOrder，支持多指交叠不吞字；
 * - 按下首帧立即变色（#574ED5），前景采用 80ms graphicsLayer 轻量缩放（不触发文本重测）；
 * - 支持上/下/左/右四向滑动、自由拂动（九键）以及长按多选气泡。
 */
@Composable
internal fun JiancaiKeyCap(
    modifier: Modifier = Modifier,
    centerLabel: String = "",
    centerIconName: String? = null,
    centerIconHeight: Dp = 20.dp,
    centerTextColor: Color = JiancaiTokens.TextPrimary,
    centerFontSize: TextUnit = 21.sp,
    centerFontWeight: FontWeight = FontWeight.Normal,
    topHint: String? = null,
    bottomHint: String? = null,
    topHintColor: Color = JiancaiTokens.HintText,
    bottomHintColor: Color = JiancaiTokens.HintText,
    topHintSize: TextUnit = 10.sp,
    bottomHintSize: TextUnit = 10.sp,
    isSpecialKey: Boolean = false,
    isHighlighted: Boolean = false,
    freeDirection: Boolean = false,
    reserveDragForGlide: Boolean = false,
    longPressItems: List<String> = emptyList(),
    longPressCenterItems: List<String> = emptyList(),
    longPressBubbleText: String? = null,
    onTap: () -> Unit,
    onUp: ((String) -> Unit)? = null,
    onDown: ((String) -> Unit)? = null,
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    onLongPressSelect: ((String) -> Unit)? = null,
    upText: String? = topHint,
    downText: String? = bottomHint,
    leftText: String? = null,
    rightText: String? = null,
    onPress: (() -> Unit)? = null,
    onRelease: (() -> Unit)? = null,
    onPreviewBubble: ((SwipeState, Rect) -> Unit)? = null,
    cornerRadius: Dp = JiancaiTokens.KeyCornerRadius,
    visualPadding: PaddingValues = JiancaiTokens.KeyPadding,
    longPressTimeoutMillis: Long? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val fontFamily = rememberJiancaiFont()
    val iconBitmap = rememberJiancaiIcon(centerIconName)

    var ownPressed by remember { mutableStateOf(false) }
    var swipeState by remember { mutableStateOf(SwipeState()) }
    var keyBounds by remember { mutableStateOf(Rect.Zero) }

    val popScale = remember { Animatable(1f) }
    LaunchedEffect(ownPressed) {
        if (ownPressed) {
            popScale.snapTo(1.06f)
            popScale.animateTo(
                1f,
                animationSpec = tween(durationMillis = JiancaiTokens.POP_ANIM_MS, easing = LinearEasing),
            )
        } else {
            popScale.snapTo(1f)
        }
    }

    val keyActions = KeyGestureActions(
        text = centerLabel,
        onTap = onTap,
        onPress = {
            ownPressed = true
            onPress?.invoke()
        },
        onRelease = {
            ownPressed = false
            onRelease?.invoke()
        },
        onPreview = { st ->
            swipeState = st
            onPreviewBubble?.invoke(st, keyBounds)
        },
        upText = upText,
        downText = downText,
        onUp = onUp,
        onDown = onDown,
        leftText = leftText,
        onLeft = onLeft,
        rightText = rightText,
        onRight = onRight,
        horizontalThresholdDp = JiancaiTokens.SWIPE_HORIZONTAL_DP,
        verticalThresholdDp = JiancaiTokens.SWIPE_VERTICAL_DP,
        reserveHorizontalSwipe = onLeft != null || onRight != null,
        longPressItems = longPressItems,
        longPressCenterItems = longPressCenterItems,
        onLongPress = onLongPress,
        onLongPressSelect = onLongPressSelect,
        onLongPressFeedback = {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        },
        longPressTimeoutMillis = longPressTimeoutMillis,
        bubbleTimeoutMillis = JiancaiTokens.LONG_PRESS_MS.coerceAtMost(LETTER_BUBBLE_LONG_PRESS_MS),
        longPressBubbleText = longPressBubbleText,
        freeDirection = freeDirection,
        inlineVerticalPreview = false,
        inlineHorizontalPreview = false,
    )
    val currentActions by rememberUpdatedState(keyActions)

    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadius.toPx() }
    val shadowOffsetPx = with(density) { 1.5.dp.toPx() }

    val active = ownPressed || isHighlighted
    val bgBrush = remember(active, isSpecialKey) {
        when {
            active -> Brush.verticalGradient(
                listOf(JiancaiTokens.KeyPressedBg, Color(0xFF4B42BD)),
            )
            isSpecialKey -> Brush.verticalGradient(
                listOf(JiancaiTokens.KeySpecialTop, JiancaiTokens.KeySpecialBg),
            )
            else -> Brush.verticalGradient(
                listOf(JiancaiTokens.KeyNormalTop, JiancaiTokens.KeyNormalBg),
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .onGloballyPositioned { keyBounds = it.boundsInRoot() }
            .pointerInput(reserveDragForGlide) {
                detectExclusiveKeyGestures(reserveDragForGlide = reserveDragForGlide) { currentActions }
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
        val showHints = maxHeight >= 34.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 2.dp)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (showHints && !topHint.isNullOrEmpty()) {
                Text(
                    text = topHint,
                    color = if (active) JiancaiTokens.TextPressed.copy(alpha = 0.85f) else topHintColor,
                    fontSize = topHintSize,
                    lineHeight = topHintSize,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.Center,
                )
            } else {
                Box(Modifier.height(if (showHints) 10.dp else 0.dp))
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = centerLabel.ifEmpty { centerIconName },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(centerIconHeight),
                    )
                } else if (centerLabel.isNotEmpty()) {
                    Text(
                        text = centerLabel,
                        color = if (active) JiancaiTokens.TextPressed else centerTextColor,
                        fontSize = centerFontSize,
                        fontWeight = centerFontWeight,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (showHints && !bottomHint.isNullOrEmpty()) {
                Text(
                    text = bottomHint,
                    color = if (active) JiancaiTokens.TextPressed.copy(alpha = 0.85f) else bottomHintColor,
                    fontSize = bottomHintSize,
                    lineHeight = bottomHintSize,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.Center,
                )
            } else {
                Box(Modifier.height(if (showHints) 10.dp else 0.dp))
            }
        }

        // 如果外层没有统一绘制悬浮气泡，则在按键上方提供简彩风格本地气泡
        if (onPreviewBubble == null && (swipeState.isSwiping || (swipeState.isLongPress && swipeState.longPressItems.isNotEmpty()))) {
            JiancaiLocalKeyPopup(
                swipeState = swipeState,
                keyWidthPx = with(density) { maxWidth.toPx() }.roundToInt(),
                fontFamily = fontFamily,
            )
        }
    }
}

@Composable
private fun JiancaiLocalKeyPopup(
    swipeState: SwipeState,
    keyWidthPx: Int,
    fontFamily: FontFamily,
) {
    val density = LocalDensity.current
    val yOffsetPx = with(density) { (-54).dp.roundToPx() }
    Popup(
        alignment = Alignment.TopCenter,
        offset = IntOffset(0, yOffsetPx),
        properties = PopupProperties(focusable = false, clippingEnabled = false),
    ) {
        if (swipeState.isLongPress && swipeState.longPressItems.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF242424))
                    .border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(8.dp))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                swipeState.longPressItems.forEachIndexed { index, item ->
                    val selected = index == swipeState.selectedLongPressIndex
                    Box(
                        modifier = Modifier
                            .widthIn(min = 32.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) JiancaiTokens.KeyPressedBg else Color.Transparent)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = item,
                            color = if (selected) JiancaiTokens.TextPressed else JiancaiTokens.TextPrimary,
                            fontSize = 18.sp,
                            fontFamily = fontFamily,
                            maxLines = 1,
                        )
                    }
                }
            }
        } else if (swipeState.isSwiping && !swipeState.swipeText.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .widthIn(min = with(density) { keyWidthPx.toDp() }.coerceAtLeast(42.dp))
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(JiancaiTokens.KeyPressedBg)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = swipeState.swipeText,
                    color = JiancaiTokens.TextPressed,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily,
                    maxLines = 1,
                )
            }
        }
    }
}
