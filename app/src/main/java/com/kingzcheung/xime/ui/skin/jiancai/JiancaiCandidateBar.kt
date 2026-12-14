package com.kingzcheung.xime.ui.skin.jiancai

import android.view.WindowManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardHide
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.kingzcheung.xime.keyboard.ToolbarAction
import com.kingzcheung.xime.keyboard.ToolbarButtonItem
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.service.shownPreedit
import com.kingzcheung.xime.ui.keyboard.ToolbarButtonIcon
import com.kingzcheung.xime.viewmodel.KeyboardUiState
import kotlinx.coroutines.delay

private const val JIANCAI_PREEDIT_WINDOW_KEEP_MS = 5_000L

private val PreeditCapsuleShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
private val CandidateItemShape = RoundedCornerShape(6.dp)
private val ToolbarSlotShape = RoundedCornerShape(8.dp)
private val ToolbarInactiveTint = Color(0xFF9AA3B2)
private val ToolbarActiveBg = Color(0x38A5ADF6)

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
 * 简彩顶栏与候选栏：
 * - 空闲态：左侧「菜单（GridView）」 + 中间直接对接 CyIME 工具栏（图标与功能 1:1 匹配）+ 右侧「收起键盘（KeyboardHide）」；
 * - 输入/联想态：上方贴边复用同一悬浮拼音窗口（零 WindowManager 频繁建拆卡顿），中间横向候选流，右侧「收起键盘」直接关闭输入法。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun JiancaiCandidateBar(
    uiState: KeyboardUiState,
    candidateState: State<CandidateState>,
    bridge: JiancaiActionBridge,
    candidatePageExpanded: Boolean,
    toolbarActions: List<ToolbarAction>,
    onToggleExpand: () -> Unit,
    onCandidateSelect: (Int) -> Unit,
    onAssociationSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    inOverlay: Boolean = false,
    onOverlayBack: () -> Unit = {},
    onPreeditClick: (() -> Unit)? = null,
) {
    val cs = candidateState.value
    val fontFamily = rememberJiancaiFont()
    val density = LocalDensity.current
    val hasCandidates = cs.candidates.isNotEmpty() || cs.isComposing || cs.inputText.isNotEmpty()
    val hasAssociations = !hasCandidates && cs.associationCandidates.isNotEmpty()

    val preedit = if (!inOverlay && (hasCandidates || hasAssociations)) {
        cs.shownPreedit(uiState.inputProfile).ifEmpty { cs.inputText }
    } else ""
    val showPreedit = preedit.isNotEmpty() && !candidatePageExpanded

    // 复用悬浮拼音窗口：提交上屏后保留 5 秒透明窗口，连打时 0 次 WindowManager.addView/removeView IPC
    var preeditWindowOpen by remember { mutableStateOf(false) }
    if (showPreedit) {
        SideEffect { preeditWindowOpen = true }
    } else if (preeditWindowOpen) {
        LaunchedEffect(Unit) {
            delay(JIANCAI_PREEDIT_WINDOW_KEEP_MS)
            preeditWindowOpen = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(JiancaiTokens.PanelBg),
    ) {
        if (showPreedit || preeditWindowOpen) {
            val yPx = with(density) { (-28).dp.roundToPx() }
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, yPx),
                properties = if (showPreedit) PreeditPopupShownProps else PreeditPopupHiddenProps,
            ) {
                if (!showPreedit) {
                    Spacer(
                        Modifier
                            .size(1.dp)
                            .alpha(0f)
                            .clearAndSetSemantics {},
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(PreeditCapsuleShape)
                            .background(JiancaiTokens.PanelBg)
                            .border(0.8.dp, Color(0xFF2D2D2D), PreeditCapsuleShape)
                            .clickable {
                                if (onPreeditClick != null) onPreeditClick() else bridge.openBaiduPanel()
                            }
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
                            modifier = Modifier.widthIn(max = 260.dp),
                        )
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "编辑拼音",
                            tint = JiancaiTokens.HintText,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }

        if (inOverlay) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 36.dp)
                        .clip(ToolbarSlotShape)
                        .clickable { onOverlayBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "← 返回",
                        color = JiancaiTokens.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 36.dp)
                        .clip(ToolbarSlotShape)
                        .clickable { bridge.hideKeyboard() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardHide,
                        contentDescription = "关闭输入法",
                        tint = ToolbarInactiveTint,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        } else if (!hasCandidates && !hasAssociations) {
            JiancaiIdleToolbar(
                bridge = bridge,
                toolbarActions = toolbarActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val words = if (hasCandidates) cs.candidates else cs.associationCandidates
                LazyRow(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(start = 12.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(words, key = { idx, _ -> idx }) { idx, word ->
                        val isFirst = idx == 0 && hasCandidates
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(CandidateItemShape)
                                .clickable {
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
    }
}

@Composable
private fun JiancaiIdleToolbar(
    bridge: JiancaiActionBridge,
    toolbarActions: List<ToolbarAction>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 左侧固定：工具菜单（长按直达设置）
        ToolbarIconSlot(
            onClick = { bridge.openMenu() },
            onLongClick = { bridge.openSettings() },
            modifier = Modifier.width(42.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.GridView,
                contentDescription = "工具菜单",
                tint = ToolbarInactiveTint,
                modifier = Modifier.size(21.dp),
            )
        }

        // 中间：对接 CyIME 真实工具栏动作与对应图标，保证按钮外观与实际功能完全一致
        if (toolbarActions.isNotEmpty()) {
            val useScroll = toolbarActions.size > 6
            val middleModifier = if (useScroll) {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(rememberScrollState())
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            }
            Row(
                modifier = middleModifier,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                toolbarActions.forEach { action ->
                    val slotModifier = if (useScroll) Modifier.width(44.dp) else Modifier.weight(1f)
                    if (action.item is ToolbarButtonItem.Blank) {
                        Spacer(slotModifier.fillMaxHeight())
                    } else {
                        val tint = if (action.active) JiancaiTokens.CandidateFirst else ToolbarInactiveTint
                        ToolbarIconSlot(
                            onClick = {
                                bridge.pressSound(action.item.id)
                                action.onClick()
                            },
                            onLongClick = action.onLongClick,
                            active = action.active,
                            modifier = slotModifier,
                        ) {
                            ToolbarButtonIcon(
                                item = action.item,
                                tint = tint,
                                active = action.active,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolbarIconSlot(
                    onClick = { bridge.openSettings() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "设置", tint = ToolbarInactiveTint, modifier = Modifier.size(21.dp))
                }
                ToolbarIconSlot(
                    onClick = { bridge.openEmoji() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.EmojiEmotions, contentDescription = "表情", tint = ToolbarInactiveTint, modifier = Modifier.size(21.dp))
                }
                ToolbarIconSlot(
                    onClick = { bridge.openClipboard() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Assignment, contentDescription = "剪贴板", tint = ToolbarInactiveTint, modifier = Modifier.size(21.dp))
                }
                ToolbarIconSlot(
                    onClick = { bridge.toggleHandwriting() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Gesture, contentDescription = "手写", tint = ToolbarInactiveTint, modifier = Modifier.size(21.dp))
                }
            }
        }

        // 右侧固定：收起键盘（长按切系统输入法）
        ToolbarIconSlot(
            onClick = { bridge.hideKeyboard() },
            onLongClick = { bridge.showImePicker() },
            modifier = Modifier.width(42.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardHide,
                contentDescription = "收起键盘",
                tint = ToolbarInactiveTint,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolbarIconSlot(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .clip(ToolbarSlotShape)
            .then(if (active) Modifier.background(ToolbarActiveBg) else Modifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
