package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.speech.RecognitionState
import com.kingzcheung.xime.ui.keyboard.LocalKeyGapLightVoice
import com.kingzcheung.xime.viewmodel.KeyboardUiState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

internal const val JIANCAI_VOICE_BAR_COUNT = 11

private val VoiceCardBg = Color(0xF51B1B20)
private val VoiceCardTextBg = Color(0x16FFFFFF)
private val VoiceCancelRed = Color(0xFFE5534B)
private val VoiceCancelTextRed = Color(0xFFFF8680)
private val VoiceScrimColor = Color(0x88000000)
private val VoiceCardShape = RoundedCornerShape(16.dp)

/**
 * 帧率无关的非对称指数平滑：开口起势快（attackRate 较高），收声回落柔（releaseRate 较低），
 * 在 60Hz / 90Hz / 120Hz 屏幕上呈现一致的阻尼弹性。
 */
internal fun smoothTowards(
    current: Float,
    target: Float,
    dtSec: Float,
    attackRate: Float,
    releaseRate: Float,
): Float {
    val clampedTarget = target.coerceIn(0f, 1f)
    val clampedCurrent = current.coerceIn(0f, 1f)
    val dt = dtSec.coerceIn(0f, 0.05f)
    val rate = if (clampedTarget >= clampedCurrent) attackRate else releaseRate
    val factor = 1f - exp(-rate * dt)
    return (clampedCurrent + (clampedTarget - clampedCurrent) * factor).coerceIn(0f, 1f)
}

/**
 * 将频谱数组对称映射到波形柱（中心对应中低频人声能量，两侧对称展开到中高频），
 * 并对相邻频段做线性插值，避免频谱取模造成的左右跳变。
 */
internal fun sampleSymmetricBand(
    spectrum: FloatArray,
    barIndex: Int,
    barCount: Int,
    fallbackAmp: Float,
): Float {
    val amp = fallbackAmp.coerceIn(0f, 1f)
    if (spectrum.isEmpty() || barCount <= 0) return amp
    val center = (barCount - 1) / 2f
    val distFromCenter = abs(barIndex - center)
    val maxDist = center.coerceAtLeast(1f)
    val maxUsableBin = (spectrum.size - 1).coerceAtMost(7).coerceAtLeast(0)
    val exactBin = (distFromCenter / maxDist) * maxUsableBin
    val lo = exactBin.toInt().coerceIn(0, spectrum.lastIndex)
    val hi = (lo + 1).coerceIn(0, spectrum.lastIndex)
    val frac = (exactBin - lo).coerceIn(0f, 1f)
    return (spectrum[lo] * (1f - frac) + spectrum[hi] * frac).coerceIn(0f, 1f)
}

private class JiancaiVoiceMotionState(barCount: Int) {
    val frameTick = mutableLongStateOf(0L)
    var appearProgress: Float = 0f
    var smoothAmp: Float = 0f
    var cancelBlend: Float = 0f
    var phaseSec: Float = 0f
    var ringPhase: Float = 0f
    val smoothBars = FloatArray(barCount)
}

/**
 * 长按空格键语音输入时浮在键盘上方区域的实时状态弹窗：
 * - 不注册任何 clickable / pointerInput，保持手指按住空格键的触摸流不被打断；
 * - 由 `withFrameNanos` 驱动 60/90/120Hz 全刷新率平滑插值、呼吸波纹与涟漪扩散，
 *   弥补底层音频采样约 80~100ms 一次的阶梯感；
 * - 所有逐帧状态仅在 `graphicsLayer` / `drawBehind` / `Canvas` 绘制阶段读取，零 Compose 重组开销；
 * - 弹窗销毁时协程自动取消，空闲态零 CPU / 电量消耗。
 */
@Composable
internal fun JiancaiVoiceHoldOverlay(
    uiState: KeyboardUiState,
    cancelArmed: Boolean,
    spectrumProvider: () -> FloatArray,
    modifier: Modifier = Modifier,
) {
    val fontFamily = rememberJiancaiFont()
    val amplitudeProvider = LocalKeyGapLightVoice.current ?: { 0f }
    val currentAmpProvider by rememberUpdatedState(amplitudeProvider)
    val currentSpectrumProvider by rememberUpdatedState(spectrumProvider)
    val currentCancelArmed by rememberUpdatedState(cancelArmed)
    val currentProcessing by rememberUpdatedState(uiState.voiceRecognitionState == RecognitionState.PROCESSING)

    val motion = remember { JiancaiVoiceMotionState(JIANCAI_VOICE_BAR_COUNT) }

    LaunchedEffect(motion) {
        var lastNanos = 0L
        val center = (JIANCAI_VOICE_BAR_COUNT - 1) / 2f
        val maxDist = center.coerceAtLeast(1f)
        while (true) {
            withFrameNanos { frameNanos ->
                val dtSec = if (lastNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastNanos = frameNanos

                val rawAmp = currentAmpProvider().coerceIn(0f, 1f)
                val spectrum = currentSpectrumProvider()
                val isCancel = currentCancelArmed
                val isProcessing = currentProcessing

                motion.appearProgress = smoothTowards(
                    current = motion.appearProgress,
                    target = 1f,
                    dtSec = dtSec,
                    attackRate = 18f,
                    releaseRate = 18f,
                )
                motion.cancelBlend = smoothTowards(
                    current = motion.cancelBlend,
                    target = if (isCancel) 1f else 0f,
                    dtSec = dtSec,
                    attackRate = 14f,
                    releaseRate = 14f,
                )
                val ampTarget = if (isCancel) 0f else rawAmp
                motion.smoothAmp = smoothTowards(
                    current = motion.smoothAmp,
                    target = ampTarget,
                    dtSec = dtSec,
                    attackRate = 22f,
                    releaseRate = 8.5f,
                )

                // 说话音量越高，波形与声环推进越灵动；静音时保持轻柔呼吸节奏
                val speedScale = when {
                    isCancel -> 0.35f
                    isProcessing -> 1.35f
                    else -> 0.72f + 0.95f * motion.smoothAmp
                }
                motion.phaseSec += dtSec * speedScale * 4.4f
                motion.ringPhase = (motion.ringPhase + dtSec * (0.68f + 0.58f * motion.smoothAmp)) % 1f

                val bars = motion.smoothBars
                for (i in bars.indices) {
                    val distNorm = 1f - (abs(i - center) / (maxDist + 0.4f))
                    val target = when {
                        isCancel -> {
                            0.08f + 0.06f * (0.5f + 0.5f * sin(motion.phaseSec * 0.6f + i * 0.5f))
                        }
                        isProcessing -> {
                            val wave = 0.5f + 0.5f * sin(motion.phaseSec * 1.35f - i * 0.68f)
                            (0.18f + 0.44f * wave * distNorm).coerceIn(0f, 1f)
                        }
                        else -> {
                            val band = sampleSymmetricBand(spectrum, i, bars.size, rawAmp)
                            // 在 100ms 采样间隔之间叠加柔和的谐波律动，使跳动连贯自然
                            val harmonicA = 0.5f + 0.5f * sin(motion.phaseSec + i * 0.72f)
                            val harmonicB = 0.5f + 0.5f * sin(motion.phaseSec * 1.63f - i * 0.47f)
                            val ripple = harmonicA * 0.65f + harmonicB * 0.35f
                            val liveEnergy = maxOf(band, rawAmp * (0.42f + 0.58f * distNorm))
                            val idleBreath = (0.06f + 0.10f * ripple) * (0.55f + 0.45f * distNorm)
                            val voicedBounce = liveEnergy * (0.62f + 0.48f * ripple) * (0.68f + 0.32f * distNorm)
                            (idleBreath + voicedBounce).coerceIn(0f, 1f)
                        }
                    }
                    bars[i] = smoothTowards(
                        current = bars[i],
                        target = target,
                        dtSec = dtSec,
                        attackRate = if (isCancel) 10f else 19f,
                        releaseRate = if (isCancel) 10f else 7.8f,
                    )
                }

                motion.frameTick.longValue = frameNanos
            }
        }
    }

    val titleText = when {
        cancelArmed -> "松手取消语音输入"
        uiState.voiceRecognitionState == RecognitionState.PROCESSING -> "正在识别..."
        uiState.voiceRecognitionState == RecognitionState.ERROR -> "未检测到语音，请重试"
        else -> "正在语音输入..."
    }
    val hintText = if (cancelArmed) "松开手指，已录内容不会上屏" else "松开空格结束并输入  ·  上滑取消"

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                motion.frameTick.longValue
                val scrimAlpha = VoiceScrimColor.alpha * motion.appearProgress
                drawRect(VoiceScrimColor.copy(alpha = scrimAlpha))
            }
            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 52.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 236.dp, max = 308.dp)
                .graphicsLayer {
                    motion.frameTick.longValue
                    val p = motion.appearProgress
                    // 轻量微过冲曲线（无需额外 Animatable 对象）
                    val eased = (1f - (1f - p).pow(3)) + 0.04f * sin(p * PI.toFloat())
                    val scale = 0.90f + 0.10f * eased
                    scaleX = scale
                    scaleY = scale
                    translationY = (1f - p) * 14.dp.toPx()
                    alpha = p.coerceIn(0f, 1f)
                }
                .clip(VoiceCardShape)
                .background(VoiceCardBg)
                .drawWithContent {
                    drawContent()
                    motion.frameTick.longValue
                    val strokePx = 1.5.dp.toPx()
                    val radiusPx = 16.dp.toPx()
                    val borderTint = lerp(JiancaiTokens.AccentPurple, VoiceCancelRed, motion.cancelBlend)
                    val borderAlpha = 0.72f + 0.24f * motion.smoothAmp
                    drawRoundRect(
                        color = borderTint.copy(alpha = borderAlpha.coerceIn(0f, 1f)),
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = strokePx),
                    )
                }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .drawBehind {
                            motion.frameTick.longValue
                            val amp = motion.smoothAmp
                            val blend = motion.cancelBlend
                            val tint = lerp(JiancaiTokens.AccentPurple, VoiceCancelRed, blend)
                            val breath = 0.5f + 0.5f * sin(motion.phaseSec * 0.85f)
                            val baseRadius = size.minDimension * 0.42f

                            // 向外扩散的柔和声波涟漪（取消态自动收敛淡出）
                            val rippleAlphaScale = 1f - blend
                            if (rippleAlphaScale > 0.02f) {
                                val r1 = motion.ringPhase
                                val rippleRadius1 = baseRadius + size.minDimension * (0.34f + 0.14f * amp) * r1
                                val rippleAlpha1 = (1f - r1).pow(1.6f) * (0.24f + 0.34f * amp) * rippleAlphaScale
                                drawCircle(
                                    color = tint.copy(alpha = rippleAlpha1.coerceIn(0f, 1f)),
                                    radius = rippleRadius1,
                                    style = Stroke(width = 1.6.dp.toPx()),
                                )
                            }

                            val glowRadius = size.minDimension * (0.48f + 0.18f * amp + 0.035f * breath)
                            drawCircle(
                                color = tint.copy(alpha = (0.20f + 0.24f * amp).coerceIn(0f, 1f)),
                                radius = glowRadius,
                            )
                            drawCircle(
                                color = tint,
                                radius = baseRadius,
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (cancelArmed) Icons.Default.Close else Icons.Default.Mic,
                        contentDescription = titleText,
                        tint = JiancaiTokens.TextPressed,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = titleText,
                        color = if (cancelArmed) VoiceCancelTextRed else JiancaiTokens.TextPressed,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily,
                        maxLines = 1,
                    )
                    if (!cancelArmed && uiState.voicePluginName.isNotEmpty()) {
                        Text(
                            text = uiState.voicePluginName,
                            color = JiancaiTokens.HintText,
                            fontSize = 11.sp,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            VoiceHoldWaveformBars(
                motion = motion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp),
            )

            if (!cancelArmed && uiState.voiceRecognizedText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(VoiceCardTextBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = uiState.voiceRecognizedText,
                        color = JiancaiTokens.CandidateFirst,
                        fontSize = 14.sp,
                        fontFamily = fontFamily,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Text(
                text = hintText,
                color = if (cancelArmed) VoiceCancelTextRed else JiancaiTokens.HintText,
                fontSize = 12.sp,
                fontFamily = fontFamily,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun VoiceHoldWaveformBars(
    motion: JiancaiVoiceMotionState,
    modifier: Modifier = Modifier,
) {
    val barCount = JIANCAI_VOICE_BAR_COUNT
    Canvas(modifier = modifier) {
        motion.frameTick.longValue
        val blend = motion.cancelBlend
        val barWidth = 4.8.dp.toPx()
        val spacing = 6.2.dp.toPx()
        val totalWidth = barCount * barWidth + (barCount - 1) * spacing
        val startX = (size.width - totalWidth) / 2f
        val center = (barCount - 1) / 2f
        val bars = motion.smoothBars

        for (i in 0 until barCount) {
            val distNorm = 1f - (abs(i - center) / (center + 0.5f))
            val level = bars[i].coerceIn(0f, 1f)
            val baseRatio = 0.14f + 0.10f * distNorm
            val barHeight = size.height * (baseRatio + 0.84f * level).coerceIn(0.14f, 1f)
            val x = startX + i * (barWidth + spacing)
            val y = (size.height - barHeight) / 2f
            val baseColor = if (i % 2 == 0) JiancaiTokens.CandidateFirst else JiancaiTokens.AccentPurple
            val tinted = lerp(baseColor, VoiceCancelRed, blend)
            val alpha = (0.48f + 0.52f * level) * (1f - 0.18f * blend)
            drawRoundRect(
                color = tinted.copy(alpha = alpha.coerceIn(0f, 1f)),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
