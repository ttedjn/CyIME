package com.kingzcheung.xime.ui.skin.jiancai

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.kingzcheung.xime.keyboard.KeyboardPage
import com.kingzcheung.xime.keyboard.PanelType
import com.kingzcheung.xime.rime.T9InputController
import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.settings.LayoutKind
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.keyboard.KeyboardCallbacks
import com.kingzcheung.xime.ui.keyboard.KeyboardLayoutState
import com.kingzcheung.xime.viewmodel.KeyboardUiState
import com.kingzcheung.xime.viewmodel.KeyboardViewModel

/**
 * 实时监听设置中“简彩丨深 Amk 皮肤”的开关状态。
 */
@Composable
internal fun rememberJiancaiSkinEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember(context) {
        mutableStateOf(SettingsPreferences.isJiancaiSkinEnabled(context))
    }
    DisposableEffect(context) {
        val prefs = SettingsPreferences.getPrefsPublic(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == SettingsPreferences.KEY_JIANCAI_SKIN) {
                enabled = SettingsPreferences.isJiancaiSkinEnabled(context)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
    return enabled
}

@Stable
internal class JiancaiSkinSession(
    val uiState: KeyboardUiState,
    val viewModel: KeyboardViewModel,
    val callbacks: KeyboardCallbacks,
    val onKeyPress: (String) -> Unit,
) {
    var overlay by mutableStateOf(JiancaiOverlay.NONE)

    val bridge: JiancaiActionBridge = JiancaiActionBridge(
        viewModel = viewModel,
        callbacks = callbacks,
        uiState = uiState,
        onKeyPress = onKeyPress,
        onOpenOverlay = { target -> overlay = target },
    )
}

@Composable
internal fun rememberJiancaiSkinSession(
    uiState: KeyboardUiState,
    page: KeyboardPage,
    viewModel: KeyboardViewModel,
    callbacks: KeyboardCallbacks,
    onKeyPress: (String) -> Unit,
): JiancaiSkinSession {
    val session = remember(uiState, viewModel, callbacks, onKeyPress) {
        JiancaiSkinSession(uiState, viewModel, callbacks, onKeyPress)
    }
    LaunchedEffect(uiState.inputSessionId, uiState.currentSchemaId, uiState.handwritingExpanded, page) {
        if (page is KeyboardPage.Overlay || uiState.handwritingExpanded) {
            session.overlay = JiancaiOverlay.NONE
        }
    }
    LaunchedEffect(uiState.inputSessionId, uiState.currentSchemaId) {
        session.overlay = JiancaiOverlay.NONE
    }
    return session
}

@Composable
internal fun JiancaiTopBar(
    session: JiancaiSkinSession,
    page: KeyboardPage,
    candidateState: State<CandidateState>,
    candidatePageExpanded: Boolean,
    onCandidateSelect: (Int) -> Unit,
    onAssociationSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    JiancaiCandidateBar(
        uiState = session.uiState,
        candidateState = candidateState,
        bridge = session.bridge,
        candidatePageExpanded = candidatePageExpanded,
        onToggleExpand = {
            val next = !candidatePageExpanded
            session.viewModel.setCandidatePageExpanded(next)
            if (next) {
                session.callbacks.onRequestExpandedCandidates?.invoke()
            }
        },
        onCandidateSelect = onCandidateSelect,
        onAssociationSelect = onAssociationSelect,
        modifier = modifier,
        inOverlay = page is KeyboardPage.Overlay,
        onOverlayBack = { session.viewModel.backFromOverlay() },
    )
}

/**
 * 渲染主键盘及简彩内部子面板。
 * 对于日语假名、注音、合并 14 键与全屏手写等少见专用布局返回 false，保留 CyIME 原生渲染兜底。
 */
@Composable
internal fun JiancaiMainKeyboardSwitch(
    session: JiancaiSkinSession,
    keyboardState: KeyboardLayoutState,
    candidateState: State<CandidateState>,
    t9Controller: T9InputController?,
    modifier: Modifier = Modifier,
    onKeyPressOverride: ((String) -> Unit)? = null,
): Boolean {
    val uiState = session.uiState
    if (uiState.handwritingExpanded) return false
    val dispatchKeyPress = onKeyPressOverride ?: session.onKeyPress

    when (session.overlay) {
        JiancaiOverlay.BAIDU_PANEL -> {
            JiancaiBaiduPanel(
                uiState = uiState,
                callbacks = session.callbacks,
                bridge = session.bridge,
                onClose = { session.overlay = JiancaiOverlay.NONE },
                onKeyPress = dispatchKeyPress,
                modifier = modifier,
            )
            return true
        }
        JiancaiOverlay.SYMBOL_PANEL -> {
            JiancaiSymbolLayout(
                bridge = session.bridge,
                onClose = { session.overlay = JiancaiOverlay.NONE },
                onKeyPress = dispatchKeyPress,
                modifier = modifier,
            )
            return true
        }
        JiancaiOverlay.NONE -> Unit
    }

    val kind = uiState.inputProfile.layout.kind
    if (kind == LayoutKind.HANDWRITING ||
        kind == LayoutKind.KANA_KEYPAD ||
        kind == LayoutKind.ZHUYIN ||
        kind == LayoutKind.MERGED
    ) {
        return false
    }

    return when (keyboardState) {
        is KeyboardLayoutState.Number -> {
            JiancaiNumberLayout(
                uiState = uiState,
                callbacks = session.callbacks,
                bridge = session.bridge,
                onKeyPress = dispatchKeyPress,
                modifier = modifier,
            )
            true
        }
        is KeyboardLayoutState.CommonSymbol,
        is KeyboardLayoutState.Symbol -> {
            JiancaiSymbolLayout(
                bridge = session.bridge,
                onClose = { session.viewModel.returnToTextKeyboard() },
                onKeyPress = dispatchKeyPress,
                modifier = modifier,
            )
            true
        }
        is KeyboardLayoutState.Stroke -> {
            JiancaiStrokeLayout(
                uiState = uiState,
                callbacks = session.callbacks,
                bridge = session.bridge,
                onKeyPress = dispatchKeyPress,
                modifier = modifier,
            )
            true
        }
        is KeyboardLayoutState.T9Pinyin -> {
            if (t9Controller == null) {
                false
            } else {
                JiancaiT9Layout(
                    uiState = uiState,
                    controller = t9Controller,
                    callbacks = session.callbacks,
                    bridge = session.bridge,
                    candidateState = candidateState,
                    isEnglish = uiState.isAsciiMode,
                    onKeyPress = dispatchKeyPress,
                    modifier = modifier,
                )
                true
            }
        }
        is KeyboardLayoutState.Chinese,
        is KeyboardLayoutState.English -> {
            JiancaiQwertyLayout(
                uiState = uiState,
                viewModel = session.viewModel,
                callbacks = session.callbacks,
                bridge = session.bridge,
                isAsciiMode = keyboardState is KeyboardLayoutState.English || uiState.isAsciiMode,
                onKeyPress = dispatchKeyPress,
                modifier = modifier,
            )
            true
        }
    }
}

/**
 * 渲染独立二级面板（PanelType.NUMBER / PanelType.COMMON_SYMBOL）或在其之上打开的简彩复合面板。
 */
@Composable
internal fun JiancaiPanelSwitch(
    session: JiancaiSkinSession,
    panelType: PanelType,
    modifier: Modifier = Modifier,
): Boolean {
    val uiState = session.uiState
    if (!uiState.isAsciiMode && uiState.inputProfile.layout.kind == LayoutKind.KANA_KEYPAD) {
        return false
    }

    when (session.overlay) {
        JiancaiOverlay.BAIDU_PANEL -> {
            JiancaiBaiduPanel(
                uiState = uiState,
                callbacks = session.callbacks,
                bridge = session.bridge,
                onClose = { session.overlay = JiancaiOverlay.NONE },
                onKeyPress = session.onKeyPress,
                modifier = modifier,
            )
            return true
        }
        JiancaiOverlay.SYMBOL_PANEL -> {
            JiancaiSymbolLayout(
                bridge = session.bridge,
                onClose = { session.overlay = JiancaiOverlay.NONE },
                onKeyPress = session.onKeyPress,
                modifier = modifier,
            )
            return true
        }
        JiancaiOverlay.NONE -> Unit
    }

    return when (panelType) {
        PanelType.NUMBER -> {
            JiancaiNumberLayout(
                uiState = uiState,
                callbacks = session.callbacks,
                bridge = session.bridge,
                onKeyPress = session.onKeyPress,
                modifier = modifier,
            )
            true
        }
        PanelType.COMMON_SYMBOL -> {
            JiancaiSymbolLayout(
                bridge = session.bridge,
                onClose = { session.viewModel.exitPanel() },
                onKeyPress = session.onKeyPress,
                modifier = modifier,
            )
            true
        }
    }
}

/**
 * OverlayRoute.Symbol 的简彩面板接管入口。
 */
@Composable
internal fun JiancaiSymbolOverlaySwitch(
    session: JiancaiSkinSession,
    modifier: Modifier = Modifier,
) {
    JiancaiSymbolLayout(
        bridge = session.bridge,
        onClose = { session.viewModel.returnToTextKeyboard() },
        onKeyPress = session.onKeyPress,
        modifier = modifier,
    )
}

/**
 * OverlayRoute.Edit 的简彩快捷编辑 + 小数字复合面板接管入口。
 */
@Composable
internal fun JiancaiEditOverlaySwitch(
    session: JiancaiSkinSession,
    modifier: Modifier = Modifier,
) {
    JiancaiBaiduPanel(
        uiState = session.uiState,
        callbacks = session.callbacks,
        bridge = session.bridge,
        onClose = { session.viewModel.closeOverlay() },
        onKeyPress = session.onKeyPress,
        modifier = modifier,
    )
}
