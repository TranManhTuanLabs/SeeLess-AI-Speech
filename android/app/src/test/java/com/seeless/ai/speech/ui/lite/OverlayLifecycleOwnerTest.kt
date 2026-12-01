package com.seeless.ai.speech.ui.lite

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Lifecycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// State machine of the overlay lifecycle owner (JVM test: LifecycleRegistry
// needs a main thread, so InstantTaskExecutorRule provides one).
class OverlayLifecycleOwnerTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Test
    fun startsInitialized_thenMovesToResumed() {
        val owner = OverlayLifecycleOwner()
        assertEquals(Lifecycle.State.INITIALIZED, owner.lifecycle.currentState)
        owner.onCreate()
        assertEquals(Lifecycle.State.CREATED, owner.lifecycle.currentState)
        assertTrue(owner.savedStateRegistry.isRestored)
        owner.onStart()
        assertEquals(Lifecycle.State.STARTED, owner.lifecycle.currentState)
        owner.onResume()
        assertEquals(Lifecycle.State.RESUMED, owner.lifecycle.currentState)
        assertNotNull(owner.viewModelStore)
    }

    @Test
    fun destroyMovesToDestroyed() {
        val owner = OverlayLifecycleOwner()
        owner.onCreate()
        owner.onStart()
        owner.onResume()
        owner.onPause()
        assertEquals(Lifecycle.State.STARTED, owner.lifecycle.currentState)
        owner.onStop()
        assertEquals(Lifecycle.State.CREATED, owner.lifecycle.currentState)
        owner.onDestroy()
        assertEquals(Lifecycle.State.DESTROYED, owner.lifecycle.currentState)
    }
}
