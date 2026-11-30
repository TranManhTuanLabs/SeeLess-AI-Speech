package com.seeless.ai.speech.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory holder for the current ActiveText.
 * Not a database. Not a history list.
 *
 * [changes] emits whenever set/clear so UI (Smart Sidebar) can react without polling.
 */
interface ActiveTextHolder {
    val current: ActiveText?
    /** Emits current ActiveText or null after each set/clear. */
    val changes: StateFlow<ActiveText?>
    fun set(text: ActiveText)
    fun clear()
    fun replaceFromCapture(raw: String, source: CaptureSource, nowEpochMs: Long = 0L): DomainResult<ActiveText>
}

class InMemoryActiveTextHolder : ActiveTextHolder {
    private val _changes = MutableStateFlow<ActiveText?>(null)

    override val changes: StateFlow<ActiveText?> = _changes.asStateFlow()

    override val current: ActiveText?
        get() = _changes.value

    override fun set(text: ActiveText) {
        _changes.value = text.normalized().takeIf { it.isUsable }
    }

    override fun clear() {
        _changes.value = null
    }

    override fun replaceFromCapture(
        raw: String,
        source: CaptureSource,
        nowEpochMs: Long,
    ): DomainResult<ActiveText> {
        val created = ActiveText.fromCapture(raw, source, nowEpochMs)
            ?: return DomainResult.Err(DomainError.EmptyText())
        set(created)
        return DomainResult.Ok(created)
    }
}
