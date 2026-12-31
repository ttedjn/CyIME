package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.roundToInt

internal val LocalJiancaiThumbLayout = staticCompositionLocalOf { false }

// 横屏悬浮共用一层底色，切换面板时不再叠一层实色背景。
@Composable
internal fun jiancaiPanelBase() =
    if (LocalJiancaiThumbLayout.current) Color.Transparent else JiancaiTokens.WindowBg

@Composable
internal fun jiancaiRailColor() = if (LocalJiancaiThumbLayout.current)
    JiancaiTokens.KeySpecialBg.copy(alpha = JiancaiTokens.ThumbKeyAlpha) else JiancaiTokens.KeySpecialBg

/** 横屏两手各五键。只放宽自动尺寸，不覆盖用户手动调节的宽度。 */
internal fun jiancaiThumbWidth(host: Int, normal: Int, saved: Int): Int {
    if (saved > 0 || normal >= host) return normal
    return maxOf(normal, (host * .72f).roundToInt().coerceAtMost(640))
}

internal fun <T> jiancaiThumbHomeRow(row: List<T>): List<T> =
    row.take(5) + row.drop(4)

/** 单位为一枚字母键。压缩小窗时先让出中缝，容不下两组时恢复普通布局。 */
internal data class JiancaiThumbRows(val gap: Float) {
    val indent = minOf(.6f, gap * .25f)
    val middleGap = gap - 2 * indent
}

internal fun jiancaiThumbRows(widthDp: Float): JiancaiThumbRows? {
    if (widthDp < 360f) return null
    return JiancaiThumbRows((widthDp / 40f - 10f).coerceIn(1f, 3.5f))
}
