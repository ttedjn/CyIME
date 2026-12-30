package com.kingzcheung.xime.ui.skin.jiancai

import android.animation.ValueAnimator
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.doOnPreDraw
import com.kingzcheung.xime.platform.AndroidPlatform
import com.kingzcheung.xime.platform.DeviceVendor
import com.kingzcheung.xime.platform.OemRom
import com.kingzcheung.xime.service.InputUIState
import com.kingzcheung.xime.service.VoiceKeyboardContainer
import com.kingzcheung.xime.util.FileLogger
import kotlin.math.roundToInt

internal val supportsJiancaiRebound by lazy {
    AndroidPlatform.windowMetrics && AndroidPlatform.vendor == DeviceVendor.XIAOMI
}

internal val defaultJiancaiRebound by lazy {
    supportsJiancaiRebound && AndroidPlatform.rom.let { it?.name == "HyperOS" && OemRom.major(it) == 4 }
}

internal fun reboundDistancePx(width: Int): Int =
    (width * (6f / 1280f)).roundToInt().coerceIn(0, 8)

// 录屏的峰值后约 150ms 向下回落 6px。让内容在此期间仍以足够速度上行，最后减速停稳。
// 以容器实际绘制的第一帧计时，避免系统准备窗口时消耗动画时间。
internal const val SHOW_SETTLE_MS = 380

internal fun reboundDrawOffset(distance: Int, fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return distance * when {
        t < .4f -> 2.5f
        t < .9f -> 2.5f - (t - .4f) * 4.5f
        else -> 25f * (1f - t) * (1f - t)
    }
}

internal fun measuredOverhang(windowBottom: Int, displayBottom: Int, requested: Int): Int =
    (windowBottom - displayBottom).takeIf { it in 1..requested } ?: 0

internal fun needsRebound(state: InputUIState): Boolean =
    !state.isFloatingMode && !state.isCompact && !state.isVoiceMode && !state.voiceCollapsed &&
        !state.handwritingExpanded && !state.showKeyboardResize

// HyperOS 侧边栏搜索可在首帧后改掉状态栏避让，decor 高度从 2620 变到 2772。
// 补边使用 decor 局部坐标，随布局贴底，不重启动画，也不重复修改键盘边距。
internal fun attachJiancaiBottomEdge(decor: View, edge: ColorDrawable, extra: Int): () -> Unit {
    fun align() {
        edge.setBounds(0, (decor.height - extra).coerceAtLeast(0), decor.width, decor.height)
    }
    val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> align() }
    align()
    decor.overlay.add(edge)
    decor.addOnLayoutChangeListener(listener)
    return {
        decor.removeOnLayoutChangeListener(listener)
        decor.overlay.remove(edge)
    }
}

/** 仅调整本次显示的 IME 窗口，系统拒绝越界布局时不扣底边。 */
internal class JiancaiShowMotion {
    private var cleanup: (() -> Unit)? = null

    fun stop() {
        val undo = cleanup
        cleanup = null
        undo?.invoke()
    }

    fun start(window: Window, view: VoiceKeyboardContainer, state: InputUIState) {
        stop()
        if (!supportsJiancaiRebound || !AndroidPlatform.windowMetrics) return
        val context = view.context
        if (!JiancaiPreferences.isSkinEnabled(context) || !JiancaiPreferences.isReboundEnabled(context)) {
            FileLogger.d("JiancaiShow", "disabled")
            return
        }
        val decor = window.decorView
        if (context.resources.configuration.orientation != Configuration.ORIENTATION_PORTRAIT ||
            !needsRebound(state) || !ValueAnimator.areAnimatorsEnabled() ||
            (decor.display?.displayId ?: 0) != 0) {
            FileLogger.d("JiancaiShow", "skipped: portrait=${context.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT} fixed=${needsRebound(state)} animations=${ValueAnimator.areAnimatorsEnabled()}")
            return
        }
        val scale = android.provider.Settings.Global.getFloat(context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        if (scale !in 0.25f..2f) {
            FileLogger.d("JiancaiShow", "skipped: scale=$scale")
            return
        }
        val display = window.windowManager.currentWindowMetrics.bounds
        val distance = reboundDistancePx(display.width())
        if (distance == 0) return
        val attrs = window.attributes
        val flag = WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        val extend = attrs.gravity and Gravity.VERTICAL_GRAVITY_MASK == Gravity.BOTTOM &&
            attrs.y == 0 && attrs.flags and flag == 0 && state.keyboardOpacity >= 1f
        val requested = if (extend) distance + 2 else 0
        var removeEdge: (() -> Unit)? = null
        var margin = 0
        fun adjustMargin(delta: Int) {
            val params = view.layoutParams as? FrameLayout.LayoutParams ?: return
            if (delta == margin) return
            params.bottomMargin += delta - margin
            margin = delta
            view.layoutParams = params
        }
        if (extend) {
            attrs.y = -requested
            attrs.flags = attrs.flags or flag
            window.attributes = attrs
        }
        // 先预留请求值，避免第一帧在实测回调后再次移动卡片。
        if (extend) adjustMargin(requested)
        val listener = decor.doOnPreDraw {
            val pos = IntArray(2)
            decor.getLocationOnScreen(pos)
            val extra = measuredOverhang(pos[1] + decor.height, display.bottom, requested)
            adjustMargin(extra)
            if (extra > 0) {
                removeEdge = attachJiancaiBottomEdge(decor, ColorDrawable(JiancaiTokens.WindowBg.toArgb()), extra)
            }
            view.beginShowDraw(distance, (SHOW_SETTLE_MS * scale).roundToInt())
            FileLogger.d("JiancaiShow", "draw=$distance edge=$extra/$requested scale=$scale")
        }
        cleanup = {
            listener.removeListener()
            view.endShowDraw()
            if (extend) {
                removeEdge?.invoke()
                adjustMargin(0)
                val current = window.attributes
                if (current.y == -requested) current.y = 0
                current.flags = current.flags and flag.inv()
                window.attributes = current
            }
        }
    }
}
