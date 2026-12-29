package com.kingzcheung.xime.ui.skin.jiancai

import kotlin.math.abs

// ImePreeditEditor 解析带符号的相对步数；异步打开编辑器时仍由原回调排队。
internal const val PREEDIT_LEFT = "preedit_cursor:-1"
internal const val PREEDIT_RIGHT = "preedit_cursor:1"

internal fun jiancaiHorizontal(dx: Float, dy: Float): Boolean = abs(dx) > abs(dy) * 2f
