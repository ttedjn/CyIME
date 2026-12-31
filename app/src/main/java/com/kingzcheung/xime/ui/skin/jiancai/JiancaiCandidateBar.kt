package com.kingzcheung.xime.ui.skin.jiancai

import android.view.WindowManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.kingzcheung.xime.ui.keyboard.LocalPreeditJoin
import com.kingzcheung.xime.ui.keyboard.PreeditJoin
import kotlin.math.roundToInt
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.service.showsTypedEnglishWord

private val CandidateItemShape = RoundedCornerShape(6.dp)

/**
 * 简彩拼音条（原生轻量 View + 单实例 PopupWindow 双态切换）：
 * - 常规打字（isEditing = false）：紧凑圆角小签（左对齐拼音 + 铅笔编辑图标，无光标、无左右箭头）；
 * - 点击编辑（isEditing = true）：展开为百度风格全宽深色编辑条（20sp 白字 + 竖线光标 + 右侧 `<` `>` 光标微调按钮）；
 * - 抑制 CyIME 原生 PreeditEditorBar 叠加，确保任何状态下永远只有这一条拼音栏；
 * - 所有属性变化做缓存比对，未变化时零额外绘制与测量开销。
 */
private class CaretPinyinTextView(context: android.content.Context, dp: Float) : TextView(context) {
    private val caretPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFAFAFA.toInt()
        strokeWidth = 1.6f * dp
        strokeCap = Paint.Cap.ROUND
    }
    private val caretInsetPx = 2f * dp
    var caretIndex: Int = 0
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }
    var showCaret: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    fun caretOffsetX(): Float {
        val t = text ?: return 0f
        val l = layout ?: return paint.measureText(t, 0, caretIndex.coerceIn(0, t.length))
        val idx = caretIndex.coerceIn(0, t.length)
        return l.getPrimaryHorizontal(idx)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!showCaret) return
        val t = text ?: return
        val l = layout ?: return
        val idx = caretIndex.coerceIn(0, t.length)
        val x = (l.getPrimaryHorizontal(idx) + compoundPaddingLeft).coerceIn(
            compoundPaddingLeft.toFloat(),
            (width - compoundPaddingRight).toFloat().coerceAtLeast(compoundPaddingLeft.toFloat()),
        )
        val top = (l.getLineTop(0) + compoundPaddingTop + caretInsetPx)
        val bottom = (l.getLineBottom(0) + compoundPaddingTop - caretInsetPx)
            .coerceAtLeast(top + 4f)
        canvas.drawLine(x, top, x, bottom, caretPaint)
    }
}

@Composable
internal fun JiancaiPreeditPopup(
    preedit: String,
    isEditing: Boolean = false,
    caretIndex: Int = preedit.length,
    canMoveLeft: Boolean = false,
    canMoveRight: Boolean = false,
    onClick: () -> Unit,
    onMoveLeft: () -> Unit = {},
    onMoveRight: () -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val hostView = LocalView.current
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnMoveLeft by rememberUpdatedState(onMoveLeft)
    val currentOnMoveRight by rememberUpdatedState(onMoveRight)
    val showPreedit = preedit.isNotEmpty()
    val clampedCaret = caretIndex.coerceIn(0, preedit.length)
    val compactHeightPx = remember(density) { with(density) { 28.dp.roundToPx() } }
    val editHeightPx = remember(density) { with(density) { 40.dp.roundToPx() } }
    val activeHeightPx = if (isEditing) editHeightPx else compactHeightPx
    val join = LocalPreeditJoin.current

    class PreeditPopupHolder(
        val popup: PopupWindow,
        val bar: LinearLayout,
        val scrollView: HorizontalScrollView,
        val textView: CaretPinyinTextView,
        val editIcon: ImageView,
        val leftBtn: ImageView,
        val rightBtn: ImageView,
        val leftChevron: Drawable,
        val rightChevron: Drawable,
        val compactBg: Drawable,
        val editBg: Drawable,
        val dp: Float,
        var isEditingMode: Boolean = false,
        val scrollModeSetter: (Boolean) -> Unit = {},
        var anchorX: Int = 0,
        var anchorY: Int = 0,
        var anchorWidth: Int = 0,
        var hasAnchor: Boolean = false,
        var lastPreedit: String = "",
        var lastCaret: Int = -1,
        var lastCanLeft: Boolean = false,
        var lastCanRight: Boolean = false,
        var lastShowPreedit: Boolean = false,
        var lastEditing: Boolean? = null,
        var lastPopupWidth: Int = 0,
        var lastPopupHeight: Int = 0,
    ) {
        val scrollToCaretRunnable = Runnable {
            val childW = textView.width
            val viewW = scrollView.width
            if (childW <= viewW || viewW <= 0) {
                if (scrollView.scrollX != 0) scrollView.scrollTo(0, 0)
                return@Runnable
            }
            val maxScroll = (childW - viewW).coerceAtLeast(0)
            if (!isEditingMode) {
                if (scrollView.scrollX != maxScroll) scrollView.scrollTo(maxScroll, 0)
                return@Runnable
            }
            val cx = textView.caretOffsetX().toInt()
            val pad = (24f * dp).toInt()
            val target = when {
                cx + pad > scrollView.scrollX + viewW -> (cx + pad - viewW).coerceIn(0, maxScroll)
                cx - pad < scrollView.scrollX -> (cx - pad).coerceIn(0, maxScroll)
                else -> scrollView.scrollX.coerceIn(0, maxScroll)
            }
            if (target != scrollView.scrollX) {
                scrollView.scrollTo(target, 0)
            }
        }
    }

    val holder = remember(context, compactHeightPx, editHeightPx, join) {
        val dp = density.density
        val cornerPx = 6f * dp
        val btnW = (38f * dp).toInt()
        val maxCompactScrollPx = (240f * dp).toInt()
        fun barBackground(color: Int, rounded: Boolean) = GradientDrawable().apply {
            setColor(color)
            if (rounded) cornerRadii = floatArrayOf(cornerPx, cornerPx, cornerPx, cornerPx, 0f, 0f, 0f, 0f)
        }
        val compactBg = barBackground(JiancaiTokens.PanelBg.toArgb(), true)
        val editBg = android.graphics.drawable.LayerDrawable(
            arrayOf(
                barBackground(0xFF232323.toInt(), join != null),
                barBackground(JiancaiTokens.PanelBg.toArgb(), join != null),
            ),
        ).apply {
            setLayerInset(1, 0, 0, 0, (0.75f * dp).toInt().coerceAtLeast(1))
        }
        val textView = CaretPinyinTextView(context, dp).apply {
            setTextColor(0xFFFAFAFA.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = JiancaiAssets.typeface(context)
            maxLines = 1
            isSingleLine = true
            includeFontPadding = false
            setPadding(0, 0, (4f * dp).toInt(), 0)
            setOnClickListener { currentOnClick() }
        }
        var scrollViewEditingMode = false
        val scrollView = object : HorizontalScrollView(context) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                if (!scrollViewEditingMode) {
                    val cappedSpec = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) {
                        MeasureSpec.makeMeasureSpec(maxCompactScrollPx, MeasureSpec.AT_MOST)
                    } else {
                        MeasureSpec.makeMeasureSpec(
                            minOf(MeasureSpec.getSize(widthMeasureSpec), maxCompactScrollPx),
                            MeasureSpec.AT_MOST,
                        )
                    }
                    super.onMeasure(cappedSpec, heightMeasureSpec)
                } else {
                    super.onMeasure(widthMeasureSpec, heightMeasureSpec)
                }
            }
        }.apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isFillViewport = false
            addView(
                textView,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
            setOnClickListener { currentOnClick() }
        }

        val pencilDrawable = object : Drawable() {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = JiancaiTokens.HintText.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 1.35f * dp
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            private val path = Path()
            override fun draw(canvas: Canvas) {
                val w = bounds.width().toFloat()
                val h = bounds.height().toFloat()
                if (w <= 0f || h <= 0f) return
                path.reset()
                path.moveTo(w * 0.16f, h * 0.84f)
                path.lineTo(w * 0.22f, h * 0.62f)
                path.lineTo(w * 0.72f, h * 0.12f)
                path.lineTo(w * 0.88f, h * 0.28f)
                path.lineTo(w * 0.38f, h * 0.78f)
                path.close()
                canvas.drawPath(path, paint)
                canvas.drawLine(w * 0.60f, h * 0.24f, w * 0.76f, h * 0.40f, paint)
            }
            override fun setAlpha(alpha: Int) { paint.alpha = alpha }
            override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }
        val editIcon = ImageView(context).apply {
            setImageDrawable(pencilDrawable)
            val iconSize = (13f * dp).toInt()
            layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                leftMargin = (5f * dp).toInt()
            }
            setOnClickListener { currentOnClick() }
        }

        fun makeChevron(pointLeft: Boolean): Drawable = object : Drawable() {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF5A5A5A.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 1.9f * dp
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            private val path = Path()
            override fun draw(canvas: Canvas) {
                val w = bounds.width().toFloat()
                val h = bounds.height().toFloat()
                if (w <= 0f || h <= 0f) return
                val cx = w * 0.5f
                val cy = h * 0.5f
                val dx = 4.2f * dp
                val dy = 7.2f * dp
                path.reset()
                if (pointLeft) {
                    path.moveTo(cx + dx, cy - dy)
                    path.lineTo(cx - dx, cy)
                    path.lineTo(cx + dx, cy + dy)
                } else {
                    path.moveTo(cx - dx, cy - dy)
                    path.lineTo(cx + dx, cy)
                    path.lineTo(cx - dx, cy + dy)
                }
                canvas.drawPath(path, paint)
            }
            override fun setAlpha(alpha: Int) { paint.alpha = alpha }
            override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
            override fun setTint(tintColor: Int) { paint.color = tintColor; invalidateSelf() }
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }

        val leftChevron = makeChevron(pointLeft = true)
        val rightChevron = makeChevron(pointLeft = false)
        val leftBtn = ImageView(context).apply {
            setImageDrawable(leftChevron)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = "左移拼音光标"
            isEnabled = false
            visibility = View.GONE
            setOnClickListener { currentOnMoveLeft() }
        }
        val rightBtn = ImageView(context).apply {
            setImageDrawable(rightChevron)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = "右移拼音光标"
            isEnabled = false
            visibility = View.GONE
            setOnClickListener { currentOnMoveRight() }
        }
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = compactBg
            val padH = (10f * dp).toInt()
            setPadding(padH, 0, padH, 0)
            setOnClickListener { currentOnClick() }
            addView(
                scrollView,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
            addView(editIcon)
            addView(leftBtn, LinearLayout.LayoutParams(btnW, ViewGroup.LayoutParams.MATCH_PARENT))
            addView(rightBtn, LinearLayout.LayoutParams(btnW, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val popup = PopupWindow(
            bar,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            compactHeightPx,
            false,
        ).apply {
            setBackgroundDrawable(null)
            isTouchable = true
            isFocusable = false
            isOutsideTouchable = false
            isClippingEnabled = false
            isAttachedInDecor = false
            if (com.kingzcheung.xime.platform.AndroidPlatform.popupScreenLayout) {
                setIsLaidOutInScreen(true)
            }
            animationStyle = 0
        }
        PreeditPopupHolder(
            popup = popup,
            bar = bar,
            scrollView = scrollView,
            textView = textView,
            editIcon = editIcon,
            leftBtn = leftBtn,
            rightBtn = rightBtn,
            leftChevron = leftChevron,
            rightChevron = rightChevron,
            compactBg = compactBg,
            editBg = editBg,
            dp = dp,
            isEditingMode = false,
            scrollModeSetter = { editing -> scrollViewEditingMode = editing },
        )
    }

    DisposableEffect(holder) {
        onDispose {
            join?.value = PreeditJoin.None
            runCatching {
                if (holder.popup.isShowing) holder.popup.dismiss()
            }
        }
    }

    fun applyModeIfNeeded() {
        if (holder.lastEditing == isEditing) return
        holder.lastEditing = isEditing
        holder.isEditingMode = isEditing
        holder.scrollModeSetter(isEditing)
        val dp = holder.dp
        val lp = holder.scrollView.layoutParams as LinearLayout.LayoutParams
        if (isEditing) {
            holder.bar.background = holder.editBg
            holder.bar.setPadding((14f * dp).toInt(), 0, (6f * dp).toInt(), 0)
            lp.width = 0
            lp.weight = 1f
            holder.scrollView.layoutParams = lp
            holder.textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            holder.textView.showCaret = true
            holder.editIcon.visibility = View.GONE
            holder.leftBtn.visibility = View.VISIBLE
            holder.rightBtn.visibility = View.VISIBLE
        } else {
            holder.bar.background = holder.compactBg
            val padH = (10f * dp).toInt()
            holder.bar.setPadding(padH, 0, padH, 0)
            lp.width = ViewGroup.LayoutParams.WRAP_CONTENT
            lp.weight = 0f
            holder.scrollView.layoutParams = lp
            holder.textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            holder.textView.showCaret = false
            holder.editIcon.visibility = View.VISIBLE
            holder.leftBtn.visibility = View.GONE
            holder.rightBtn.visibility = View.GONE
        }
        holder.bar.requestLayout()
    }

    fun syncPopup() {
        if (!showPreedit) {
            if (holder.lastShowPreedit || holder.popup.isShowing) {
                holder.lastShowPreedit = false
                if (holder.popup.isShowing) {
                    runCatching { holder.popup.dismiss() }
                }
            }
            return
        }
        val modeChanged = holder.lastEditing != isEditing
        applyModeIfNeeded()
        val textChanged = holder.lastPreedit != preedit
        val caretChanged = holder.lastCaret != clampedCaret
        if (textChanged) {
            holder.lastPreedit = preedit
            holder.textView.text = preedit
        }
        if (caretChanged) {
            holder.lastCaret = clampedCaret
            holder.textView.caretIndex = clampedCaret
        }
        if (textChanged || caretChanged || modeChanged) {
            holder.scrollView.removeCallbacks(holder.scrollToCaretRunnable)
            holder.scrollView.post(holder.scrollToCaretRunnable)
        }
        if (isEditing && (holder.lastCanLeft != canMoveLeft || modeChanged || !holder.lastShowPreedit)) {
            holder.lastCanLeft = canMoveLeft
            holder.leftBtn.isEnabled = canMoveLeft
            holder.leftChevron.setTint(if (canMoveLeft) 0xFFD0D0D0.toInt() else 0xFF5A5A5A.toInt())
        }
        if (isEditing && (holder.lastCanRight != canMoveRight || modeChanged || !holder.lastShowPreedit)) {
            holder.lastCanRight = canMoveRight
            holder.rightBtn.isEnabled = canMoveRight
            holder.rightChevron.setTint(if (canMoveRight) 0xFFD0D0D0.toInt() else 0xFF5A5A5A.toInt())
        }
        holder.lastShowPreedit = true
        if (!holder.hasAnchor || hostView.windowToken == null || !hostView.isAttachedToWindow) return
        val targetW = if (isEditing) {
            holder.anchorWidth.takeIf { it > 0 } ?: hostView.width.takeIf { it > 0 } ?: return
        } else {
            ViewGroup.LayoutParams.WRAP_CONTENT
        }
        val targetX = holder.anchorX
        val targetY = holder.anchorY - activeHeightPx
        runCatching {
            if (!holder.popup.isShowing) {
                holder.popup.width = targetW
                holder.popup.height = activeHeightPx
                holder.lastPopupWidth = targetW
                holder.lastPopupHeight = activeHeightPx
                holder.popup.showAtLocation(hostView, Gravity.NO_GRAVITY, targetX, targetY)
            } else if (modeChanged || holder.lastPopupWidth != targetW || holder.lastPopupHeight != activeHeightPx) {
                holder.lastPopupWidth = targetW
                holder.lastPopupHeight = activeHeightPx
                holder.popup.update(targetX, targetY, targetW, activeHeightPx)
            }
        }
    }

    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.dp)
            .onPlaced { coords ->
                val pos = coords.positionOnScreen()
                val nextX = pos.x.roundToInt()
                val nextY = pos.y.roundToInt()
                val nextW = coords.size.width
                val moved = !holder.hasAnchor || holder.anchorX != nextX || holder.anchorY != nextY || holder.anchorWidth != nextW
                holder.anchorX = nextX
                holder.anchorY = nextY
                holder.anchorWidth = nextW
                holder.hasAnchor = true
                if (showPreedit && moved && holder.popup.isShowing && hostView.windowToken != null) {
                    val targetW = if (isEditing) {
                        nextW.takeIf { it > 0 } ?: hostView.width
                    } else {
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    }
                    holder.lastPopupWidth = targetW
                    holder.lastPopupHeight = activeHeightPx
                    runCatching {
                        holder.popup.update(nextX, nextY - activeHeightPx, targetW, activeHeightPx)
                    }
                } else {
                    syncPopup()
                }
            },
    )

    SideEffect {
        syncPopup()
        join?.value = when {
            !showPreedit -> PreeditJoin.None
            isEditing -> PreeditJoin.Full
            else -> PreeditJoin.Left
        }
    }
}

/**
 * 简彩输入/联想态候选栏（空闲与遮罩面板的工具栏直接使用 CyIME 原版 CandidateBar）：
 * - 纯净横向候选流（Row + horizontalScroll，无注释拼音干扰）；
 * - 选词后等待联想候选的短暂空窗期（holdingBar）继续稳住当前简彩候选内容，绝不闪回原版 UI；
 * - 右上角点击直接关闭输入法。
 */
@Composable
internal fun JiancaiCandidateLabel(
    word: String,
    first: Boolean,
    family: androidx.compose.ui.text.font.FontFamily,
    composing: Boolean,
    expanded: Boolean = false,
) {
    val marks = if (composing) com.kingzcheung.xime.ui.keyboard.LocalCorrectedCandidates.current[word] else null
    val fullScheme = com.kingzcheung.xime.ui.keyboard.LocalCorrectionFullScheme.current
    val reading = remember(marks, fullScheme) {
        marks?.takeIf { it.isNotBlank() }?.let {
            com.kingzcheung.xime.ui.keyboard.correctionAnnotatedString(it, JiancaiTokens.HintText, fullScheme)
        }
    }
    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(word, color = if (first) JiancaiTokens.CandidateFirst else JiancaiTokens.CandidateNormal,
            fontSize = if (expanded) 18.sp else 19.sp, lineHeight = 22.sp, fontFamily = family,
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        if (!reading.isNullOrEmpty()) {
            Text(reading, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

private class CandidateClickHolder(
    var bridge: JiancaiActionBridge,
    var hasCandidates: Boolean,
    var hasAssociation: Boolean,
    var onCandidateSelect: (Int) -> Unit,
    var onCandidateLongClick: ((Int) -> Unit)?,
    var onAssociationSelect: (Int) -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun JiancaiCandidateBar(
    candidateState: State<CandidateState>,
    bridge: JiancaiActionBridge,
    holdingWords: List<String> = emptyList(),
    holdingIsComposing: Boolean = false,
    holdingIsAssociation: Boolean = false,
    candidatePageExpanded: Boolean = false,
    onToggleExpandCandidates: (() -> Unit)? = null,
    onClearAssociation: (() -> Unit)? = null,
    onCandidateSelect: (Int) -> Unit,
    onCandidateLongClick: ((Int) -> Unit)? = null,
    onAssociationSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = candidateState.value
    val fontFamily = rememberJiancaiFont()
    val scrollState = rememberScrollState()
    val scrollResetScope = rememberCoroutineScope()
    val hasCandidates = cs.candidates.isNotEmpty() || cs.isComposing || cs.inputText.isNotEmpty()
    val associationWords = remember(cs.showsTypedEnglishWord, cs.pendingEnglishText, cs.associationCandidates) {
        if (cs.showsTypedEnglishWord) {
            listOf(cs.pendingEnglishText) + cs.associationCandidates
        } else {
            cs.associationCandidates
        }
    }
    val hasAssociation = associationWords.isNotEmpty()
    val clickHolder = remember {
        CandidateClickHolder(bridge, hasCandidates, hasAssociation, onCandidateSelect, onCandidateLongClick, onAssociationSelect)
    }
    clickHolder.bridge = bridge
    clickHolder.hasCandidates = hasCandidates
    clickHolder.hasAssociation = hasAssociation
    clickHolder.onCandidateSelect = onCandidateSelect
    clickHolder.onCandidateLongClick = onCandidateLongClick
    clickHolder.onAssociationSelect = onAssociationSelect

    val holdingComposing = !hasCandidates && !hasAssociation &&
        holdingWords.isNotEmpty() && holdingIsComposing
    val holdingAssociation = !hasCandidates && !hasAssociation &&
        holdingWords.isNotEmpty() && holdingIsAssociation
    val rawWords = when {
        hasCandidates -> cs.candidates
        hasAssociation -> associationWords
        else -> holdingWords
    }
    val visibleWords = remember(rawWords) {
        if (rawWords.size > 30) rawWords.take(30) else rawWords
    }
    val lastWordsHolder = remember { arrayOfNulls<List<String>>(1) }
    SideEffect {
        if (lastWordsHolder[0] !== visibleWords) {
            lastWordsHolder[0] = visibleWords
            if (scrollState.value != 0) {
                scrollResetScope.launch { scrollState.scrollTo(0) }
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(JiancaiTokens.PanelBg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(scrollState)
                .padding(start = 12.dp, end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val itemEnabled = hasCandidates || hasAssociation
            val enableLongClick = hasCandidates && onCandidateLongClick != null
            visibleWords.forEachIndexed { idx, word ->
                key(idx) {
                    val isFirst = idx == 0 && hasCandidates
                    val onClick = remember(clickHolder, idx) {
                        {
                            clickHolder.bridge.pressSound("cand_$idx")
                            if (clickHolder.hasCandidates) clickHolder.onCandidateSelect(idx)
                            else clickHolder.onAssociationSelect(idx)
                        }
                    }
                    val onLongClick = remember(clickHolder, idx, enableLongClick) {
                        if (!enableLongClick) null else {
                            {
                                if (clickHolder.hasCandidates) {
                                    clickHolder.onCandidateLongClick?.invoke(idx)
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .combinedClickable(
                                interactionSource = null,
                                indication = null,
                                enabled = itemEnabled,
                                onClick = onClick,
                                onLongClick = onLongClick,
                            )
                            .padding(horizontal = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        JiancaiCandidateLabel(word, isFirst, fontFamily, composing = hasCandidates)
                    }
                }
            }
        }

        val showExpandAction = (hasCandidates || cs.hasExpandedExtras || holdingComposing || candidatePageExpanded) &&
            onToggleExpandCandidates != null
        val showClearAssocAction = !hasCandidates && !holdingComposing && !candidatePageExpanded &&
            (associationWords.isNotEmpty() || holdingAssociation) && onClearAssociation != null

        if (showExpandAction) {
            Box(
                modifier = Modifier
                    .size(width = 38.dp, height = 40.dp)
                    .clip(CandidateItemShape)
                    .clickable(enabled = hasCandidates || candidatePageExpanded) { onToggleExpandCandidates() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (candidatePageExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = if (candidatePageExpanded) "收起候选词" else "展开更多候选词",
                    tint = JiancaiTokens.TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        } else if (showClearAssocAction) {
            Box(
                modifier = Modifier
                    .size(width = 38.dp, height = 40.dp)
                    .clip(CandidateItemShape)
                    .clickable(enabled = associationWords.isNotEmpty()) { onClearAssociation() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "关闭联想",
                    tint = JiancaiTokens.HintText,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .size(width = 38.dp, height = 40.dp)
                .clip(CandidateItemShape)
                .clickable { bridge.hideKeyboard() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardHide,
                contentDescription = "关闭输入法",
                tint = JiancaiTokens.TextPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
