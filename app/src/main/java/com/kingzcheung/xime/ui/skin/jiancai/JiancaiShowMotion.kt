package com.kingzcheung.xime.ui.skin.jiancai

import android.animation.ValueAnimator
import android.content.res.Configuration
import android.view.Surface
import android.view.SurfaceControl
import android.view.View
import android.view.animation.TranslateAnimation
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.doOnPreDraw
import com.kingzcheung.xime.platform.AndroidPlatform
import com.kingzcheung.xime.platform.DeviceVendor
import com.kingzcheung.xime.platform.OemRom
import com.kingzcheung.xime.service.InputUIState
import kotlin.math.roundToInt

internal val supportsJiancaiRebound by lazy {
    AndroidPlatform.attachedSurface && AndroidPlatform.vendor == DeviceVendor.XIAOMI
}

internal val defaultJiancaiRebound by lazy {
    supportsJiancaiRebound && AndroidPlatform.rom.let { it?.name == "HyperOS" && OemRom.major(it) == 4 }
}

// 1280 × 2772 录屏中，按键和顶栏一起向上越过终点约 6 px，约 4 帧后落稳。
// 系统只移动合成层。首帧起保留少量向下余量，在回落期平滑撤掉，不改布局或上报的 Insets。
internal fun reboundDistancePx(width: Int): Int =
    (width * (6f / 1280f)).roundToInt().coerceIn(0, 8)

internal fun reboundRelease(fraction: Float): Float {
    val t = ((fraction - 0.56f) / 0.44f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun needsRebound(state: InputUIState): Boolean =
    !state.isFloatingMode && !state.isCompact && !state.isVoiceMode && !state.voiceCollapsed &&
        !state.handwritingExpanded && !state.showKeyboardResize && state.keyboardOpacity >= 1f

/** 每次真实显示只启动一次。用绘制动画避开语音切换使用的 translationY 和窗口测量。 */
internal class JiancaiShowMotion {
    private var cancel: (() -> Unit)? = null

    fun stop() {
        val cleanup = cancel
        cancel = null
        cleanup?.invoke()
    }

    fun start(view: View, state: () -> InputUIState) {
        stop()
        if (!AndroidPlatform.attachedSurface || !supportsJiancaiRebound || !ValueAnimator.areAnimatorsEnabled()) return
        val context = view.context
        if (!JiancaiPreferences.isSkinEnabled(context) || !JiancaiPreferences.isReboundEnabled(context)) return
        val listener = view.doOnPreDraw {
            cancel = null
            if (view.resources.configuration.orientation != Configuration.ORIENTATION_PORTRAIT ||
                !needsRebound(state()) || view.animation != null || view.width <= 0 || view.height <= 0 ||
                view.display?.displayId != android.view.Display.DEFAULT_DISPLAY) return@doOnPreDraw
            val shift = reboundDistancePx(view.width)
            if (shift == 0) return@doOnPreDraw
            val scale = android.provider.Settings.Global.getFloat(context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            if (scale !in 0.25f..2f) return@doOnPreDraw
            val motion = TranslateAnimation(0f, 0f, shift.toFloat(), 0f).apply {
                duration = (380 * scale).toLong()
                setInterpolator { reboundRelease(it) }
            }
            view.startAnimation(motion)
            val edge = if (AndroidPlatform.attachedSurface) bottomEdge(view.rootView, shift + 2) else null
            val finish = Runnable { stop() }
            cancel = {
                view.removeCallbacks(finish)
                if (view.animation === motion) view.clearAnimation()
                edge?.invoke()
            }
            view.postDelayed(finish, motion.duration + 80L)
        }
        cancel = { listener.removeListener() }
    }

    // 窗口本身上移时，普通 View 画不到边界之外。额外色条只挂到自己的 IME 根层下，
    // 位于屏幕底边之外，不接收触摸。系统若裁剪子层，仍保留上面的按键位移补偿。
    @RequiresApi(31)
    private fun bottomEdge(root: View, height: Int): (() -> Unit)? {
        val parent = root.rootSurfaceControl ?: return null
        val layer = runCatching {
            SurfaceControl.Builder().setName("CyIME bottom edge").setBufferSize(16, 16).build()
        }.getOrNull() ?: return null
        val release = {
            runCatching { SurfaceControl.Transaction().use { it.reparent(layer, null).apply() } }
            layer.release()
        }
        return try {
            val surface = Surface(layer)
            try {
                val canvas = surface.lockCanvas(null)
                try { canvas.drawColor(JiancaiTokens.WindowBg.toArgb()) }
                finally { surface.unlockCanvasAndPost(canvas) }
            } finally { surface.release() }
            val tx = parent.buildReparentTransaction(layer) ?: run { release(); return null }
            tx.use {
                it.setPosition(layer, 0f, root.height.toFloat())
                    .setScale(layer, root.width / 16f, height / 16f)
                    .setVisibility(layer, true).apply()
            }
            release
        } catch (e: RuntimeException) {
            release()
            null
        } catch (e: Surface.OutOfResourcesException) {
            release()
            null
        }
    }
}
