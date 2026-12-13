package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.ui.keyboard.CandidateStrokeTable
import com.kingzcheung.xime.ui.keyboard.rememberCandidateStrokeTable
import kotlinx.coroutines.launch

private val STROKE_FILTERS = listOf(
    "h" to "一",
    "s" to "丨",
    "p" to "丿",
    "n" to "丶",
    "z" to "ㄥ",
)

/**
 * 简彩三点展开候选词面板（严格对照第 4 张截图 & port/sel_ch.ini）：
 * - 左侧栏(153)：笔画筛选栏（一 丨 丿 丶 ㄥ）+ 左下角锁定/清除筛选按钮；
 * - 中间(738)：4 列候选词网格（优先显示 expandedCandidates，未拉完时无缝回落 cs.candidates）；
 * - 右侧栏(153)：退格 | 上翻页 | 下翻页 | 返回(esc_green)。
 */
@Composable
internal fun JiancaiExpandedCandidatesPanel(
    candidateState: State<CandidateState>,
    bridge: JiancaiActionBridge,
    isAsciiMode: Boolean,
    onCandidateSelect: (index: Int, isGlobal: Boolean) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = candidateState.value
    val fontFamily = rememberJiancaiFont()
    val strokeTable: CandidateStrokeTable? = rememberCandidateStrokeTable()
    var strokePrefix by remember { mutableStateOf("") }
    var keepFilterOnPick by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    val hasGlobal = cs.expandedCandidates.isNotEmpty()
    val allEntries: List<Pair<Int, String>> = remember(cs.expandedCandidates, cs.candidates, hasGlobal) {
        if (hasGlobal) {
            cs.expandedCandidates.mapIndexed { idx, cand -> idx to cand.text }
        } else {
            cs.candidates.mapIndexed { idx, text -> idx to text }
        }
    }
    val visibleEntries: List<Pair<Int, String>> = remember(allEntries, strokePrefix, strokeTable, isAsciiMode) {
        if (strokePrefix.isEmpty() || strokeTable == null || isAsciiMode) {
            allEntries
        } else {
            allEntries.filter { (_, text) -> strokeTable.matches(text, strokePrefix) }
        }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(JiancaiTokens.WindowBg)
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        // 左侧笔画筛选列（153）
        Column(modifier = Modifier.weight(153f).fillMaxHeight()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(3.8f)
                    .padding(JiancaiTokens.KeyPadding)
                    .clip(RoundedCornerShape(JiancaiTokens.KeyCornerRadius))
                    .background(JiancaiTokens.KeySpecialBg),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(STROKE_FILTERS) { (code, label) ->
                        val active = strokePrefix == code
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clickable {
                                    bridge.pressSound("stroke_$code")
                                    strokePrefix = if (active) "" else code
                                    scope.launch { gridState.scrollToItem(0) }
                                }
                                .background(if (active) JiancaiTokens.KeyPressedBg.copy(alpha = 0.35f) else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                color = if (active) JiancaiTokens.CandidateFirst else JiancaiTokens.TextPrimary,
                                fontSize = 18.sp,
                                fontFamily = fontFamily,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(1f),
                centerLabel = if (strokePrefix.isNotEmpty()) "全部" else "锁定",
                centerIconName = if (keepFilterOnPick) "lock_closed" else "lock_open",
                centerIconHeight = 20.dp,
                isSpecialKey = true,
                isHighlighted = keepFilterOnPick || strokePrefix.isNotEmpty(),
                onTap = {
                    if (strokePrefix.isNotEmpty()) {
                        strokePrefix = ""
                    } else {
                        keepFilterOnPick = !keepFilterOnPick
                    }
                },
                onPress = { bridge.pressSound("lock") },
                onRelease = { bridge.releaseSound("lock") },
            )
        }

        // 中间 4 列候选词网格（738）
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = gridState,
            modifier = Modifier
                .weight(738f)
                .fillMaxHeight()
                .padding(horizontal = 2.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            items(visibleEntries, key = { it.first }) { (origIndex, word) ->
                val isFirst = origIndex == 0
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            bridge.pressSound("cand_grid_$origIndex")
                            onCandidateSelect(origIndex, hasGlobal)
                            if (!keepFilterOnPick) {
                                strokePrefix = ""
                                onClose()
                            }
                        }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = word,
                        color = if (isFirst) JiancaiTokens.CandidateFirst else JiancaiTokens.CandidateNormal,
                        fontSize = 18.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // 右侧控制列（153）：退格 | 上翻 | 下翻 | 返回
        Column(modifier = Modifier.weight(153f).fillMaxHeight()) {
            JiancaiDeleteKey(
                modifier = Modifier.fillMaxWidth().weight(1f),
                onDelete = {
                    if (strokePrefix.isNotEmpty()) {
                        strokePrefix = strokePrefix.dropLast(1)
                    } else {
                        onDelete()
                    }
                },
                onLeft = {
                    strokePrefix = ""
                    bridge.clearAll()
                    onClose()
                },
                onPress = { bridge.pressSound("delete") },
                onRelease = { bridge.releaseSound("delete") },
            )
            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(1f),
                centerLabel = "↑",
                centerIconName = "arrow_up",
                centerIconHeight = 20.dp,
                isSpecialKey = true,
                onTap = {
                    scope.launch {
                        val target = (gridState.firstVisibleItemIndex - 16).coerceAtLeast(0)
                        gridState.animateScrollToItem(target)
                    }
                },
                onPress = { bridge.pressSound("page_up") },
                onRelease = { bridge.releaseSound("page_up") },
            )
            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(1f),
                centerLabel = "↓",
                centerIconName = "arrow_down",
                centerIconHeight = 20.dp,
                isSpecialKey = true,
                onTap = {
                    scope.launch {
                        val lastIdx = (visibleEntries.size - 1).coerceAtLeast(0)
                        val target = (gridState.firstVisibleItemIndex + 16).coerceAtMost(lastIdx)
                        gridState.animateScrollToItem(target)
                    }
                },
                onPress = { bridge.pressSound("page_down") },
                onRelease = { bridge.releaseSound("page_down") },
            )
            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(1f),
                centerLabel = "返回",
                centerIconName = "esc_green",
                centerIconHeight = 20.dp,
                isSpecialKey = true,
                onTap = onClose,
                onPress = { bridge.pressSound("esc") },
                onRelease = { bridge.releaseSound("esc") },
            )
        }
    }
}
