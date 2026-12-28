package com.kingzcheung.xime.ui.menubar

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.ui.keyboard.KeyboardPopupBack

// Bound layout work for large articles and single-line logs. Keep surrogate pairs intact.
internal fun readerChunks(text: String): List<String> = buildList {
    var start = 0
    while (start < text.length) {
        var end = minOf(start + 2048, text.length)
        if (end < text.length) {
            val newline = text.lastIndexOf('\n', end - 1)
            if (newline >= start + 1024) end = newline + 1
            if (text[end - 1].isHighSurrogate()) end--
        }
        add(text.substring(start, end))
        start = end
    }
}

@Composable
internal fun ClipboardReader(text: String, onClose: () -> Unit, onPaste: () -> Unit, onEdit: (() -> Unit)?) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("clipboard_board", Context.MODE_PRIVATE) }
    val sizeKey = "jiancai_reader_size"
    var size by remember { mutableIntStateOf(prefs.getInt(sizeKey, 20).coerceIn(14, 36)) }
    fun resize(delta: Int) {
        size = (size + delta).coerceIn(14, 36)
        prefs.edit().putInt(sizeKey, size).apply()
    }
    val close by rememberUpdatedState(onClose)
    DisposableEffect(Unit) {
        val unregister = KeyboardPopupBack.register { close() }
        onDispose { unregister() }
    }
    val colors = MaterialTheme.colorScheme
    val chunks = remember(text) { readerChunks(text) }
    // Keep the grid mounted to preserve scroll position, intercept hits on blank space.
    Column(Modifier.fillMaxSize().background(colors.surface).pointerInput(Unit) {}
        .testTag("clipboard-reader")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) { Text("返回") }
            Text("全文", Modifier.weight(1f), color = colors.onSurface, maxLines = 1)
            TextButton(onClick = { resize(-2) }, enabled = size > 14) { Text("A−") }
            Text("$size", color = colors.onSurfaceVariant)
            TextButton(onClick = { resize(2) }, enabled = size < 36) { Text("A+") }
        }
        SelectionContainer(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 14.dp)) {
                items(chunks.size) { index ->
                    Text(chunks[index], color = colors.onSurface, fontSize = size.sp,
                        lineHeight = (size * 1.45f).sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = {
                runCatching {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("CyIME", text))
                }.onFailure { Toast.makeText(context, "复制失败", Toast.LENGTH_SHORT).show() }
            }) { Text("复制") }
            if (onEdit != null) TextButton(onClick = onEdit) { Text("编辑") }
            TextButton(onClick = onPaste, modifier = Modifier.testTag("clipboard-reader-paste")) { Text("粘贴全文") }
        }
    }
}
