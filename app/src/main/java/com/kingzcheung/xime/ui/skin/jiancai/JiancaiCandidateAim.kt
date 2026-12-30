package com.kingzcheung.xime.ui.skin.jiancai

import com.kingzcheung.xime.service.CandidateState
import com.kingzcheung.xime.service.ShownFrame

/** 只记录简彩横栏实际展示的版本，不干预引擎排名和空格选词。时间统一用 uptime。 */
internal class JiancaiCandidateAim {
    private val frames = ShownFrame()
    private var revision = -1L
    private var changedAt = 0L

    fun shown(state: CandidateState, now: Long) {
        if (revision == state.engineRevision) return
        revision = state.engineRevision
        changedAt = now
        frames.onShown(revision, now, state)
    }

    fun target(current: CandidateState, index: Int, downAt: Long): CandidateState {
        // 只补偿眼睛已经瞄准、手指尚在途中这一小段。触摸事件排队时以实际落指时间为准。
        if (current.engineRevision != revision || downAt - changedAt >= 120L ||
            !current.isComposing || current.hasPrevPage || current.engineInput.isEmpty() ||
            !current.engineInput.all { it in 'a'..'z' }) return current
        val old = frames.seenBeforeReplaced(downAt) ?: return current
        if (!old.isComposing || old.hasPrevPage || old.engineInput != current.engineInput ||
            old.engineRevision + 1 != revision || old.preeditText != current.preeditText ||
            old.candidateActions.any { it.isPluginCandidate } || current.candidateActions.any { it.isPluginCandidate } ||
            index !in old.candidates.indices || index !in current.candidates.indices ||
            old.candidates[index] == current.candidates[index]) return current

        // 候选宽度变化时，同一个序号可能已经不是原落点；只保护位置明确的等宽汉字。
        for (i in 0..index) {
            val a = old.candidates[i]
            val b = current.candidates[i]
            if (a == b) continue
            if (a.length != b.length || !a.all { it in '一'..'鿿' } || !b.all { it in '一'..'鿿' }) return current
        }
        return old
    }
}
