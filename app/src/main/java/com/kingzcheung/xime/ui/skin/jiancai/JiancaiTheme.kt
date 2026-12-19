package com.kingzcheung.xime.ui.skin.jiancai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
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
 * 简彩丨深 Amk v220320a 视觉规范、异步资源预加载、百度原版字母图集与零重组按键容器。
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
    private const val QWERTY_ORDER = "QWERTYUIOPASDFGHJKLZXCVBNM"
    private const val TILE_COUNT = 26

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val preloaded = AtomicBoolean(false)

    @Volatile
    private var cachedTypeface: Typeface? = null

    @Volatile
    private var cachedFont: FontFamily? = null

    @Volatile
    private var normalTiles: Array<ImageBitmap?>? = null

    @Volatile
    private var pressedTiles: Array<ImageBitmap?>? = null

    @Volatile
    private var pressedBitmaps: Array<Bitmap?>? = null

    private val tileLock = Any()
    private val fontLock = Any()
    private val QWERTY_INDEX_MAP = IntArray(26) { -1 }.apply {
        for (i in QWERTY_ORDER.indices) {
            this[QWERTY_ORDER[i] - 'A'] = i
        }
    }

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
            typeface(appContext)
            fontFamily(appContext)
            ensureLetterTiles(appContext)
            for (name in PRELOAD_ICON_NAMES) {
                icon(appContext, name)
            }
        }
    }

    fun typeface(context: Context): Typeface {
        cachedTypeface?.let { return it }
        synchronized(fontLock) {
            cachedTypeface?.let { return it }
            val tf = runCatching {
                Typeface.createFromAsset(context.assets, "skins/jiancai/font.ttf")
            }.getOrElse { Typeface.DEFAULT }
            cachedTypeface = tf
            return tf
        }
    }

    fun fontFamily(context: Context): FontFamily {
        cachedFont?.let { return it }
        synchronized(fontLock) {
            cachedFont?.let { return it }
            val tf = typeface(context)
            val loaded = if (tf === Typeface.DEFAULT) FontFamily.Default else FontFamily(tf)
            cachedFont = loaded
            return loaded
        }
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

    private fun letterIndex(ch: Char): Int {
        val up = if (ch in 'a'..'z') ch - 32 else ch
        return if (up in 'A'..'Z') QWERTY_INDEX_MAP[up - 'A'] else -1
    }

    private fun ensureLetterTiles(context: Context) {
        if (normalTiles != null && pressedTiles != null && pressedBitmaps != null) return
        synchronized(tileLock) {
            if (normalTiles == null) {
                normalTiles = sliceSheet(context, "skins/jiancai/en26d_n.png")?.second
            }
            if (pressedTiles == null || pressedBitmaps == null) {
                val sliced = sliceSheet(context, "skins/jiancai/en26dd_n.png")
                if (sliced != null) {
                    pressedBitmaps = sliced.first
                    pressedTiles = sliced.second
                }
            }
        }
    }

    private fun sliceSheet(context: Context, assetPath: String): Pair<Array<Bitmap?>, Array<ImageBitmap?>>? {
        val sheet = runCatching {
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) }
        }.getOrNull() ?: return null
        val tileW = (sheet.width / TILE_COUNT).coerceAtLeast(1)
        val tileH = sheet.height.coerceAtLeast(1)
        val bitmaps = arrayOfNulls<Bitmap>(TILE_COUNT)
        val images = arrayOfNulls<ImageBitmap>(TILE_COUNT)
        for (i in 0 until TILE_COUNT) {
            val crop = Bitmap.createBitmap(sheet, i * tileW, 0, tileW, tileH)
            bitmaps[i] = crop
            images[i] = crop.asImageBitmap()
        }
        sheet.recycle()
        return bitmaps to images
    }

    fun letterTile(context: Context, letter: Char, pressed: Boolean): ImageBitmap? {
        val idx = letterIndex(letter)
        if (idx !in 0 until TILE_COUNT) return null
        ensureLetterTiles(context)
        val table = if (pressed) pressedTiles else normalTiles
        return table?.getOrNull(idx)
    }

    fun letterPressedBitmap(context: Context, letter: Char): Bitmap? {
        val idx = letterIndex(letter)
        if (idx !in 0 until TILE_COUNT) return null
        ensureLetterTiles(context)
        return pressedBitmaps?.getOrNull(idx)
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

private class KeyBoundsHolder {
    var rect: Rect = Rect.Zero
}

/**
 * 键位手势回调引用盒（非 State，避免在每次重组时新建 7+ 个 lambda 与 KeyGestureActions 对象）。
 */
private class JiancaiKeyCallbackHolder(
    var onTap: () -> Unit,
    var onUp: ((String) -> Unit)?,
    var onDown: ((String) -> Unit)?,
    var onLeft: (() -> Unit)?,
    var onRight: (() -> Unit)?,
    var onLongPress: (() -> Unit)?,
    var onLongPressSelect: ((String) -> Unit)?,
    var onPress: (() -> Unit)?,
    var onRelease: (() -> Unit)?,
    var onPreviewBubble: ((SwipeState, Rect) -> Unit)?,
    var showPressBubble: Boolean,
    var sharedPreview: JiancaiSharedPreviewController?,
)

/**
 * 整盘共享悬浮预览控制器：
 * - 普通点按与滑动气泡直接交给 Android ViewOverlay 原生 Drawable 绘制（零 Compose 重组、零布局测量、零 IPC）；
 * - 只有长按多选条（声调/符号等）才更新 Compose 状态并弹出边界钳位 Popup。
 */
@Stable
internal class JiancaiSharedPreviewController {
    var containerBounds: Rect = Rect.Zero
    var bubbleDrawable: JiancaiPressBubbleDrawable? = null

    var menuSwipeState by mutableStateOf<SwipeState?>(null)
        private set
    var menuKeyBounds by mutableStateOf(Rect.Zero)
        private set

    private var lastShownOwner: Rect? = null
    private var lastShownLabel: String? = null
    private var lastShownIsLetterTile: Boolean = false

    fun update(state: SwipeState, bounds: Rect, enablePressBubble: Boolean, context: Context) {
        val hasMenu = state.isLongPress && state.longPressItems.isNotEmpty()
        if (hasMenu) {
            bubbleDrawable?.hide()
            lastShownOwner = null
            lastShownLabel = null
            menuSwipeState = state
            menuKeyBounds = bounds
            return
        }
        if (menuSwipeState != null) {
            menuSwipeState = null
        }
        val hasSwipe = state.isSwiping && !state.swipeText.isNullOrEmpty()
        val hasPress = enablePressBubble && state.isPressed && !state.pressedText.isNullOrEmpty()
        if (hasSwipe || hasPress) {
            val label = if (hasSwipe) state.swipeText.orEmpty() else state.pressedText.orEmpty()
            val isLetterTile = !hasSwipe && label.length == 1 && label[0] in 'A'..'Z'
            if (lastShownOwner == bounds && lastShownLabel == label && lastShownIsLetterTile == isLetterTile) {
                return
            }
            lastShownOwner = bounds
            lastShownLabel = label
            lastShownIsLetterTile = isLetterTile
            val letterTile = if (isLetterTile) {
                JiancaiAssets.letterPressedBitmap(context, label[0])
            } else null
            bubbleDrawable?.show(
                label = label,
                letterBitmap = letterTile,
                keyBounds = bounds,
                containerBounds = containerBounds,
            )
        } else {
            if (lastShownOwner == bounds) {
                lastShownOwner = null
                lastShownLabel = null
            }
            bubbleDrawable?.hideIfOwner(bounds)
        }
    }

    fun clearIfOwner(bounds: Rect) {
        if (lastShownOwner == bounds) {
            lastShownOwner = null
            lastShownLabel = null
        }
        bubbleDrawable?.hideIfOwner(bounds)
        if (menuSwipeState != null && menuKeyBounds == bounds) {
            menuSwipeState = null
        }
    }

    fun clear() {
        lastShownOwner = null
        lastShownLabel = null
        bubbleDrawable?.hide()
        if (menuSwipeState != null) {
            menuSwipeState = null
        }
    }
}

internal val LocalJiancaiPreview = compositionLocalOf<JiancaiSharedPreviewController?> { null }

/**
 * 原生 ViewOverlay 气泡绘制层：仿照 CyIME PressBubbleLayer，在 rootView.overlay 中直接用 Canvas 画气泡，
 * 打字按下/松手全程 0 Compose 重组、0 Popup 窗口开销，且可自然越过键盘顶边覆盖在候选栏上方。
 */
internal class JiancaiPressBubbleDrawable(
    private val host: View,
    private val composeView: View,
    typeface: Typeface,
) : Drawable() {
    private val hostLoc = IntArray(2)
    private val composeLoc = IntArray(2)
    private var anchor: LayoutCoordinates? = null

    private val density = composeView.resources.displayMetrics.density
    private val cornerPx = 8f * density
    private val bubbleHeightPx = 46f * density
    private val gapPx = 7f * density
    private val minWidthPx = 42f * density
    private val maxWidthPx = 54f * density
    private val shadowYOffsetPx = 2f * density
    private val boundsF = RectF()
    private val shadowBoundsF = RectF()
    private val dstRectF = RectF()

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x88000000.toInt()
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        color = 0x2EFFFFFF.toInt()
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFAFAFA.toInt()
        textSize = android.util.TypedValue.applyDimension(
            android.util.TypedValue.COMPLEX_UNIT_SP,
            22f,
            composeView.resources.displayMetrics,
        )
        textAlign = Paint.Align.CENTER
        this.typeface = Typeface.create(typeface, Typeface.NORMAL)
    }

    private var showing = false
    private var label: String = ""
    private var letterBitmap: Bitmap? = null
    private var lastKeyBounds: Rect = Rect.Zero
    private var lastContainerBounds: Rect = Rect.Zero
    private var cachedOriginX = 0f
    private var cachedOriginY = 0f
    private var hasCachedOrigin = false
    private var originDirty = true
    private var lastShaderTop = Float.NaN
    private var lastShaderBottom = Float.NaN

    fun anchorTo(coordinates: LayoutCoordinates) {
        anchor = coordinates
        originDirty = true
    }

    fun show(label: String, letterBitmap: Bitmap?, keyBounds: Rect, containerBounds: Rect) {
        if (label.isEmpty() || keyBounds == Rect.Zero) {
            hideIfOwner(keyBounds)
            return
        }
        if (showing && this.label == label && this.letterBitmap === letterBitmap &&
            lastKeyBounds == keyBounds && lastContainerBounds == containerBounds
        ) {
            return
        }
        if (lastContainerBounds != containerBounds) {
            originDirty = true
        }
        val origin = currentOrigin() ?: run {
            hide()
            return
        }
        val kbW = containerBounds.width.takeIf { it > 0f } ?: (keyBounds.width * 10f).coerceAtLeast(minWidthPx)
        val keyLeftInContainer = keyBounds.left - containerBounds.left
        val keyTopInContainer = keyBounds.top - containerBounds.top
        val boxW = keyBounds.width.coerceIn(minWidthPx, maxWidthPx)
        val centerX = keyLeftInContainer + keyBounds.width * 0.5f
        val left = origin.x + (centerX - boxW * 0.5f)
            .coerceIn(2f, (kbW - boxW - 2f).coerceAtLeast(2f))
        val top = (origin.y + keyTopInContainer - bubbleHeightPx - gapPx).coerceAtLeast(2f)

        boundsF.set(left, top, left + boxW, top + bubbleHeightPx)
        shadowBoundsF.set(left, top + shadowYOffsetPx, left + boxW, top + bubbleHeightPx + shadowYOffsetPx)
        this.label = label
        this.letterBitmap = letterBitmap
        this.lastKeyBounds = keyBounds
        this.lastContainerBounds = containerBounds
        showing = true
        setBounds(
            boundsF.left.toInt() - 4,
            boundsF.top.toInt() - 4,
            boundsF.right.toInt() + 4,
            shadowBoundsF.bottom.toInt() + 4,
        )
        invalidateSelf()
    }

    fun hideIfOwner(ownerBounds: Rect) {
        if (showing && (ownerBounds == Rect.Zero || ownerBounds == lastKeyBounds)) {
            hide()
        }
    }

    fun hide() {
        if (!showing) return
        showing = false
        label = ""
        letterBitmap = null
        lastKeyBounds = Rect.Zero
        invalidateSelf()
    }

    private fun currentOrigin(): Offset? {
        val coords = anchor?.takeIf { it.isAttached } ?: run {
            originDirty = true
            hasCachedOrigin = false
            return null
        }
        if (!originDirty && hasCachedOrigin) {
            return Offset(cachedOriginX, cachedOriginY)
        }
        val inRoot = coords.findRootCoordinates().localPositionOf(coords, Offset.Zero)
        composeView.getLocationInWindow(composeLoc)
        host.getLocationInWindow(hostLoc)
        cachedOriginX = composeLoc[0] - hostLoc[0] + inRoot.x
        cachedOriginY = composeLoc[1] - hostLoc[1] + inRoot.y
        hasCachedOrigin = true
        originDirty = false
        return Offset(cachedOriginX, cachedOriginY)
    }

    override fun draw(canvas: AndroidCanvas) {
        if (!showing) return
        if (lastShaderTop != boundsF.top || lastShaderBottom != boundsF.bottom) {
            lastShaderTop = boundsF.top
            lastShaderBottom = boundsF.bottom
            fillPaint.shader = LinearGradient(
                0f, boundsF.top, 0f, boundsF.bottom,
                0xFF574ED5.toInt(), 0xFF4B42BD.toInt(),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(shadowBoundsF, cornerPx, cornerPx, shadowPaint)
        canvas.drawRoundRect(boundsF, cornerPx, cornerPx, fillPaint)
        canvas.drawRoundRect(boundsF, cornerPx, cornerPx, borderPaint)

        val bmp = letterBitmap
        if (bmp != null && !bmp.isRecycled) {
            val targetH = bubbleHeightPx * 0.72f
            val targetW = targetH * (bmp.width.toFloat() / bmp.height.coerceAtLeast(1))
            val cx = boundsF.centerX()
            val cy = boundsF.centerY()
            dstRectF.set(cx - targetW * 0.5f, cy - targetH * 0.5f, cx + targetW * 0.5f, cy + targetH * 0.5f)
            canvas.drawBitmap(bmp, null, dstRectF, bitmapPaint)
        } else if (label.isNotEmpty()) {
            val fm = textPaint.fontMetrics
            val baseline = boundsF.centerY() - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(label, boundsF.centerX(), baseline, textPaint)
        }
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        textPaint.alpha = alpha
        bitmapPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        textPaint.colorFilter = colorFilter
        bitmapPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

@Composable
internal fun JiancaiSharedPreviewOverlay(
    controller: JiancaiSharedPreviewController,
) {
    val composeView = LocalView.current
    val rootView = composeView.rootView
    val context = LocalContext.current
    val bubbleDrawable = remember(rootView, composeView) {
        JiancaiPressBubbleDrawable(rootView, composeView, JiancaiAssets.typeface(context))
    }

    DisposableEffect(rootView, controller, bubbleDrawable) {
        controller.bubbleDrawable = bubbleDrawable
        rootView.overlay.add(bubbleDrawable)
        onDispose {
            bubbleDrawable.hide()
            if (controller.bubbleDrawable === bubbleDrawable) {
                controller.bubbleDrawable = null
            }
            rootView.overlay.remove(bubbleDrawable)
        }
    }

    Spacer(
        Modifier.onPlaced { coordinates ->
            bubbleDrawable.anchorTo(coordinates.parentLayoutCoordinates ?: coordinates)
        },
    )

    // 仅长按多选菜单才进入 Compose Popup，平时打字零重组
    val st = controller.menuSwipeState ?: return
    if (!st.isLongPress || st.longPressItems.isEmpty()) return

    val density = LocalDensity.current
    val fontFamily = rememberJiancaiFont()
    val bounds = controller.menuKeyBounds
    val containerBounds = controller.containerBounds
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
}

/**
 * 简彩标准键帽容器：
 * - 支持百度原版字母图集（en26d_n / en26dd_n）在 drawBehind 绘制阶段随按压状态无缝切换，零重组且100%还原原皮肤字体与字号比例；
 * - 使用 Box 叠放角标与居中主字母，横屏矮键盘下字母居中不裁切；
 * - Bounds 使用非 State 容器记录，杜绝布局后二次重组。
 */
@Composable
internal fun JiancaiKeyCap(
    modifier: Modifier = Modifier,
    centerLabel: String = "",
    letterTileChar: Char? = null,
    letterTileHeight: Dp = 30.dp,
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
    val context = LocalContext.current
    val view = LocalView.current
    val sharedPreview = LocalJiancaiPreview.current
    val fontFamily = rememberJiancaiFont()
    val iconBitmap = rememberJiancaiIcon(centerIconName)
    val normalTile = remember(letterTileChar) {
        letterTileChar?.let { JiancaiAssets.letterTile(context, it, pressed = false) }
    }
    val pressedTile = remember(letterTileChar) {
        letterTileChar?.let { JiancaiAssets.letterTile(context, it, pressed = true) }
    }
    val density = LocalDensity.current

    val ownPressedState = remember { mutableStateOf(false) }
    val boundsHolder = remember { KeyBoundsHolder() }
    val callbackHolder = remember {
        JiancaiKeyCallbackHolder(
            onTap = onTap,
            onUp = onUp,
            onDown = onDown,
            onLeft = onLeft,
            onRight = onRight,
            onLongPress = onLongPress,
            onLongPressSelect = onLongPressSelect,
            onPress = onPress,
            onRelease = onRelease,
            onPreviewBubble = onPreviewBubble,
            showPressBubble = showPressBubble,
            sharedPreview = sharedPreview,
        )
    }
    callbackHolder.onTap = onTap
    callbackHolder.onUp = onUp
    callbackHolder.onDown = onDown
    callbackHolder.onLeft = onLeft
    callbackHolder.onRight = onRight
    callbackHolder.onLongPress = onLongPress
    callbackHolder.onLongPressSelect = onLongPressSelect
    callbackHolder.onPress = onPress
    callbackHolder.onRelease = onRelease
    callbackHolder.onPreviewBubble = onPreviewBubble
    callbackHolder.showPressBubble = showPressBubble
    callbackHolder.sharedPreview = sharedPreview

    val hasUp = onUp != null
    val hasDown = onDown != null
    val hasLeft = onLeft != null
    val hasRight = onRight != null
    val hasLongPress = onLongPress != null
    val hasLongPressSelect = onLongPressSelect != null
    val stableTap = remember(callbackHolder) { { callbackHolder.onTap() } }
    val stablePress = remember(callbackHolder, ownPressedState) {
        {
            ownPressedState.value = true
            callbackHolder.onPress?.invoke()
            Unit
        }
    }
    val stableRelease = remember(callbackHolder, ownPressedState, boundsHolder) {
        {
            ownPressedState.value = false
            callbackHolder.sharedPreview?.clearIfOwner(boundsHolder.rect)
            callbackHolder.onRelease?.invoke()
            Unit
        }
    }
    val stablePreview = remember(callbackHolder, boundsHolder, context) {
        { st: SwipeState ->
            val bounds = boundsHolder.rect
            callbackHolder.sharedPreview?.update(
                st,
                bounds,
                enablePressBubble = callbackHolder.showPressBubble,
                context = context,
            )
            callbackHolder.onPreviewBubble?.invoke(st, bounds)
            Unit
        }
    }
    val stableUp = remember(callbackHolder, hasUp) {
        if (hasUp) ({ value: String -> callbackHolder.onUp?.invoke(value); Unit }) else null
    }
    val stableDown = remember(callbackHolder, hasDown) {
        if (hasDown) ({ value: String -> callbackHolder.onDown?.invoke(value); Unit }) else null
    }
    val stableLeft = remember(callbackHolder, hasLeft) {
        if (hasLeft) ({ callbackHolder.onLeft?.invoke(); Unit }) else null
    }
    val stableRight = remember(callbackHolder, hasRight) {
        if (hasRight) ({ callbackHolder.onRight?.invoke(); Unit }) else null
    }
    val stableLongPress = remember(callbackHolder, hasLongPress) {
        if (hasLongPress) ({ callbackHolder.onLongPress?.invoke(); Unit }) else null
    }
    val stableLongPressSelect = remember(callbackHolder, hasLongPressSelect) {
        if (hasLongPressSelect) ({ value: String -> callbackHolder.onLongPressSelect?.invoke(value); Unit }) else null
    }
    val stableLongPressFeedback = remember(view) {
        {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            Unit
        }
    }
    val stableLongPressMenu = remember(callbackHolder, boundsHolder, density.density) {
        { rawItems: List<String>, nearFirst: List<String>, fixedOrder: Boolean ->
            val bounds = boundsHolder.rect
            val container = callbackHolder.sharedPreview?.containerBounds ?: Rect.Zero
            val kbW = container.width.takeIf { it > 0f } ?: (bounds.width * 10f).coerceAtLeast(1f)
            val kbLeft = container.left
            val keyCenterRel = ((bounds.left + bounds.right) * 0.5f) - kbLeft
            val (ordered, anchor) = KeyboardKeyMetrics.longPressMenuOrder(
                items = rawItems,
                nearFirst = nearFirst,
                fixedOrder = fixedOrder,
                keyCenterX = keyCenterRel,
                keyboardWidth = kbW,
            )
            val cells = KeyboardKeyMetrics.longPressTextMenuCells(
                keyLeft = bounds.left - kbLeft,
                keyWidth = bounds.width.coerceAtLeast(1f),
                items = ordered,
                anchor = anchor,
                keyboardWidth = kbW,
                margin = 4f * density.density,
                dpPx = density.density,
            )
            LongPressTextMenu(ordered, anchor, cells.cellWidth)
        }
    }

    val keyActions = remember(
        centerLabel, upText, downText, leftText, rightText,
        stableUp, stableDown, stableLeft, stableRight,
        stableLongPress, stableLongPressSelect,
        longPressItems, longPressCenterItems, longPressTimeoutMillis, longPressBubbleText, freeDirection,
    ) {
        KeyGestureActions(
            text = centerLabel,
            onTap = stableTap,
            onPress = stablePress,
            onRelease = stableRelease,
            onPreview = stablePreview,
            upText = upText,
            downText = downText,
            onUp = stableUp,
            onDown = stableDown,
            leftText = leftText,
            onLeft = stableLeft,
            rightText = rightText,
            onRight = stableRight,
            horizontalThresholdDp = JiancaiTokens.SWIPE_HORIZONTAL_DP,
            verticalThresholdDp = JiancaiTokens.SWIPE_VERTICAL_DP,
            reserveHorizontalSwipe = hasLeft || hasRight,
            keyWidth = boundsHolder.rect.width.coerceAtLeast(1f),
            longPressItems = longPressItems,
            longPressCenterItems = longPressCenterItems,
            longPressTextMenu = stableLongPressMenu,
            onLongPress = stableLongPress,
            onLongPressSelect = stableLongPressSelect,
            onLongPressFeedback = stableLongPressFeedback,
            longPressTimeoutMillis = longPressTimeoutMillis,
            bubbleTimeoutMillis = JiancaiTokens.LONG_PRESS_MS.coerceAtMost(LETTER_BUBBLE_LONG_PRESS_MS),
            longPressBubbleText = longPressBubbleText,
            freeDirection = freeDirection,
            inlineVerticalPreview = false,
            inlineHorizontalPreview = false,
        )
    }
    val currentActions by rememberUpdatedState(keyActions)

    val cornerPx = with(density) { cornerRadius.toPx() }
    val shadowOffsetPx = with(density) { 1.5.dp.toPx() }
    val tileHeightPx = with(density) { letterTileHeight.toPx() }
    val baseBrush = if (isSpecialKey) JiancaiTokens.SpecialKeyBrush else JiancaiTokens.NormalKeyBrush
    val clipShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .onPlaced { boundsHolder.rect = it.boundsInRoot() }
            .pointerInput(reserveDragForGlide) {
                detectExclusiveKeyGestures(reserveDragForGlide = reserveDragForGlide) { currentActions }
            }
            .padding(visualPadding)
            .graphicsLayer()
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
                val tile = if (active) (pressedTile ?: normalTile) else normalTile
                if (tile != null) {
                    val dstH = tileHeightPx.roundToInt().coerceIn(1, size.height.roundToInt().coerceAtLeast(1))
                    val dstW = (dstH * (tile.width.toFloat() / tile.height.coerceAtLeast(1))).roundToInt().coerceAtLeast(1)
                    val dstX = ((size.width - dstW) * 0.5f).roundToInt()
                    val dstY = ((size.height - dstH) * 0.5f).roundToInt()
                    drawImage(
                        image = tile,
                        dstOffset = IntOffset(dstX, dstY),
                        dstSize = IntSize(dstW, dstH),
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
            .clip(clipShape),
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

            if (normalTile == null) {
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
