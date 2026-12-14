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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.ui.keyboard.LocalKeyboardCardTopCorner
import com.kingzcheung.xime.ui.keyboard.PreeditTabCornerFill
import kotlinx.coroutines.delay

private const val JIANCAI_PREEDIT_WINDOW_KEEP_MS = 5_000L

private val PreeditCapsuleShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
private val CandidateItemShape = RoundedCornerShape(6.dp)

private val PreeditPopupShownProps = PopupProperties(
    flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_IGNORE_CHEEK_PRESSES or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
    dismissOnBackPress = false,
    dismissOnClickOutside = false,
)

private val PreeditPopupHiddenProps = PopupProperties(
    flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_IGNORE_CHEEK_PRESSES or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
    dismissOnBackPress = false,
    dismissOnClickOutside = false,
)

/**
 * 独立托管的悬浮拼音胶囊窗口：
 * - 外层固定 `280dp x (28dp + cardTopCorner)` 透明槽位，连打时不改 Android Popup 窗口宽高（0 次 WindowManager.updateViewLayout）；
 * - 去掉底边线并用 PreeditTabCornerFill 填平候选栏左上角的卡片圆角缺口，使拼音条与候选词栏严丝合缝连成一体；
 * - 提交上屏后保留 5 秒复用窗口（连词切换 0 次建拆窗口卡顿）。
 */
@Composable
internal fun JiancaiPreeditPopup(
    preedit: String,
    onClick: () -> Unit,
) {
    val showPreedit = preedit.isNotEmpty()
    var preeditWindowOpen by remember { mutableStateOf(false) }
    if (showPreedit) {
        SideEffect { preeditWindowOpen = true }
    } else if (preeditWindowOpen) {
        LaunchedEffect(Unit) {
            delay(JIANCAI_PREEDIT_WINDOW_KEEP_MS)
            preeditWindowOpen = false
        }
    }
    if (!showPreedit && !preeditWindowOpen) return

    val density = LocalDensity.current
    val fontFamily = rememberJiancaiFont()
    val cardTopCorner = LocalKeyboardCardTopCorner.current
    val yPx = remember(density) { with(density) { (-28).dp.roundToPx() } }

    Popup(
        alignment = Alignment.TopStart,
        offset = IntOffset(0, yPx),
        properties = if (showPreedit) PreeditPopupShownProps else PreeditPopupHiddenProps,
    ) {
        Box(
            modifier = Modifier
                .width(280.dp)
                .height(28.dp + cardTopCorner),
            contentAlignment = Alignment.TopStart,
        ) {
            if (!showPreedit) {
                Spacer(
                    Modifier
                        .size(1.dp)
                        .alpha(0f)
                        .clearAndSetSemantics {},
                )
            } else {
                Column(horizontalAlignment = Alignment.Start) {
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(PreeditCapsuleShape)
                            .background(JiancaiTokens.PanelBg)
                            .clickable(onClick = onClick)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = preedit,
                            color = JiancaiTokens.TextPressed,
                            fontSize = 15.sp,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 240.dp),
                        )
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "编辑拼音",
                            tint = JiancaiTokens.HintText,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    if (cardTopCorner > 0.dp) {
                        PreeditTabCornerFill(
                            radius = cardTopCorner,
                            color = JiancaiTokens.PanelBg,
                            mirrored = false,
                        )
                    }
                }
            }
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
internal fun JiancaiCandidateBar(
    candidateState: State<CandidateState>,
    bridge: JiancaiActionBridge,
    holdingWords: List<String> = emptyList(),
    onCandidateSelect: (Int) -> Unit,
    onAssociationSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = candidateState.value
    val fontFamily = rememberJiancaiFont()
    val scrollState = rememberScrollState()
    val hasCandidates = cs.candidates.isNotEmpty() || cs.isComposing || cs.inputText.isNotEmpty()
    val rawWords = when {
        hasCandidates -> cs.candidates
        cs.associationCandidates.isNotEmpty() -> cs.associationCandidates
        else -> holdingWords
    }
    val visibleWords = if (rawWords.size > 30) rawWords.take(30) else rawWords

    LaunchedEffect(visibleWords) {
        if (scrollState.value != 0) {
            scrollState.scrollTo(0)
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
            visibleWords.forEachIndexed { idx, word ->
                val isFirst = idx == 0 && hasCandidates
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(CandidateItemShape)
                        .clickable(enabled = hasCandidates || cs.associationCandidates.isNotEmpty()) {
                            bridge.pressSound("cand_$idx")
                            if (hasCandidates) onCandidateSelect(idx) else onAssociationSelect(idx)
                        }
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

        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 40.dp)
                .clip(CandidateItemShape)
                .clickable { bridge.hideKeyboard() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardHide,
                contentDescription = "关闭输入法",
                tint = JiancaiTokens.TextPrimary,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}
