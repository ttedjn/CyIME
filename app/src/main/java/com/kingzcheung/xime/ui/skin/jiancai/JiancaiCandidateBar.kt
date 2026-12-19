package com.kingzcheung.xime.ui.skin.jiancai

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import android.os.Build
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
 * 百度风格全宽拼音条（原生轻量 View + PopupWindow）：
 * - 全宽不透明深色条贴合候选栏上方，左侧显示大号白色拼音与竖线光标，右侧为 `<` `>` 光标微调按钮；
 * - 抑制 CyIME 原生 PreeditEditorBar 叠加，确保任何编辑态下永远只有这一条拼音栏；
 * - 固定单实例 PopupWindow，所有属性变化做缓存比对，未变化时零额外绘制与测量开销。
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
    var showCaret: Boolean = true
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
    val barHeightPx = remember(density) { with(density) { 40.dp.roundToPx() } }

    class PreeditPopupHolder(
        val popup: PopupWindow,
        val scrollView: HorizontalScrollView,
        val textView: CaretPinyinTextView,
        val leftBtn: ImageView,
        val rightBtn: ImageView,
        val leftChevron: Drawable,
        val rightChevron: Drawable,
        var anchorX: Int = 0,
        var anchorY: Int = 0,
        var anchorWidth: Int = 0,
        var hasAnchor: Boolean = false,
        var lastPreedit: String = "",
        var lastCaret: Int = -1,
        var lastCanLeft: Boolean = false,
        var lastCanRight: Boolean = false,
        var lastShowPreedit: Boolean = false,
        var lastPopupWidth: Int = 0,
    ) {
        val scrollToCaretRunnable = Runnable {
            val childW = textView.width
            val viewW = scrollView.width
            if (childW <= viewW || viewW <= 0) {
                if (scrollView.scrollX != 0) scrollView.scrollTo(0, 0)
                return@Runnable
            }
            val cx = textView.caretOffsetX().toInt()
            val pad = (24f * density.density).toInt()
            val maxScroll = (childW - viewW).coerceAtLeast(0)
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

    val holder = remember(context, barHeightPx) {
        val dp = density.density
        val padLeft = (14f * dp).toInt()
        val padRight = (6f * dp).toInt()
        val btnW = (38f * dp).toInt()
        val bg = android.graphics.drawable.LayerDrawable(
            arrayOf(
                GradientDrawable().apply { setColor(0xFF232323.toInt()) },
                GradientDrawable().apply { setColor(JiancaiTokens.PanelBg.toArgb()) },
            ),
        ).apply {
            setLayerInset(1, 0, 0, 0, (0.75f * dp).toInt().coerceAtLeast(1))
        }
        val textView = CaretPinyinTextView(context, dp).apply {
            setTextColor(0xFFFAFAFA.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = JiancaiAssets.typeface(context)
            maxLines = 1
            isSingleLine = true
            includeFontPadding = false
            setPadding(0, 0, (4f * dp).toInt(), 0)
            setOnClickListener { currentOnClick() }
        }
        val scrollView = HorizontalScrollView(context).apply {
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
            setOnClickListener { currentOnMoveLeft() }
        }
        val rightBtn = ImageView(context).apply {
            setImageDrawable(rightChevron)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = "右移拼音光标"
            isEnabled = false
            setOnClickListener { currentOnMoveRight() }
        }
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg
            setPadding(padLeft, 0, padRight, 0)
            setOnClickListener { currentOnClick() }
            addView(
                scrollView,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f,
                ),
            )
            addView(leftBtn, LinearLayout.LayoutParams(btnW, ViewGroup.LayoutParams.MATCH_PARENT))
            addView(rightBtn, LinearLayout.LayoutParams(btnW, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val popup = PopupWindow(
            bar,
            ViewGroup.LayoutParams.MATCH_PARENT,
            barHeightPx,
            false,
        ).apply {
            setBackgroundDrawable(null)
            isTouchable = true
            isFocusable = false
            isOutsideTouchable = false
            isClippingEnabled = false
            isAttachedInDecor = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setIsLaidOutInScreen(true)
            }
            animationStyle = 0
        }
        PreeditPopupHolder(popup, scrollView, textView, leftBtn, rightBtn, leftChevron, rightChevron)
    }

    DisposableEffect(holder) {
        onDispose {
            runCatching {
                if (holder.popup.isShowing) holder.popup.dismiss()
            }
        }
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
        if (textChanged || caretChanged) {
            holder.scrollView.removeCallbacks(holder.scrollToCaretRunnable)
            holder.scrollView.post(holder.scrollToCaretRunnable)
        }
        if (holder.lastCanLeft != canMoveLeft || !holder.lastShowPreedit) {
            holder.lastCanLeft = canMoveLeft
            holder.leftBtn.isEnabled = canMoveLeft
            holder.leftChevron.setTint(if (canMoveLeft) 0xFFD0D0D0.toInt() else 0xFF5A5A5A.toInt())
        }
        if (holder.lastCanRight != canMoveRight || !holder.lastShowPreedit) {
            holder.lastCanRight = canMoveRight
            holder.rightBtn.isEnabled = canMoveRight
            holder.rightChevron.setTint(if (canMoveRight) 0xFFD0D0D0.toInt() else 0xFF5A5A5A.toInt())
        }
        holder.lastShowPreedit = true
        if (!holder.hasAnchor || hostView.windowToken == null || !hostView.isAttachedToWindow) return
        val targetW = holder.anchorWidth.takeIf { it > 0 } ?: hostView.width.takeIf { it > 0 } ?: return
        val targetX = holder.anchorX
        val targetY = holder.anchorY - barHeightPx
        runCatching {
            if (!holder.popup.isShowing) {
                holder.popup.width = targetW
                holder.lastPopupWidth = targetW
                holder.popup.showAtLocation(hostView, Gravity.NO_GRAVITY, targetX, targetY)
            } else if (holder.lastPopupWidth != targetW) {
                holder.lastPopupWidth = targetW
                holder.popup.update(targetX, targetY, targetW, barHeightPx)
            }
        }
    }

    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.dp)
            .onPlaced { coords ->
                val pos = coords.positionOnScreen()
                val nextX = pos.x.toInt()
                val nextY = pos.y.toInt()
                val nextW = coords.size.width
                val moved = !holder.hasAnchor || holder.anchorX != nextX || holder.anchorY != nextY || holder.anchorWidth != nextW
                holder.anchorX = nextX
                holder.anchorY = nextY
                holder.anchorWidth = nextW
                holder.hasAnchor = true
                if (showPreedit && moved && holder.popup.isShowing && hostView.windowToken != null) {
                    val targetW = nextW.takeIf { it > 0 } ?: hostView.width
                    holder.lastPopupWidth = targetW
                    runCatching {
                        holder.popup.update(nextX, nextY - barHeightPx, targetW, barHeightPx)
                    }
                } else {
                    syncPopup()
                }
            },
    )

    SideEffect { syncPopup() }
}

/**
 * 简彩输入/联想态候选栏（空闲与遮罩面板的工具栏直接使用 CyIME 原版 CandidateBar）：
 * - 纯净横向候选流（Row + horizontalScroll，无注释拼音干扰）；
 * - 选词后等待联想候选的短暂空窗期（holdingBar）继续稳住当前简彩候选内容，绝不闪回原版 UI；
 * - 右上角点击直接关闭输入法。
 */
private class CandidateClickHolder(
    var bridge: JiancaiActionBridge,
    var hasCandidates: Boolean,
    var hasAssociation: Boolean,
    var onCandidateSelect: (Int) -> Unit,
    var onAssociationSelect: (Int) -> Unit,
)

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
        CandidateClickHolder(bridge, hasCandidates, hasAssociation, onCandidateSelect, onAssociationSelect)
    }
    clickHolder.bridge = bridge
    clickHolder.hasCandidates = hasCandidates
    clickHolder.hasAssociation = hasAssociation
    clickHolder.onCandidateSelect = onCandidateSelect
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
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                enabled = itemEnabled,
                                onClick = onClick,
                            )
                            .padding(horizontal = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = word,
                            color = if (isFirst) JiancaiTokens.CandidateFirst else JiancaiTokens.CandidateNormal,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Normal,
                            fontFamily = fontFamily,
                            maxLines = 1,
                        )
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
