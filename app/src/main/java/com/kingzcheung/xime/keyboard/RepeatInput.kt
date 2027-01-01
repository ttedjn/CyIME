package com.kingzcheung.xime.keyboard

import java.util.concurrent.atomic.AtomicBoolean

/** One outstanding repeat per hold. A tap is never coalesced with a hold or another tap. */
class RepeatInput {
    private val active = AtomicBoolean(true)
    private val pending = AtomicBoolean(false)
    private var deletedImeContent = false
    val isActive: Boolean get() = active.get()
    // 触摸线程只为本拍登记反馈。排队时随动作转交给 FIFO，忙时丢弃，不能覆盖上一拍。
    private var localFeedback: (() -> Unit)? = null
    private var queuedFeedback: (() -> Unit)? = null
    private var handled = false

    internal fun deferFeedback(action: (() -> Unit)?) { localFeedback = action }

    fun acquire(): Boolean {
        val feedback = localFeedback
        localFeedback = null
        if (!active.get() || !pending.compareAndSet(false, true)) return false
        queuedFeedback = feedback
        return true
    }

    internal fun markHandled(changed: Boolean = true) { handled = changed }

    fun completed() {
        val feedback = queuedFeedback
        queuedFeedback = null
        val play = handled && isActive
        handled = false
        pending.set(false)
        if (play) feedback?.invoke()
    }
    fun stop() { active.set(false) }
    /** Called in delete FIFO order. Once this press consumes composition, only a new press may
     * start deleting text that was already in the editor. Dismissing candidates does not count. */
    fun allowsDeletion(imeContent: Boolean): Boolean {
        if (imeContent) deletedImeContent = true else if (deletedImeContent) stop()
        markHandled(isActive)
        return isActive
    }
    fun dispatch(action: () -> Unit) {
        val previous = current.get()
        current.set(this)
        try {
            action()
            // 展开页的笔画筛选等直接在本地处理，不进入删除队列。
            if (isActive) localFeedback?.invoke()
        } finally {
            localFeedback = null
            current.set(previous)
        }
    }
    companion object { val current = ThreadLocal<RepeatInput?>() }
}
