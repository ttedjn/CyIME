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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.data.RecentUsageStore
import com.kingzcheung.xime.data.SymbolCategory
import com.kingzcheung.xime.data.SymbolData
import com.kingzcheung.xime.keyboard.commonSymbolsFor
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.keyboard.LocalTextModeLabel
import kotlinx.coroutines.launch

/**
 * 简彩符号面板（严格对照 port/symbol.ini & sel_ch.ini）：
 * - 左侧分类栏(153) + 左下角锁定开关（lock_open / lock_closed，控制点完符号是否自动返回）
 * - 中间 4 列符号网格(738)，#282828 键帽 + #574ED5 高亮
 * - 右侧栏(153)：退格 | 上翻页(arrow_up) | 下翻页(arrow_down) | 返回(esc_green)
 */
@Composable
internal fun JiancaiSymbolLayout(
    bridge: JiancaiActionBridge,
    onClose: () -> Unit,
    onKeyPress: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val fontFamily = rememberJiancaiFont()
    val textLabel = LocalTextModeLabel.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()

    var returnAfterPick by remember {
        mutableStateOf(SettingsPreferences.isSymbolReturnAfterPickEnabled(context))
    }
    var recentSymbols by remember {
        mutableStateOf(RecentUsageStore.get(context, RecentUsageStore.KEY_RECENT_SYMBOLS))
    }

    val categories = remember(recentSymbols, textLabel) {
        listOf(
            SymbolCategory(name = "常用", id = "common", symbols = commonSymbolsFor(textLabel)),
            SymbolCategory(name = "最近", id = "recent", symbols = recentSymbols),
        ) + SymbolData.categories
    }
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    val activeCategory = categories.getOrElse(selectedCategoryIndex) { categories.first() }
    val columns = activeCategory.columns.takeIf { it > 0 } ?: 4

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(JiancaiTokens.WindowBg)
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        // 左侧栏（153）：分类列表 + 左下角锁定键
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
                    contentPadding = PaddingValues(vertical = 3.dp),
                ) {
                    itemsIndexed(categories) { index, category ->
                        val selected = index == selectedCategoryIndex
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clickable {
                                    bridge.pressSound("sym_cat_$index")
                                    selectedCategoryIndex = index
                                    scope.launch { gridState.scrollToItem(0) }
                                }
                                .background(if (selected) JiancaiTokens.KeyPressedBg.copy(alpha = 0.25f) else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = category.name,
                                color = if (selected) JiancaiTokens.AccentPurple else JiancaiTokens.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                fontFamily = fontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 左下角锁定按钮（锁住=连续输入不返回；解锁=选完一个自动返回）
            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(1f),
                centerLabel = if (returnAfterPick) "单次" else "锁定",
                centerIconName = if (returnAfterPick) "lock_open" else "lock_closed",
                centerIconHeight = 20.dp,
                isSpecialKey = true,
                onTap = {
                    val next = !returnAfterPick
                    returnAfterPick = next
                    SettingsPreferences.setSymbolReturnAfterPickEnabled(context, next)
                },
                onPress = { bridge.pressSound("lock") },
                onRelease = { bridge.releaseSound("lock") },
            )
        }

        // 中间符号网格区（738）
        Box(
            modifier = Modifier
                .weight(738f)
                .fillMaxHeight()
                .padding(horizontal = 2.dp),
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(activeCategory.symbols) { sym ->
                    Box(modifier = Modifier.height(52.dp)) {
                        JiancaiKeyCap(
                            modifier = Modifier.fillMaxSize(),
                            centerLabel = sym,
                            centerFontSize = if (sym.length > 2) 13.sp else 19.sp,
                            onTap = {
                                bridge.commitText(sym)
                                recentSymbols = RecentUsageStore.record(context, RecentUsageStore.KEY_RECENT_SYMBOLS, sym)
                                if (returnAfterPick) {
                                    onClose()
                                }
                            },
                            onPress = { bridge.pressSound(sym) },
                            onRelease = { bridge.releaseSound(sym) },
                        )
                    }
                }
            }
        }

        // 右侧控制列（153）：退格 / 上页 / 下页 / 返回
        Column(modifier = Modifier.weight(153f).fillMaxHeight()) {
            JiancaiDeleteKey(
                modifier = Modifier.fillMaxWidth().weight(1.1f),
                onDelete = { onKeyPress("delete") },
                onLeft = { bridge.clearAll() },
                onUp = { bridge.selectAll() },
                onPress = { bridge.pressSound("delete") },
                onRelease = { bridge.releaseSound("delete") },
            )

            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(1f),
                centerLabel = "上页",
                centerIconName = "arrow_up",
                centerIconHeight = 16.dp,
                isSpecialKey = true,
                onTap = {
                    scope.launch {
                        val target = (gridState.firstVisibleItemIndex - columns * 4).coerceAtLeast(0)
                        gridState.animateScrollToItem(target)
                    }
                },
                onPress = { bridge.pressSound("page_up") },
                onRelease = { bridge.releaseSound("page_up") },
            )

            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(1f),
                centerLabel = "下页",
                centerIconName = "arrow_down",
                centerIconHeight = 16.dp,
                isSpecialKey = true,
                onTap = {
                    scope.launch {
                        val maxIdx = (activeCategory.symbols.size - 1).coerceAtLeast(0)
                        val target = (gridState.firstVisibleItemIndex + columns * 4).coerceAtMost(maxIdx)
                        gridState.animateScrollToItem(target)
                    }
                },
                onPress = { bridge.pressSound("page_down") },
                onRelease = { bridge.releaseSound("page_down") },
            )

            JiancaiKeyCap(
                modifier = Modifier.fillMaxWidth().weight(1f),
                centerLabel = "返回",
                centerIconName = JiancaiTokens.EscIcon,
                centerIconHeight = JiancaiTokens.EscIconHeight,
                isSpecialKey = true,
                onTap = onClose,
                onPress = { bridge.pressSound("esc") },
                onRelease = { bridge.releaseSound("esc") },
            )
        }
    }
}
