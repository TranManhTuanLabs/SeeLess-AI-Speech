package com.seeless.ai.speech.reader

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Timer driver: one tick per interval, first tick after one full interval.
class CoroutineTicker(private val scope: CoroutineScope) : WordPlayerClock {

    private val _ticks = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val ticks: SharedFlow<Unit> = _ticks.asSharedFlow()

    private var job: Job? = null

    override fun start(intervalMs: Long) {
        stop()
        job = scope.launch {
            while (isActive) {
                delay(intervalMs.coerceAtLeast(1))
                _ticks.tryEmit(Unit)
            }
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
    }
}
