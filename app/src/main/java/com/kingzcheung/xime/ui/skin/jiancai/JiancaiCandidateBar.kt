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
 * 独立托管的悬浮拼音胶囊窗口（原生轻量 View + PopupWindow）：
 * - 不在第二窗口启动 Compose Recomposer / TextLayout，打字与删除每次只刷新单行 TextView 文本；
 * - 工具栏顶部已永久直角，无需再补角，与候选词栏严丝合缝连成一体；
 * - 固定单实例 PopupWindow 随宿主生命周期释放，空闲时自动 dismiss 避免遮挡上方触摸。
 */
@Composable
internal fun JiancaiPreeditPopup(
    preedit: String,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val hostView = LocalView.current
    val currentOnClick by rememberUpdatedState(onClick)
    val showPreedit = preedit.isNotEmpty()
    val tabHeightPx = remember(density) { with(density) { 28.dp.roundToPx() } }

    class PreeditPopupHolder(
        val popup: PopupWindow,
        val scrollView: HorizontalScrollView,
        val textView: TextView,
        var anchorX: Int = 0,
        var anchorY: Int = 0,
        var hasAnchor: Boolean = false,
        var lastPreedit: String = "",
        var lastShowPreedit: Boolean = false,
    ) {
        val scrollEndRunnable = Runnable {
            val child = scrollView.getChildAt(0)
            if (child != null && child.width > scrollView.width) {
                scrollView.scrollTo(child.width - scrollView.width, 0)
            }
        }
    }

    val holder = remember(context, tabHeightPx) {
        val dp = density.density
        val cornerPx = 6f * dp
        val padH = (10f * dp).toInt()
        val gapPx = (5f * dp).toInt()
        val maxScrollWidthPx = (220f * dp).toInt()
        val bg = GradientDrawable().apply {
            setColor(JiancaiTokens.PanelBg.toArgb())
            cornerRadii = floatArrayOf(cornerPx, cornerPx, cornerPx, cornerPx, 0f, 0f, 0f, 0f)
        }
        val textView = TextView(context).apply {
            setTextColor(JiancaiTokens.TextPressed.toArgb())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = JiancaiAssets.typeface(context)
            maxLines = 1
            isSingleLine = true
            includeFontPadding = false
        }
        val scrollView = object : HorizontalScrollView(context) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val cappedSpec = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) {
                    MeasureSpec.makeMeasureSpec(maxScrollWidthPx, MeasureSpec.AT_MOST)
                } else {
                    MeasureSpec.makeMeasureSpec(
                        minOf(MeasureSpec.getSize(widthMeasureSpec), maxScrollWidthPx),
                        MeasureSpec.AT_MOST,
                    )
                }
                super.onMeasure(cappedSpec, heightMeasureSpec)
            }
        }.apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(
                textView,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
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
                // 简洁的右下斜向编辑铅笔轮廓（0..1 归一化到实际像素尺寸）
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
                leftMargin = gapPx
            }
        }
        val pill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg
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
        }
        val popup = PopupWindow(
            pill,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            tabHeightPx,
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
        PreeditPopupHolder(popup, scrollView, textView)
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
        if (textChanged) {
            holder.lastPreedit = preedit
            holder.textView.text = preedit
            if (preedit.length > 6) {
                holder.scrollView.removeCallbacks(holder.scrollEndRunnable)
                holder.scrollView.post(holder.scrollEndRunnable)
            }
        }
        holder.lastShowPreedit = true
        if (!holder.hasAnchor || hostView.windowToken == null || !hostView.isAttachedToWindow) return
        if (!holder.popup.isShowing) {
            val targetX = holder.anchorX
            val targetY = holder.anchorY - tabHeightPx
            runCatching {
                holder.popup.showAtLocation(hostView, Gravity.NO_GRAVITY, targetX, targetY)
            }
        }
    }

    Spacer(
        modifier = Modifier
            .size(0.dp)
            .onPlaced { coords ->
                val pos = coords.positionOnScreen()
                val nextX = pos.x.toInt()
                val nextY = pos.y.toInt()
                val moved = !holder.hasAnchor || holder.anchorX != nextX || holder.anchorY != nextY
                holder.anchorX = nextX
                holder.anchorY = nextY
                holder.hasAnchor = true
                if (showPreedit && moved && holder.popup.isShowing && hostView.windowToken != null) {
                    runCatching {
                        holder.popup.update(nextX, nextY - tabHeightPx, -1, -1)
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
