package com.kingzcheung.xime.ui.skin.jiancai

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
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
 * 简彩丨深 Amk v220320a 视觉规范、资源缓存与零延迟触控容器。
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

    // 预分配静态渐变笔刷，避免按键重组或按压时分配对象
    val NormalKeyBrush: Brush = Brush.verticalGradient(listOf(KeyNormalTop, KeyNormalBg))
    val SpecialKeyBrush: Brush = Brush.verticalGradient(listOf(KeySpecialTop, KeySpecialBg))
    val PressedKeyBrush: Brush = Brush.verticalGradient(listOf(KeyPressedBg, Color(0xFF4B42BD)))

    // 文字与候选颜色（取样自 default.css）
    val TextPrimary = Color(0xFFD2D2D2)
    val TextPressed = Color(0xFFFAFAFA)
    val HintText = Color(0xFF989898)
    val EditHintText = Color(0xFF989898)
    val AccentPurple = Color(0xFF584ED3)
    val CandidateFirst = Color(0xFFA5ADF6)
    val CandidateNormal = Color(0xFFD2D2D2)
    val CandidateHighlightPink = Color(0xFFFF718A)

    // 触控参数（短阈值 + 零冗余动画，保证高速连打响应）
    const val SWIPE_VERTICAL_DP = 30f
    const val SWIPE_HORIZONTAL_DP = 28f
    const val LONG_PRESS_MS = 280L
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
    return remember { JiancaiAssets.fontFamily(context) }
}

@Composable
internal fun rememberJiancaiIcon(name: String?): ImageBitmap? {
    if (name.isNullOrEmpty()) return null
    val context = LocalContext.current
    return remember(name) { JiancaiAssets.icon(context, name) }
}

/**
 * 整个键盘共享一个悬浮气泡控制器，避免每个按键各自挂载 Popup 导致输入卡顿。
 */
@Stable
internal class JiancaiSharedPreviewController {
    var swipeState by mutableStateOf(SwipeState())
    var keyBounds by mutableStateOf(Rect.Zero)

    fun update(state: SwipeState, bounds: Rect) {
        if (state.isSwiping || (state.isLongPress && state.longPressItems.isNotEmpty())) {
            swipeState = state
            keyBounds = bounds
        } else if (swipeState.isSwiping || swipeState.isLongPress) {
            swipeState = SwipeState()
        }
    }

    fun clear() {
        if (swipeState.isSwiping || swipeState.isLongPress) {
            swipeState = SwipeState()
        }
    }
}

internal val LocalJiancaiPreview = compositionLocalOf<JiancaiSharedPreviewController?> { null }

@Composable
internal fun JiancaiSharedPreviewOverlay(
    controller: JiancaiSharedPreviewController,
    containerBounds: Rect,
) {
    val st = controller.swipeState
    if (!st.isSwiping && !(st.isLongPress && st.longPressItems.isNotEmpty())) return
    val density = LocalDensity.current
    val fontFamily = rememberJiancaiFont()
    val bounds = controller.keyBounds
    val anchorX = ((bounds.left + bounds.right) * 0.5f - containerBounds.left).roundToInt()
    val anchorY = (bounds.top - containerBounds.top - with(density) { 52.dp.toPx() }).roundToInt()

    Popup(
        alignment = Alignment.TopStart,
        offset = IntOffset(anchorX, anchorY),
        properties = PopupProperties(focusable = false, clippingEnabled = false),
    ) {
        if (st.isLongPress && st.longPressItems.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF242424))
                    .border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(8.dp))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                st.longPressItems.forEachIndexed { index, item ->
                    val selected = index == st.selectedLongPressIndex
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
        } else if (st.isSwiping && !st.swipeText.isNullOrEmpty()) {
            val minW = with(density) { bounds.width.toDp() }.coerceAtLeast(42.dp)
            Box(
                modifier = Modifier
                    .widthIn(min = minW)
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(JiancaiTokens.KeyPressedBg)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = st.swipeText,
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

/**
 * 简彩标准键帽容器：
 * - 无 BoxWithConstraints 子组合、无 Animatable 协程，保证高速连续敲击零卡顿；
 * - 支持上/下/左/右四向短阈值划动与 280ms 长按角标列表。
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
    showHints: Boolean = true,
) {
    val view = LocalView.current
    val sharedPreview = LocalJiancaiPreview.current
    val fontFamily = rememberJiancaiFont()
    val iconBitmap = rememberJiancaiIcon(centerIconName)

    var ownPressed by remember { mutableStateOf(false) }
    var keyBounds by remember { mutableStateOf(Rect.Zero) }

    val keyActions = KeyGestureActions(
        text = centerLabel,
        onTap = onTap,
        onPress = {
            ownPressed = true
            onPress?.invoke()
        },
        onRelease = {
            ownPressed = false
            sharedPreview?.clear()
            onRelease?.invoke()
        },
        onPreview = { st ->
            sharedPreview?.update(st, keyBounds)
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
    val bgBrush = when {
        active -> JiancaiTokens.PressedKeyBrush
        isSpecialKey -> JiancaiTokens.SpecialKeyBrush
        else -> JiancaiTokens.NormalKeyBrush
    }

    Box(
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 2.dp),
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
    }
}
