package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.kingzcheung.xime.clipboard.ClipboardCardLineHeightSp

internal enum class ClipboardTheme(val label: String) {
    ORIGINAL("跟随原版"), MIST("雾蓝灰"), WARM("暖灰");

    companion object {
        fun from(value: String?) = entries.firstOrNull { it.name == value } ?: MIST
    }
}

internal data class ClipboardStyle(
    val theme: ClipboardTheme = ClipboardTheme.ORIGINAL,
    val hatch: Boolean = true,
) {
    val custom get() = theme != ClipboardTheme.ORIGINAL
    val lineHeight get() = if (custom) 24f else ClipboardCardLineHeightSp
}

internal fun JiancaiPrefsState.clipboardStyle() =
    if (enabled) ClipboardStyle(clipboardTheme, clipboardHatch) else ClipboardStyle()

internal val LocalClipboardStyle = staticCompositionLocalOf { ClipboardStyle() }

private fun palette(bg: Color, card: Color, text: Color, muted: Color, accent: Color, selection: Color) =
    darkColorScheme(
        background = bg, surface = bg, surfaceContainer = card, surfaceContainerHigh = card,
        onBackground = text, onSurface = text, onSurfaceVariant = muted,
        primary = accent, secondaryContainer = selection, onSecondaryContainer = text,
    )

private val mist = palette(Color(0xFF252B36), Color(0xFF343D4C), Color(0xFFCCD3DE),
    Color(0xFFA5B0C1), Color(0xFFB6B7EB), Color(0xFF484F70))
private val warm = palette(Color(0xFF302C2A), Color(0xFF423C38), Color(0xFFD8D0C7),
    Color(0xFFB9ADA1), Color(0xFFE5BD9E), Color(0xFF604B40))

@Composable
internal fun JiancaiClipboard(content: @Composable () -> Unit) {
    val style = rememberJiancaiPrefsState().clipboardStyle()
    CompositionLocalProvider(LocalClipboardStyle provides style) {
        when (style.theme) {
            ClipboardTheme.ORIGINAL -> content()
            ClipboardTheme.MIST -> MaterialTheme(colorScheme = mist, content = content)
            ClipboardTheme.WARM -> MaterialTheme(colorScheme = warm, content = content)
        }
    }
}
