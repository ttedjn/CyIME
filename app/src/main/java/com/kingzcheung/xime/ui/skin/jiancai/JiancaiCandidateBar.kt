package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.service.shownPreedit
import com.kingzcheung.xime.viewmodel.KeyboardUiState

/**
 * 简彩顶栏与候选栏（对照 demo.png + port/cand1.cnd~cand4.cnd）：
 * - 空闲态：6 图标工具栏（设置 / 剪贴板搜索 / 手写 / 表情常用语 / 简彩编辑面板 / 收起键盘）；
 *   长按“设置”打开 CyIME 完整工具菜单（插件、无痕、OCR、键盘调节等全部功能）。
 * - 输入/联想态：左侧编码条+菜单入口，中间横向候选词流（首词 #A5ADF6，其余 #D2D2D2），右侧展开箭头。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun JiancaiCandidateBar(
    uiState: KeyboardUiState,
    candidateState: State<CandidateState>,
    bridge: JiancaiActionBridge,
    candidatePageExpanded: Boolean,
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(JiancaiTokens.PanelBg),
    ) {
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
                        .clip(RoundedCornerShape(8.dp))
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
                val powerBmp = rememberJiancaiIcon("top_power")
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { bridge.hideKeyboard() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (powerBmp != null) {
                        Image(powerBmp, contentDescription = "收起键盘", contentScale = ContentScale.Fit, modifier = Modifier.size(20.dp))
                    }
                }
            }
        } else if (!hasCandidates && !hasAssociations) {
            JiancaiIdleToolbar(bridge = bridge, modifier = Modifier.fillMaxWidth().fillMaxHeight())
        } else {
            val preedit = cs.shownPreedit(uiState.inputProfile).ifEmpty { cs.inputText }
            if (preedit.isNotEmpty() && !candidatePageExpanded) {
                val xPx = with(density) { 8.dp.roundToPx() }
                val yPx = with(density) { (-34).dp.roundToPx() }
                Popup(
                    alignment = Alignment.TopStart,
                    offset = IntOffset(xPx, yPx),
                    properties = PopupProperties(focusable = false, clippingEnabled = false),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF1C1C1C))
                            .border(0.8.dp, Color(0xFF333333), RoundedCornerShape(6.dp))
                            .clickable {
                                if (onPreeditClick != null) onPreeditClick() else bridge.openBaiduPanel()
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 候选流（左对齐直接展示，不挤占横向空间）
                val words = if (hasCandidates) cs.candidates else cs.associationCandidates
                LazyRow(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(start = 12.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(words) { idx, word ->
                        val isFirst = idx == 0 && hasCandidates
                        val comment = cs.candidateComments.getOrNull(idx).orEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    bridge.pressSound("cand_$idx")
                                    if (hasCandidates) onCandidateSelect(idx) else onAssociationSelect(idx)
                                }
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = word,
                                color = if (isFirst) JiancaiTokens.CandidateFirst else JiancaiTokens.CandidateNormal,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Normal,
                                fontFamily = fontFamily,
                                maxLines = 1,
                            )
                            if (comment.isNotEmpty()) {
                                Text(
                                    text = " $comment",
                                    color = JiancaiTokens.HintText,
                                    fontSize = 11.sp,
                                    fontFamily = fontFamily,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // 右侧彩色三点展开按钮 / 收起键盘（长按隐藏键盘）
                val arrowUpIcon = rememberJiancaiIcon("arrow_up")
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .combinedClickable(
                            onClick = {
                                if (cs.candidates.size > 1 || cs.hasNextPage || candidatePageExpanded) {
                                    onToggleExpand()
                                } else {
                                    bridge.openMenu()
                                }
                            },
                            onLongClick = { bridge.hideKeyboard() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (candidatePageExpanded && arrowUpIcon != null) {
                        Image(
                            bitmap = arrowUpIcon,
                            contentDescription = "收起候选",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(4.5.dp).clip(CircleShape).background(Color(0xFF4CC3E0)))
                            Box(Modifier.size(4.5.dp).clip(CircleShape).background(Color(0xFFE5B567)))
                            Box(Modifier.size(4.5.dp).clip(CircleShape).background(JiancaiTokens.CandidateHighlightPink))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun JiancaiIdleToolbar(
    bridge: JiancaiActionBridge,
    modifier: Modifier = Modifier,
) {
    val gearBmp = rememberJiancaiIcon("top_gear")
    val powerBmp = rememberJiancaiIcon("top_power")

    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1. 设置 / 菜单（长按进 CyIME 工具菜单）
        ToolbarIconSlot(
            onClick = { bridge.openMenu() },
            onLongClick = { bridge.openSettings() },
            modifier = Modifier.weight(1f),
        ) {
            if (gearBmp != null) {
                Image(gearBmp, contentDescription = "菜单与设置", contentScale = ContentScale.Fit, modifier = Modifier.size(21.dp))
            }
        }

        // 2. 搜索/剪贴板（长按切输入方案）
        ToolbarIconSlot(
            onClick = { bridge.openClipboard() },
            onLongClick = { bridge.openSchemaList() },
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "剪贴板与搜索",
                tint = Color(0xFF93A7C6),
                modifier = Modifier.size(22.dp),
            )
        }

        // 3. 手写
        ToolbarIconSlot(
            onClick = { bridge.toggleHandwriting() },
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Outlined.Gesture,
                contentDescription = "手写",
                tint = Color(0xFF6B8196),
                modifier = Modifier.size(22.dp),
            )
        }

        // 4. 表情与常用语
        ToolbarIconSlot(
            onClick = { bridge.openEmoji() },
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = "表情",
                tint = Color(0xFF9AA7B2),
                modifier = Modifier.size(20.dp),
            )
        }

        // 5. 快捷编辑+数字复合面板（baidu.ini）
        ToolbarIconSlot(
            onClick = { bridge.openBaiduPanel() },
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Outlined.Create,
                contentDescription = "编辑面板",
                tint = Color(0xFF8C9AA8),
                modifier = Modifier.size(21.dp),
            )
        }

        // 6. 收起键盘（长按弹输入法切换器）
        ToolbarIconSlot(
            onClick = { bridge.hideKeyboard() },
            onLongClick = { bridge.showImePicker() },
            modifier = Modifier.weight(1f),
        ) {
            if (powerBmp != null) {
                Image(powerBmp, contentDescription = "收起键盘", contentScale = ContentScale.Fit, modifier = Modifier.size(21.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolbarIconSlot(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
