package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.model.ModelManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun JiancaiTemplateCard(
    busy: Boolean,
    applied: Boolean,
    onStart: () -> Unit,
    onDone: (Boolean) -> Unit,
) {
    val app = LocalContext.current.applicationContext
    var error by rememberSaveable {
        mutableStateOf(if (JiancaiTemplate.needsPlugins(app)) "插件尚未准备完成。" else "")
    }
    LaunchedEffect(busy) {
        if (!busy) return@LaunchedEffect
        try {
            val failures = withContext(Dispatchers.IO) { JiancaiTemplate.apply(app) }
            error = if (failures.isEmpty()) "" else failures.joinToString("、") + "未就绪，可重试或稍后在插件管理中处理。"
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = "简彩设置未全部保存，请重试。"
        }
        onDone(JiancaiTemplate.isApplied(app))
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (applied) "简彩 · 已应用" else "简彩", style = MaterialTheme.typography.titleLarge)
            Text("全拼 26 键 · 横屏悬浮 · 自定义滑键与工具栏", style = MaterialTheme.typography.bodyMedium)
            if (applied) {
                val revision by ModelManager.installedRevision.collectAsState()
                val ready by produceState<Int?>(null, revision) {
                    value = withContext(Dispatchers.IO) {
                        JiancaiTemplate.models.count { ModelManager.isModelDownloaded(app, it) }
                    }
                }
                Text(when (ready) {
                    null -> "正在检查语音、手写、识字和翻译资源…"
                    JiancaiTemplate.models.size -> "10 项模型与引擎均已就绪"
                    else -> "已就绪 $ready / 10 项。其余资源在后台补齐，可先打字，在模型管理中查看进度。"
                }, style = MaterialTheme.typography.bodySmall)
            } else {
                Text("启用翻译和 Windows 剪贴板插件。缺少的模型默认等 Wi-Fi 下载，不迁移账号、个人词库或剪贴板内容。",
                    style = MaterialTheme.typography.bodySmall)
            }
            when {
                busy -> LinearProgressIndicator(Modifier.fillMaxWidth())
                error.isNotBlank() -> {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = onStart) { Text("重试") }
                }
                !applied -> Button(onClick = onStart) { Text("一键应用简彩") }
            }
        }
    }
}
