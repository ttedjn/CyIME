package com.kingzcheung.xime.service

import androidx.compose.runtime.mutableStateOf

/** 只在本次编辑期间有效。Android 可能直接收走 IME 窗口，允许在原编辑器请求恢复一次。 */
internal class KeyboardReadingLock {
    private val enabled = mutableStateOf(false)
    val active get() = enabled.value
    private var generation = 0L
    private var lastRestore: Long? = null

    fun toggle() {
        if (active) release() else enabled.value = true
    }

    fun release() {
        enabled.value = false
        lastRestore = null
        generation++
    }

    fun hidden(): Long? = if (active) ++generation else null

    // 延迟期间切换应用、主动收起、反复被宿主拒绝时，不继续争抢窗口。
    fun shouldRestore(ticket: Long, sameEditor: Boolean, now: Long): Boolean {
        if (!active || ticket != generation) return false
        if (!sameEditor || lastRestore?.let { now - it < 500 } == true) {
            release()
            return false
        }
        generation++
        lastRestore = now
        return true
    }
}
