package com.kingzcheung.xime.ui.skin.jiancai

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kingzcheung.xime.keyboard.GestureAction
import com.kingzcheung.xime.keyboard.OverlayRoute
import com.kingzcheung.xime.keyboard.PanelType
import com.kingzcheung.xime.ui.keyboard.KeyboardCallbacks
import com.kingzcheung.xime.viewmodel.KeyboardUiState
import com.kingzcheung.xime.viewmodel.KeyboardViewModel

/**
 * 简彩皮肤层内部面板跳转与动作执行器。
 * 将百度皮肤功能码（F1~F84 / Z+*）统一映射到 CyIME 的 ImeKeyRouter、KeyboardCallbacks 与 ViewModel。
 */
internal enum class JiancaiOverlay {
    NONE,
    BAIDU_PANEL,
    SYMBOL_PANEL,
}

@Stable
internal class JiancaiActionBridge(
    private val viewModel: KeyboardViewModel,
    private val callbacks: KeyboardCallbacks,
    private val uiStateProvider: () -> KeyboardUiState,
    private val onKeyPress: (String) -> Unit,
    private val onOpenOverlay: (JiancaiOverlay) -> Unit,
) {
    var voiceHoldActive by mutableStateOf(false)
        private set
    var voiceHoldCancelArmed by mutableStateOf(false)
        private set

    fun pressSound(keyId: String) {
        callbacks.onKeyPressDown?.invoke(keyId)
    }

    fun releaseSound(keyId: String) {
        callbacks.onKeyRelease?.invoke(keyId)
    }

    fun commitText(text: String) {
        (callbacks.onCommitExactText ?: callbacks.onCommitText)?.invoke(text) ?: onKeyPress(text)
    }

    fun sendKey(key: String) {
        onKeyPress(key)
    }

    fun editing(action: String) {
        callbacks.onToolbarEditingAction?.invoke(action)
    }

    /** F47: 全选 */
    fun selectAll() = editing("select_all")

    /** F44: 剪切 */
    fun cut() = editing("cut")

    /** F45: 复制 */
    fun copy() = editing("copy")

    /** F46: 粘贴 */
    fun paste() = editing("paste")

    /** F42: 段首 */
    fun paragraphHome() = editing("home")

    /** F43: 段尾 */
    fun paragraphEnd() = editing("end")

    /** F49 / F50: 上下移动光标 */
    fun moveCursorUp() {
        callbacks.onCursorMoveVertical?.invoke(-1) ?: editing("arrow_up")
    }

    fun moveCursorDown() {
        callbacks.onCursorMoveVertical?.invoke(1) ?: editing("arrow_down")
    }

    /** F51 / F52: 左右移动光标 */
    fun moveCursorLeft(steps: Int = 1) {
        callbacks.onCursorMove?.invoke(-steps) ?: editing("arrow_left")
    }

    fun moveCursorRight(steps: Int = 1) {
        callbacks.onCursorMove?.invoke(steps) ?: editing("arrow_right")
    }

    /** F84: 换行（不影响回车发送） */
    fun newline() = editing("newline")

    /** F40: 清空输入态或清空输入框（支持 CyIME 撤回） */
    fun clearAll() = sendKey("clear_all")

    /** F3: 收起键盘 */
    fun hideKeyboard(fromSwipe: Boolean = false) {
        if (!fromSwipe || !callbacks.readingLocked()) callbacks.onHideKeyboard?.invoke()
    }

    /** F76: 剪贴板历史 */
    fun openClipboard() {
        onOpenOverlay(JiancaiOverlay.NONE)
        viewModel.toggleOverlay(OverlayRoute.Clipboard(0))
    }

    /** F1: 打开符号页 */
    fun openSymbol() {
        onOpenOverlay(JiancaiOverlay.SYMBOL_PANEL)
    }

    /** F7: 打开表情面板 */
    fun openEmoji() {
        onOpenOverlay(JiancaiOverlay.NONE)
        viewModel.toggleOverlay(OverlayRoute.Emoji)
    }

    /** F6: 切换数字键盘 */
    fun openNumber() {
        onOpenOverlay(JiancaiOverlay.NONE)
        callbacks.onCommitTypedBeforeModeChange?.invoke()
        viewModel.enterPanel(PanelType.NUMBER)
    }

    /** F4: 返回主键盘 */
    fun backToText() {
        onOpenOverlay(JiancaiOverlay.NONE)
        viewModel.returnToTextKeyboard()
    }

    /** F15 / F16: 中英切换 */
    fun toggleChineseEnglish() {
        onOpenOverlay(JiancaiOverlay.NONE)
        viewModel.resetShift()
        callbacks.onKeyPress("ime_switch", uiStateProvider().isAsciiMode)
    }

    /** F25: 弹出系统输入法选择器 */
    fun showImePicker() {
        callbacks.onGestureAction?.invoke(GestureAction.COMMAND, "show_ime_picker")
            ?: callbacks.onSwitchKeyboard?.invoke()
    }

    /** F31: 打开 CyIME 设置 */
    fun openSettings() {
        onOpenOverlay(JiancaiOverlay.NONE)
        callbacks.onSettings?.invoke()
    }

    /** 打开手写 */
    fun toggleHandwriting() {
        onOpenOverlay(JiancaiOverlay.NONE)
        callbacks.onCommitCandidateBeforeModeChange?.invoke()
        callbacks.onHandwritingToggle?.invoke()
    }

    /** F72: 语音输入开关（工具栏点击用） */
    fun toggleVoice() {
        onOpenOverlay(JiancaiOverlay.NONE)
        callbacks.onCommitCandidateBeforeModeChange?.invoke()
        callbacks.onVoiceStickyToggle?.invoke()
    }

    /** 长按空格开始按住说话；若本次由空格拉起语音返回 true，松手时由 onVoiceHoldEnd/Cancel 依据实时 service 状态收尾。 */
    fun beginVoiceHold(): Boolean {
        onOpenOverlay(JiancaiOverlay.NONE)
        val wasVoiceActive = uiStateProvider().let { it.isVoiceMode || it.voiceSticky }
        if (!wasVoiceActive) {
            callbacks.onCommitCandidateBeforeModeChange?.invoke()
        }
        callbacks.onVoiceStickyToggle?.invoke()
        // 注意：uiStateProvider 来自上一次 Compose 重组快照，无法在 onVoiceStickyToggle 后同步读到新状态；
        // 直接返回 !wasVoiceActive，由 ImeKeyboardCallbacks.onVoiceHoldEnd/Cancel 内部读取实时的 service.uiState.value 决定是否收尾。
        val started = !wasVoiceActive
        voiceHoldCancelArmed = false
        voiceHoldActive = started
        return started
    }

    fun updateVoiceHoldCancelArmed(armed: Boolean) {
        voiceHoldCancelArmed = armed
    }

    fun resetVoiceHold() {
        voiceHoldActive = false
        voiceHoldCancelArmed = false
    }

    fun endVoiceHold() {
        resetVoiceHold()
        callbacks.onVoiceHoldEnd?.invoke()
    }

    fun cancelVoiceHold() {
        resetVoiceHold()
        callbacks.onVoiceHoldCancel?.invoke()
    }

    /** 打开 CyIME 工具菜单（保留插件、无痕、简繁、全半角、OCR、键盘调节等完整能力） */
    fun openMenu() {
        onOpenOverlay(JiancaiOverlay.NONE)
        viewModel.toggleOverlay(OverlayRoute.Menu)
    }

    /** 打开方案切换列表 */
    fun openSchemaList() {
        onOpenOverlay(JiancaiOverlay.NONE)
        viewModel.toggleOverlay(OverlayRoute.SchemaList)
    }

    /** Z+baidu: 打开简彩快捷编辑与数字复合面板 */
    fun openBaiduPanel() {
        onOpenOverlay(JiancaiOverlay.BAIDU_PANEL)
    }
}
