package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import com.kingzcheung.xime.speech.RecognitionState
import com.kingzcheung.xime.ui.keyboard.LocalKeyGapLightVoice
import com.kingzcheung.xime.viewmodel.KeyboardUiState
import kotlin.math.abs

private val VoiceCardBg = Color(0xF51B1B20)
private val VoiceCardTextBg = Color(0x16FFFFFF)
private val VoiceCancelRed = Color(0xFFE5534B)
private val VoiceCancelTextRed = Color(0xFFFF8680)
private val VoiceScrimColor = Color(0x88000000)

/**
 * 长按空格键语音输入时浮在键盘上方区域的实时状态弹窗：
 * - 不注册任何 clickable / pointerInput，保持手指按住空格键的触摸流不被打断；
 * - 实时读取 [LocalKeyGapLightVoice] 与频谱数组在绘制阶段更新声波条，零重组开销；
 * - 支持上滑进入“松手取消”红色警示态与实时识别文本预览。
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
    val activeBorder = if (cancelArmed) VoiceCancelRed else JiancaiTokens.AccentPurple
    val accentTint = if (cancelArmed) VoiceCancelRed else JiancaiTokens.AccentPurple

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
            .background(VoiceScrimColor)
            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 52.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 236.dp, max = 308.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(VoiceCardBg)
                .border(1.5.dp, activeBorder.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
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
                        .size(38.dp)
                        .drawBehind {
                            val amp = amplitudeProvider().coerceIn(0f, 1f)
                            val outerRadius = size.minDimension * (0.52f + 0.24f * amp)
                            drawCircle(
                                color = accentTint.copy(alpha = 0.22f + 0.24f * amp),
                                radius = outerRadius,
                            )
                            drawCircle(
                                color = accentTint,
                                radius = size.minDimension * 0.44f,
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
                cancelArmed = cancelArmed,
                amplitudeProvider = amplitudeProvider,
                spectrumProvider = spectrumProvider,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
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
    cancelArmed: Boolean,
    amplitudeProvider: () -> Float,
    spectrumProvider: () -> FloatArray,
    modifier: Modifier = Modifier,
) {
    val barCount = 11
    Canvas(modifier = modifier) {
        val amp = amplitudeProvider().coerceIn(0f, 1f)
        val spectrum = spectrumProvider()
        val barWidth = 5.dp.toPx()
        val spacing = 6.dp.toPx()
        val totalWidth = barCount * barWidth + (barCount - 1) * spacing
        val startX = (size.width - totalWidth) / 2f
        val centerIdx = barCount / 2

        for (i in 0 until barCount) {
            val distNorm = 1f - (abs(i - centerIdx).toFloat() / (centerIdx + 0.5f))
            val band = if (spectrum.isNotEmpty()) spectrum[i % spectrum.size].coerceIn(0f, 1f) else amp
            val level = maxOf(band, amp * (0.45f + 0.55f * distNorm))
            val baseRatio = 0.20f + 0.16f * distNorm
            val barHeight = (size.height * (baseRatio + 0.78f * level).coerceIn(0.18f, 1f))
            val x = startX + i * (barWidth + spacing)
            val y = (size.height - barHeight) / 2f
            val color = if (cancelArmed) {
                VoiceCancelRed.copy(alpha = 0.45f + 0.35f * distNorm)
            } else if (i % 2 == 0) {
                JiancaiTokens.CandidateFirst.copy(alpha = 0.55f + 0.45f * level)
            } else {
                JiancaiTokens.AccentPurple.copy(alpha = 0.65f + 0.35f * level)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
