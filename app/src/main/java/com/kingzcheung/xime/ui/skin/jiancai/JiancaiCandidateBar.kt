package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Create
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
) {
    val cs = candidateState.value
    val fontFamily = rememberJiancaiFont()
    val hasCandidates = cs.candidates.isNotEmpty() || cs.isComposing || cs.inputText.isNotEmpty()
    val hasAssociations = !hasCandidates && cs.associationCandidates.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(JiancaiTokens.PanelBg),
    ) {
        if (inOverlay) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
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
            JiancaiIdleToolbar(bridge = bridge, modifier = Modifier.fillMaxWidth().height(44.dp))
        } else {
            val preedit = cs.shownPreedit(uiState.inputProfile).ifEmpty { cs.inputText }
            if (preedit.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(JiancaiTokens.WindowBg)
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = preedit,
                        color = JiancaiTokens.TextPrimary,
                        fontSize = 14.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 左侧 Logo/菜单按钮（点按开方案，长按开 CyIME 菜单）
                val gearBmp = rememberJiancaiIcon("top_gear")
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .combinedClickable(
                            onClick = { bridge.openMenu() },
                            onLongClick = { bridge.openSchemaList() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (gearBmp != null) {
                        Image(
                            bitmap = gearBmp,
                            contentDescription = "菜单",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // 候选流
                val words = if (hasCandidates) cs.candidates else cs.associationCandidates
                LazyRow(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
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
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = word,
                                color = if (isFirst) JiancaiTokens.CandidateFirst else JiancaiTokens.CandidateNormal,
                                fontSize = 18.sp,
                                fontWeight = if (isFirst) FontWeight.Medium else FontWeight.Normal,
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

                // 右侧展开箭头 / 收起键盘按钮
                val arrowIcon = rememberJiancaiIcon(if (candidatePageExpanded) "arrow_up" else "arrow_down")
                val powerIcon = rememberJiancaiIcon("top_power")
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            if (cs.candidates.size > 1 || cs.hasNextPage || candidatePageExpanded) {
                                onToggleExpand()
                            } else {
                                bridge.hideKeyboard()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = if (cs.candidates.size > 1 || cs.hasNextPage || candidatePageExpanded) arrowIcon else powerIcon
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "展开候选",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Text("▾", color = JiancaiTokens.TextPrimary, fontSize = 16.sp)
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
