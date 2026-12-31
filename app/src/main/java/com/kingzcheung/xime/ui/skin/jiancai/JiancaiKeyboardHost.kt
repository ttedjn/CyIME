package com.kingzcheung.xime.ui.skin.jiancai

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
 * 实时监听设置中“简彩丨深 Amk 皮肤”及独立开关状态。
 */
@Composable
internal fun rememberJiancaiPrefsState(): JiancaiPrefsState {
    val context = LocalContext.current
    var state by remember(context) {
        mutableStateOf(JiancaiPreferences.read(context))
    }
    LaunchedEffect(state.enabled) {
        if (state.enabled) JiancaiAssets.preloadAsync(context)
    }
    DisposableEffect(context) {
        val prefs = SettingsPreferences.getPrefsPublic(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (JiancaiPreferences.isManagedKey(key)) {
                state = JiancaiPreferences.read(context)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
    return state
}

@Composable
internal fun rememberJiancaiSkinEnabled(): Boolean = rememberJiancaiPrefsState().enabled

@Stable
internal class JiancaiSkinSession(
    initialUiState: KeyboardUiState,
    val viewModel: KeyboardViewModel,
    val callbacks: KeyboardCallbacks,
    initialOnKeyPress: (String) -> Unit,
    initialPrefs: JiancaiPrefsState = JiancaiPrefsState(),
) {
    var currentUiState: KeyboardUiState = initialUiState
    var currentOnKeyPress: (String) -> Unit = initialOnKeyPress
    var currentKeyPressOverride: ((String) -> Unit)? = null
    var prefs by mutableStateOf(initialPrefs)
    var voiceSpectrumProvider: () -> FloatArray = { FloatArray(0) }
    var overlay by mutableStateOf(JiancaiOverlay.NONE)
    val previewController = JiancaiSharedPreviewController()

    val stableOnKeyPress: (String) -> Unit = { key ->
        currentOnKeyPress(key)
    }

    val stableDispatchKeyPress: (String) -> Unit = { key ->
        (currentKeyPressOverride ?: currentOnKeyPress)(key)
    }

    val bridge: JiancaiActionBridge = JiancaiActionBridge(
        viewModel = viewModel,
        callbacks = callbacks,
        uiStateProvider = { currentUiState },
        onKeyPress = stableOnKeyPress,
        onOpenOverlay = { target ->
            previewController.clear()
            overlay = target
        },
    )
}

@Composable
internal fun rememberJiancaiSkinSession(
    uiState: KeyboardUiState,
    page: KeyboardPage,
    viewModel: KeyboardViewModel,
    callbacks: KeyboardCallbacks,
    onKeyPress: (String) -> Unit,
    jiancaiPrefs: JiancaiPrefsState = JiancaiPrefsState(),
): JiancaiSkinSession {
    val session = remember(viewModel, callbacks) {
        JiancaiSkinSession(uiState, viewModel, callbacks, onKeyPress, jiancaiPrefs)
    }
    session.currentUiState = uiState
    session.currentOnKeyPress = onKeyPress
    session.prefs = jiancaiPrefs

    LaunchedEffect(uiState.inputSessionId, uiState.currentSchemaId, uiState.handwritingExpanded, page) {
        if (page is KeyboardPage.Overlay || uiState.handwritingExpanded) {
            session.overlay = JiancaiOverlay.NONE
        }
        session.bridge.resetVoiceHold()
        session.previewController.clear()
    }
    LaunchedEffect(uiState.inputSessionId, uiState.currentSchemaId) {
        session.overlay = JiancaiOverlay.NONE
        session.bridge.resetVoiceHold()
        session.previewController.clear()
    }
    LaunchedEffect(uiState.isVoiceMode) {
        if (!uiState.isVoiceMode && session.bridge.voiceHoldActive) {
            session.bridge.resetVoiceHold()
        }
    }
    return session
}

@Composable
internal fun JiancaiTopBar(
    session: JiancaiSkinSession,
    candidateState: State<CandidateState>,
    holdingWords: List<String> = emptyList(),
    holdingIsComposing: Boolean = false,
    holdingIsAssociation: Boolean = false,
    candidatePageExpanded: Boolean = false,
    onToggleExpandCandidates: (() -> Unit)? = null,
    onClearAssociation: (() -> Unit)? = null,
    onCandidateSelect: (Int) -> Unit,
    onCandidateLongClick: ((Int) -> Unit)? = null,
    onAssociationSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    JiancaiCandidateBar(
        candidateState = candidateState,
        bridge = session.bridge,
        holdingWords = holdingWords,
        holdingIsComposing = holdingIsComposing,
        holdingIsAssociation = holdingIsAssociation,
        candidatePageExpanded = candidatePageExpanded,
        onToggleExpandCandidates = onToggleExpandCandidates,
        onClearAssociation = onClearAssociation,
        onCandidateSelect = onCandidateSelect,
        onCandidateLongClick = onCandidateLongClick,
        onAssociationSelect = onAssociationSelect,
        modifier = modifier,
    )
}

@Composable
private fun JiancaiPreviewHost(
    session: JiancaiSkinSession,
    uiState: KeyboardUiState = session.currentUiState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalJiancaiPreview provides session.previewController) {
        Box(
            modifier = modifier.onGloballyPositioned {
                session.previewController.containerBounds = it.boundsInRoot()
            },
        ) {
            content()
            JiancaiSharedPreviewOverlay(controller = session.previewController)
            if (session.bridge.voiceHoldActive && uiState.isVoiceMode) {
                JiancaiVoiceHoldOverlay(
                    uiState = uiState,
                    cancelArmed = session.bridge.voiceHoldCancelArmed,
                    spectrumProvider = session.voiceSpectrumProvider,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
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
    val uiState = session.currentUiState
    if (uiState.handwritingExpanded) return false
    session.currentKeyPressOverride = onKeyPressOverride
    val dispatchKeyPress = session.stableDispatchKeyPress

    val kind = uiState.inputProfile.layout.kind
    if (session.overlay == JiancaiOverlay.NONE && (
            kind == LayoutKind.HANDWRITING ||
                kind == LayoutKind.KANA_KEYPAD ||
                kind == LayoutKind.ZHUYIN ||
                kind == LayoutKind.MERGED ||
                (keyboardState is KeyboardLayoutState.T9Pinyin && t9Controller == null)
            )
    ) {
        return false
    }

    JiancaiPreviewHost(
        session = session,
        uiState = session.currentUiState,
        modifier = modifier,
    ) {
        when (session.overlay) {
            JiancaiOverlay.BAIDU_PANEL -> JiancaiBaiduPanel(
                uiState = uiState,
                callbacks = session.callbacks,
                bridge = session.bridge,
                onClose = { session.overlay = JiancaiOverlay.NONE },
                onKeyPress = dispatchKeyPress,
            )
            JiancaiOverlay.SYMBOL_PANEL -> JiancaiSymbolLayout(
                bridge = session.bridge,
                onClose = { session.overlay = JiancaiOverlay.NONE },
                onKeyPress = dispatchKeyPress,
            )
            JiancaiOverlay.NONE -> when (keyboardState) {
                is KeyboardLayoutState.Number -> JiancaiNumberLayout(
                    uiState = uiState,
                    callbacks = session.callbacks,
                    bridge = session.bridge,
                    onKeyPress = dispatchKeyPress,
                    prefs = session.prefs,
                )
                is KeyboardLayoutState.CommonSymbol,
                is KeyboardLayoutState.Symbol -> JiancaiSymbolLayout(
                    bridge = session.bridge,
                    onClose = { session.viewModel.returnToTextKeyboard() },
                    onKeyPress = dispatchKeyPress,
                )
                is KeyboardLayoutState.Stroke -> JiancaiStrokeLayout(
                    uiState = uiState,
                    callbacks = session.callbacks,
                    bridge = session.bridge,
                    onKeyPress = dispatchKeyPress,
                    prefs = session.prefs,
                )
                is KeyboardLayoutState.T9Pinyin -> JiancaiT9Layout(
                    uiState = uiState,
                    controller = t9Controller!!,
                    callbacks = session.callbacks,
                    bridge = session.bridge,
                    candidateState = candidateState,
                    isEnglish = uiState.isAsciiMode,
                    onKeyPress = dispatchKeyPress,
                    prefs = session.prefs,
                )
                is KeyboardLayoutState.Chinese,
                is KeyboardLayoutState.English -> JiancaiQwertyLayout(
                    session = session,
                    enterKeyText = uiState.enterKeyText,
                    isSttEnabled = uiState.isSttEnabled,
                    candidateState = candidateState,
                    isAsciiMode = keyboardState is KeyboardLayoutState.English || uiState.isAsciiMode,
                    onKeyPress = dispatchKeyPress,
                )
            }
        }
    }
    return true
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
    val uiState = session.currentUiState
    if (!uiState.isAsciiMode && uiState.inputProfile.layout.kind == LayoutKind.KANA_KEYPAD) {
        return false
    }

    JiancaiPreviewHost(
        session = session,
        uiState = session.currentUiState,
        modifier = modifier,
    ) {
        when (session.overlay) {
            JiancaiOverlay.BAIDU_PANEL -> JiancaiBaiduPanel(
                uiState = uiState,
                callbacks = session.callbacks,
                bridge = session.bridge,
                onClose = { session.overlay = JiancaiOverlay.NONE },
                onKeyPress = session.stableOnKeyPress,
            )
            JiancaiOverlay.SYMBOL_PANEL -> JiancaiSymbolLayout(
                bridge = session.bridge,
                onClose = { session.overlay = JiancaiOverlay.NONE },
                onKeyPress = session.stableOnKeyPress,
            )
            JiancaiOverlay.NONE -> when (panelType) {
                PanelType.NUMBER -> JiancaiNumberLayout(
                    uiState = uiState,
                    callbacks = session.callbacks,
                    bridge = session.bridge,
                    onKeyPress = session.stableOnKeyPress,
                    prefs = session.prefs,
                )
                PanelType.COMMON_SYMBOL -> JiancaiSymbolLayout(
                    bridge = session.bridge,
                    onClose = { session.viewModel.exitPanel() },
                    onKeyPress = session.stableOnKeyPress,
                )
            }
        }
    }
    return true
}

/**
 * OverlayRoute.Symbol 的简彩面板接管入口。
 */
@Composable
internal fun JiancaiSymbolOverlaySwitch(
    session: JiancaiSkinSession,
    modifier: Modifier = Modifier,
) {
    JiancaiPreviewHost(
        session = session,
        uiState = session.currentUiState,
        modifier = modifier,
    ) {
        JiancaiSymbolLayout(
            bridge = session.bridge,
            onClose = { session.viewModel.returnToTextKeyboard() },
            onKeyPress = session.stableOnKeyPress,
        )
    }
}

/**
 * OverlayRoute.Edit 的简彩快捷编辑 + 小数字复合面板接管入口。
 */
@Composable
internal fun JiancaiEditOverlaySwitch(
    session: JiancaiSkinSession,
    modifier: Modifier = Modifier,
) {
    JiancaiPreviewHost(
        session = session,
        uiState = session.currentUiState,
        modifier = modifier,
    ) {
        JiancaiBaiduPanel(
            uiState = session.currentUiState,
            callbacks = session.callbacks,
            bridge = session.bridge,
            onClose = { session.viewModel.closeOverlay() },
            onKeyPress = session.stableOnKeyPress,
        )
    }
}

/**
 * 三点展开候选词面板（Screenshot 4）的简彩接管入口。
 */
@Composable
internal fun JiancaiExpandedCandidatesSwitch(
    session: JiancaiSkinSession,
    candidateState: State<CandidateState>,
    onCandidateSelect: (index: Int, isGlobal: Boolean) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    JiancaiPreviewHost(
        session = session,
        uiState = session.currentUiState,
        modifier = modifier,
    ) {
        // 展开页不在单行候选栏的 CompositionLocal 作用域里，沿用相同的双拼显示规则。
        val schema = session.currentUiState.currentSchemaId
        val scheme = remember(schema) { com.kingzcheung.xime.settings.DoublePinyinSchemes.find(schema) }
        val keys = com.kingzcheung.xime.ui.keyboard.rememberDoublePinyinKeysShown()
        val raw = if (com.kingzcheung.xime.ui.keyboard.rememberCorrectionMarksVisible()) {
            val cs = candidateState.value
            remember(cs.correctedCandidates, cs.expandedCandidates) {
                cs.correctedCandidates + cs.expandedCandidates.filter { it.correction.isNotBlank() }
                    .associate { it.text to it.correction }
            }
        } else emptyMap()
        val corrections = remember(raw, scheme, keys) {
            if (scheme == null || !keys) raw else raw.mapValues { (_, marks) ->
                com.kingzcheung.xime.rime.CorrectionMarks.doublePinyin(marks, scheme)
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(
            com.kingzcheung.xime.ui.keyboard.LocalCorrectedCandidates provides corrections,
            com.kingzcheung.xime.ui.keyboard.LocalCorrectionFullScheme provides scheme.takeUnless { keys },
        ) {
            JiancaiExpandedCandidatesPanel(
                candidateState = candidateState,
                bridge = session.bridge,
                isAsciiMode = session.currentUiState.isAsciiMode,
                onCandidateSelect = onCandidateSelect,
                onDelete = onDelete,
                onClose = onClose,
            )
        }
    }
}
