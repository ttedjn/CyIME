package com.kingzcheung.xime.ui.skin.jiancai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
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
    // 皮肤原图为 1300 × 84，每格 50 × 84，墨迹高度约 34 px。
    private const val ORDER = "QWERTYUIOPASDFGHJKLZXCVBNM"
    private val cells = Array(26) { i ->
        val x = ORDER.indexOf('A' + i) * 50
        Rect(x, 0, x + 50, 84)
    }
    fun cell(ch: Char): Rect? = if (ch in 'A'..'Z') cells[ch - 'A'] else null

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

internal fun drawJiancaiGlyph(
    canvas: Canvas, label: String, cx: Float, cy: Float, paint: Paint, sheet: Bitmap?, target: RectF,
) {
    val px = paint.textSize
    val src = JiancaiKeyType.cell(label[0])
    if (src != null && sheet != null) {
        val scale = px * 0.71f / 34f
        target.set(cx - 25f * scale, cy - 42f * scale, cx + 25f * scale, cy + 42f * scale)
        canvas.drawBitmap(sheet, src, target, paint)
        return
    }
    val baseline = cy + px * if (label[0].isLowerCase()) 0.245f else 0.355f
    if (label == "a") {
        // Google Sans 的 q 与参考图的单层 a 共用圆腹和右直竖，只显示基线以上的轮廓。
        val save = canvas.save()
        canvas.clipRect(cx - px, cy - px, cx + px, baseline + px * 0.012f)
        canvas.drawText("q", cx, baseline, paint)
        canvas.restoreToCount(save)
    } else {
        canvas.drawText(label, cx, baseline, paint)
    }
}

// 只在文字或尺寸变化时排版。按压状态在绘制时读取，不触发文字测量或重组。
internal fun Modifier.jiancaiLetter(
    context: Context, label: String, top: String?, bottom: String?, pressed: State<Boolean>,
): Modifier = semantics {
    contentDescription = listOfNotNull(label, top, bottom).joinToString("，")
}.drawWithCache {
    val hints = top != null || bottom != null
    val lower = label.firstOrNull()?.isLowerCase() == true
    val px = JiancaiKeyType.letterPx((if (lower) 22 else 19).sp.toPx(), size.width, size.height, hints)
    val face = JiancaiAssets.typeface(context)
    val normal = if (lower) null else JiancaiAssets.letterSheet(context, false)
    val highlighted = if (lower) null else JiancaiAssets.letterSheet(context, true)
    val target = RectF()
    val main = keyPaint(px, face, JiancaiTokens.TextPrimary.toArgb()).apply {
        isFilterBitmap = true
        style = Paint.Style.FILL_AND_STROKE
        strokeWidth = px * 0.017f
    }
    val hint = if (hints) keyPaint(JiancaiKeyType.hintPx(10.5.sp.toPx(), size.width, size.height),
        face, JiancaiTokens.HintText.toArgb()) else null
    val action = if (bottom?.firstOrNull()?.let { it in '一'..'龥' } == true) {
        keyPaint(JiancaiKeyType.hintPx(9.5.sp.toPx(), size.width, size.height), Typeface.DEFAULT, JiancaiTokens.HintText.toArgb())
    } else hint
    val cx = size.width * 0.5f
    val cy = size.height * 0.51f
    fun hintBaseline(paint: Paint?, ratio: Float) = if (paint == null) 0f else
        size.height * ratio - (paint.ascent() + paint.descent()) * 0.5f
    val topY = hintBaseline(hint, 0.18f)
    val bottomY = hintBaseline(action, 0.835f)
    val idle = JiancaiTokens.TextPrimary.toArgb()
    val active = JiancaiTokens.TextPressed.toArgb()
    onDrawBehind {
        val canvas = drawContext.canvas.nativeCanvas
        val down = pressed.value
        main.color = if (down) active else idle
        drawJiancaiGlyph(canvas, label, cx, cy, main, if (down) highlighted else normal, target)
        if (top != null && hint != null) canvas.drawText(top, cx, topY, hint)
        if (bottom != null && action != null) canvas.drawText(bottom, cx, bottomY, action)
    }
}
