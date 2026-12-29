package com.kingzcheung.xime.ui.skin.jiancai

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp

internal object JiancaiKeyType {
    val letters: Typeface by lazy { Typeface.create("sans-serif-medium", Typeface.NORMAL) }

    // 以实际内框为上限。横屏、悬浮和大字号下仍为角标留出独立的行。
    fun letterPx(requested: Float, width: Float, height: Float, hints: Boolean): Float =
        minOf(requested, width * 0.85f, height * if (hints) 0.42f else 0.68f)

    fun hintPx(requested: Float, width: Float, height: Float): Float =
        minOf(requested, width * 0.43f, height * 0.19f)
}

private fun keyPaint(px: Float, face: Typeface, argb: Int) =
    Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = face
        textAlign = Paint.Align.CENTER
        textSize = px
        color = argb
    }

// 只在文字或尺寸变化时排版。按压状态在绘制时读取，不触发文字测量或重组。
internal fun Modifier.jiancaiLetter(
    label: String, top: String?, bottom: String?, pressed: State<Boolean>,
): Modifier = semantics {
    contentDescription = listOfNotNull(label, top, bottom).joinToString("，")
}.drawWithCache {
    val hints = top != null || bottom != null
    val lower = label.firstOrNull()?.isLowerCase() == true
    val px = JiancaiKeyType.letterPx((if (lower) 23 else 22).sp.toPx(), size.width, size.height, hints)
    val main = keyPaint(px, JiancaiKeyType.letters, JiancaiTokens.TextPrimary.toArgb())
    val hint = if (hints) keyPaint(JiancaiKeyType.hintPx(10.5.sp.toPx(), size.width, size.height),
        Typeface.DEFAULT, 0xFFA5A6AB.toInt()) else null
    val action = if (bottom?.firstOrNull()?.let { it in '一'..'龥' } == true) {
        keyPaint(JiancaiKeyType.hintPx(9.5.sp.toPx(), size.width, size.height), Typeface.DEFAULT, 0xFFA5A6AB.toInt())
    } else hint
    val cx = size.width * 0.5f
    // 同一行共用基线，Q 的尾巴和小写 g、y 的下伸部不会改变字母位置。
    val baseline = size.height * 0.5f + px * if (lower) 0.28f else 0.354f
    fun hintBaseline(paint: Paint?, ratio: Float) = if (paint == null) 0f else
        size.height * ratio - (paint.ascent() + paint.descent()) * 0.5f
    val topY = hintBaseline(hint, 0.145f)
    val bottomY = hintBaseline(action, 0.855f)
    val idle = JiancaiTokens.TextPrimary.toArgb()
    val active = JiancaiTokens.TextPressed.toArgb()
    onDrawBehind {
        val canvas = drawContext.canvas.nativeCanvas
        main.color = if (pressed.value) active else idle
        canvas.drawText(label, cx, baseline, main)
        if (top != null && hint != null) canvas.drawText(top, cx, topY, hint)
        if (bottom != null && action != null) canvas.drawText(bottom, cx, bottomY, action)
    }
}
