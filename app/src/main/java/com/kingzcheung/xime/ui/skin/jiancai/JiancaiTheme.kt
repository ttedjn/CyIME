package com.kingzcheung.xime.ui.skin.jiancai

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.kingzcheung.xime.ui.keyboard.KeyGestureActions
import com.kingzcheung.xime.ui.keyboard.KeyboardKeyMetrics
import com.kingzcheung.xime.ui.keyboard.LETTER_BUBBLE_LONG_PRESS_MS
import com.kingzcheung.xime.ui.keyboard.LongPressTextMenu
import com.kingzcheung.xime.ui.keyboard.SwipeState
import com.kingzcheung.xime.ui.keyboard.detectExclusiveKeyGestures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/**
 * 简彩丨深 Amk v220320a 视觉规范、异步资源预加载与零重组按键容器。
 */
internal object JiancaiTokens {
    val WindowBg = Color(0xFF090909)
    val PanelBg = Color(0xFF171717)
    val PanelBorder = Color(0xFF282828)

    val KeyNormalBg = Color(0xFF282828)
    val KeyNormalTop = Color(0xFF2D2D2D)
    val KeySpecialBg = Color(0xFF232323)
    val KeySpecialTop = Color(0xFF272727)
    val KeyPressedBg = Color(0xFF574ED5)
    val KeyShadow = Color(0xAA000000)

    val NormalKeyBrush: Brush = Brush.verticalGradient(listOf(KeyNormalTop, KeyNormalBg))
    val SpecialKeyBrush: Brush = Brush.verticalGradient(listOf(KeySpecialTop, KeySpecialBg))
    val PressedKeyBrush: Brush = Brush.verticalGradient(listOf(KeyPressedBg, Color(0xFF4B42BD)))

    val TextPrimary = Color(0xFFD2D2D2)
    val TextPressed = Color(0xFFFAFAFA)
    val HintText = Color(0xFF989898)
    val EditHintText = Color(0xFF989898)
    val AccentPurple = Color(0xFF584ED3)
    val CandidateFirst = Color(0xFFA5ADF6)
    val CandidateNormal = Color(0xFFD2D2D2)
    val CandidateHighlightPink = Color(0xFFFF718A)
    val EscGreen = Color(0xFF4DB87A)
    val SplitOrange = Color(0xFFE89B48)

    const val SWIPE_VERTICAL_DP = 30f
    const val SWIPE_HORIZONTAL_DP = 28f
    const val LONG_PRESS_MS = 280L
    val KeyCornerRadius = 7.dp
    val KeyPadding = PaddingValues(horizontal = 2.dp, vertical = 2.5.dp)
}

internal object JiancaiAssets {
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val preloaded = AtomicBoolean(false)

    @Volatile
    private var cachedFont: FontFamily? = null

    private val PRELOAD_ICON_NAMES = listOf(
        "arrow_down", "arrow_up", "backspace", "clear_x", "enter_26", "enter_num",
        "enter_send", "esc_green", "lang_ch", "lang_en", "lock_closed", "lock_open",
        "num_123", "punct_bang", "punct_comma", "punct_dot", "punct_qmark",
        "shift_caps", "shift_lower", "shift_single", "space_cn", "space_en",
        "stroke_1", "stroke_2", "stroke_3", "stroke_4", "stroke_5", "sym_code",
        "top_gear", "top_power",
    )

    suspend fun preloadAsync(context: Context) {
        if (!preloaded.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            fontFamily(appContext)
            for (name in PRELOAD_ICON_NAMES) {
                icon(appContext, name)
            }
        }
    }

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
 * 整盘共享悬浮预览控制器：
 * - 普通点按与滑动气泡直接画在键盘层内（零 WindowManager Popup IPC 卡顿）；
 * - 长按韵母/多选条使用精确边界钳位的单一 Popup + CyIME 等宽格步进，不超出屏幕且顺滑逐格切换。
 */
@Stable
internal class JiancaiSharedPreviewController {
    var swipeState by mutableStateOf(SwipeState())
    var keyBounds by mutableStateOf(Rect.Zero)
    var containerBounds by mutableStateOf(Rect.Zero)
    var showPressBubble by mutableStateOf(false)

    fun update(state: SwipeState, bounds: Rect, enablePressBubble: Boolean) {
        val hasMenu = state.isLongPress && state.longPressItems.isNotEmpty()
        val hasSwipe = state.isSwiping && !state.swipeText.isNullOrEmpty()
        val hasPress = enablePressBubble && state.isPressed && !state.pressedText.isNullOrEmpty()
        if (hasMenu || hasSwipe || hasPress) {
            swipeState = state
            keyBounds = bounds
            showPressBubble = hasPress && !hasMenu && !hasSwipe
        } else {
            clear()
        }
    }

    fun clear() {
        if (swipeState.isPressed || swipeState.isSwiping || swipeState.isLongPress) {
            swipeState = SwipeState()
            showPressBubble = false
        }
    }
}

internal val LocalJiancaiPreview = compositionLocalOf<JiancaiSharedPreviewController?> { null }

@Composable
internal fun JiancaiSharedPreviewOverlay(
    controller: JiancaiSharedPreviewController,
) {
    val st = controller.swipeState
    val hasMenu = st.isLongPress && st.longPressItems.isNotEmpty()
    val hasSwipe = st.isSwiping && !st.swipeText.isNullOrEmpty()
    val hasPress = controller.showPressBubble && st.isPressed && !st.pressedText.isNullOrEmpty()
    if (!hasMenu && !hasSwipe && !hasPress) return

    val density = LocalDensity.current
    val fontFamily = rememberJiancaiFont()
    val bounds = controller.keyBounds
    val containerBounds = controller.containerBounds

    if (hasMenu) {
        val kbW = containerBounds.width.takeIf { it > 0f } ?: (bounds.width * 10f)
        val kbLeft = containerBounds.left
        val keyLeftRel = bounds.left - kbLeft
        val cells = KeyboardKeyMetrics.longPressTextMenuCells(
            keyLeft = keyLeftRel,
            keyWidth = bounds.width.coerceAtLeast(1f),
            items = st.longPressItems,
            anchor = st.longPressAnchorIndex,
            keyboardWidth = kbW,
            margin = 4f * density.density,
            dpPx = density.density,
        )
        val cellWidthDp = with(density) { cells.cellWidth.toDp() }
        val gapPx = with(density) { 4.dp.roundToPx() }
        val marginPx = with(density) { 4.dp.roundToPx() }

        val posProvider = remember(bounds, containerBounds, cells.left, gapPx, marginPx) {
            object : PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: IntRect,
                    windowSize: IntSize,
                    layoutDirection: LayoutDirection,
                    popupContentSize: IntSize,
                ): IntOffset {
                    val desiredX = anchorBounds.left + cells.left.roundToInt()
                    val maxX = (anchorBounds.left + kbW.roundToInt() - popupContentSize.width - marginPx)
                        .coerceAtMost(windowSize.width - popupContentSize.width - marginPx)
                        .coerceAtLeast(marginPx)
                    val clampedX = desiredX.coerceIn(marginPx, maxX)
                    val desiredY = anchorBounds.top + (bounds.top - containerBounds.top).roundToInt() -
                        popupContentSize.height - gapPx
                    val clampedY = desiredY.coerceAtLeast(marginPx)
                    return IntOffset(clampedX, clampedY)
                }
            }
        }

        Popup(
            popupPositionProvider = posProvider,
            properties = PopupProperties(focusable = false, clippingEnabled = false),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF242424))
                    .border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(8.dp))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                st.longPressItems.forEachIndexed { index, item ->
                    val selected = index == st.selectedLongPressIndex
                    Box(
                        modifier = Modifier
                            .width(cellWidthDp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) JiancaiTokens.KeyPressedBg else Color.Transparent),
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
        }
    } else {
        val centerX = (bounds.left + bounds.right) * 0.5f - containerBounds.left
        val bubbleHeightPx = with(density) { 46.dp.toPx() }
        val rawTopY = bounds.top - containerBounds.top - bubbleHeightPx - with(density) { 6.dp.toPx() }
        val label = if (hasSwipe) st.swipeText.orEmpty() else st.pressedText.orEmpty()
        if (label.isEmpty()) return
        val boxW = bounds.width.coerceAtLeast(with(density) { 42.dp.toPx() })
        val clampedX = (centerX - boxW * 0.5f)
            .coerceIn(2f, (containerBounds.width - boxW - 2f).coerceAtLeast(2f))
            .roundToInt()
        val insideY = rawTopY.coerceAtLeast(with(density) { (-40).dp.toPx() }).roundToInt()
        val widthDp = with(density) { boxW.toDp() }
        Box(
            modifier = Modifier
                .offset { IntOffset(clampedX, insideY) }
                .size(width = widthDp, height = 46.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(JiancaiTokens.PressedKeyBrush),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = JiancaiTokens.TextPressed,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = fontFamily,
                maxLines = 1,
            )
        }
    }
}

/**
 * 简彩标准键帽容器：
 * - 使用 Box 叠放角标与居中主字母，矮横屏下字母永远居中且不被上下裁剪；
 * - 按压高亮仅在 drawBehind 绘制阶段读取 ownPressedState，按下/松手零重组；
 * - 长按菜单使用 KeyboardKeyMetrics 与真实 keyWidth，防越界且滑动顺滑逐格切换。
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
    showPressBubble: Boolean = false,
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
    val density = LocalDensity.current

    val ownPressedState = remember { mutableStateOf(false) }
    var keyBounds by remember { mutableStateOf(Rect.Zero) }

    val keyActions = KeyGestureActions(
        text = centerLabel,
        onTap = onTap,
        onPress = {
            ownPressedState.value = true
            onPress?.invoke()
        },
        onRelease = {
            ownPressedState.value = false
            sharedPreview?.clear()
            onRelease?.invoke()
        },
        onPreview = { st ->
            sharedPreview?.update(st, keyBounds, enablePressBubble = showPressBubble)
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
        keyWidth = keyBounds.width.coerceAtLeast(1f),
        longPressItems = longPressItems,
        longPressCenterItems = longPressCenterItems,
        longPressTextMenu = { rawItems, nearFirst, fixedOrder ->
            val container = sharedPreview?.containerBounds ?: Rect.Zero
            val kbW = container.width.takeIf { it > 0f } ?: (keyBounds.width * 10f).coerceAtLeast(1f)
            val kbLeft = container.left
            val keyCenterRel = ((keyBounds.left + keyBounds.right) * 0.5f) - kbLeft
            val (ordered, anchor) = KeyboardKeyMetrics.longPressMenuOrder(
                items = rawItems,
                nearFirst = nearFirst,
                fixedOrder = fixedOrder,
                keyCenterX = keyCenterRel,
                keyboardWidth = kbW,
            )
            val cells = KeyboardKeyMetrics.longPressTextMenuCells(
                keyLeft = keyBounds.left - kbLeft,
                keyWidth = keyBounds.width.coerceAtLeast(1f),
                items = ordered,
                anchor = anchor,
                keyboardWidth = kbW,
                margin = 4f * density.density,
                dpPx = density.density,
            )
            LongPressTextMenu(ordered, anchor, cells.cellWidth)
        },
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

    val cornerPx = with(density) { cornerRadius.toPx() }
    val shadowOffsetPx = with(density) { 1.5.dp.toPx() }
    val baseBrush = if (isSpecialKey) JiancaiTokens.SpecialKeyBrush else JiancaiTokens.NormalKeyBrush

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
                val active = ownPressedState.value || isHighlighted
                drawRoundRect(
                    brush = if (active) JiancaiTokens.PressedKeyBrush else baseBrush,
                    size = size,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
            }
            .clip(RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 2.dp),
        ) {
            if (showHints && !topHint.isNullOrEmpty()) {
                Text(
                    text = topHint,
                    color = if (isHighlighted) JiancaiTokens.TextPressed.copy(alpha = 0.85f) else topHintColor,
                    fontSize = topHintSize,
                    lineHeight = topHintSize,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }

            Box(
                modifier = Modifier.align(Alignment.Center),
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
                        color = if (isHighlighted) JiancaiTokens.TextPressed else centerTextColor,
                        fontSize = centerFontSize,
                        fontWeight = centerFontWeight,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Visible,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (showHints && !bottomHint.isNullOrEmpty()) {
                Text(
                    text = bottomHint,
                    color = if (isHighlighted) JiancaiTokens.TextPressed.copy(alpha = 0.85f) else bottomHintColor,
                    fontSize = bottomHintSize,
                    lineHeight = bottomHintSize,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
