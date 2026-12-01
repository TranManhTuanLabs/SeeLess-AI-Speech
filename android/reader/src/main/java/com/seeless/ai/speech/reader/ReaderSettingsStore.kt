package com.seeless.ai.speech.reader

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// One reader settings object for both surfaces (Lite overlay + Read tab):
// a change on either side is visible on the other. In-memory only —
// nothing here is persisted across app restarts (same as before).
class ReaderSettingsStore(initial: ReaderSettings = ReaderSettings()) {
    private val _settings = MutableStateFlow(initial)
    val settings: StateFlow<ReaderSettings> = _settings.asStateFlow()

    fun update(transform: (ReaderSettings) -> ReaderSettings) {
        _settings.value = transform(_settings.value)
    }
}
