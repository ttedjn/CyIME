package com.kingzcheung.xime.ui.skin.jiancai

import com.kingzcheung.xime.service.CandidateAction
import com.kingzcheung.xime.service.CandidateState

/** 同码停顿补算时保留有效词位，空位按新排名补齐，不复活已失效的词。 */
internal fun CandidateState.keepJiancaiOrder(previous: CandidateState): CandidateState {
    if (!isComposing || !previous.isComposing || engineInput.isEmpty() || engineInput != previous.engineInput ||
        hasPrevPage || previous.hasPrevPage || isShowingRecentClipboard || previous.isShowingRecentClipboard ||
        candidates.isEmpty() || previous.candidates.isEmpty() || candidates == previous.candidates ||
        candidateActions.any { it.isPluginCandidate } || previous.candidateActions.any { it.isPluginCandidate } ||
        (candidateActions.isNotEmpty() && candidateActions.size != candidates.size)) return this

    // 同形异读按注释区分。显示、注释和引擎序号必须一起移动。
    val available = candidates.indices.groupBy { candidates[it] to candidateComments.getOrNull(it).orEmpty() }
    val order = IntArray(candidates.size) { -1 }
    val used = BooleanArray(candidates.size)
    for (slot in 0 until minOf(order.size, previous.candidates.size)) {
        val key = previous.candidates[slot] to previous.candidateComments.getOrNull(slot).orEmpty()
        val index = available[key]?.singleOrNull() ?: continue
        if (!used[index]) {
            order[slot] = index
            used[index] = true
        }
    }
    var next = 0
    for (slot in order.indices) {
        if (order[slot] >= 0) continue
        while (used[next]) next++
        order[slot] = next++
    }
    if (order.indices.all { order[it] == it }) return this
    return copy(
        candidates = order.map { candidates[it] },
        candidateComments = if (candidateComments.isEmpty()) emptyList() else
            order.map { candidateComments.getOrNull(it).orEmpty() },
        candidateActions = order.map { candidateActions.getOrNull(it) ?: CandidateAction.engine(it) },
    )
}
