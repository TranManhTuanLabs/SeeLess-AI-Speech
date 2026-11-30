package com.seeless.ai.speech.capture

import com.seeless.ai.speech.core.CaptureSource
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.core.InMemoryActiveTextHolder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureCoordinatorTest {

    private class FakeCapture(
        private val result: DomainResult<CaptureResult>,
    ) : TextCapture {
        var calls = 0
        override suspend fun capture(source: CaptureSource): DomainResult<CaptureResult> {
            calls++
            return result
        }
    }

    @Test
    fun captureManual_setsActiveText() {
        val holder = InMemoryActiveTextHolder()
        val coordinator = CaptureCoordinator(
            clipboardCapture = FakeCapture(DomainResult.Err(com.seeless.ai.speech.core.DomainError.EmptyText())),
            activeTextHolder = holder,
            clock = { 100L },
        )
        val result = coordinator.captureManual("  Hello SeeLess  ")
        assertTrue(result.isOk)
        assertEquals("Hello SeeLess", holder.current?.value)
        assertEquals(CaptureSource.Manual, holder.current?.source)
    }

    @Test
    fun captureManual_blank_fails() {
        val holder = InMemoryActiveTextHolder()
        val coordinator = CaptureCoordinator(
            clipboardCapture = FakeCapture(DomainResult.Err(com.seeless.ai.speech.core.DomainError.EmptyText())),
            activeTextHolder = holder,
        )
        assertTrue(coordinator.captureManual("  ").isErr)
        assertNull(holder.current)
    }

    @Test
    fun captureClipboard_commitsOnSuccess() = runBlocking {
        val holder = InMemoryActiveTextHolder()
        val fake = FakeCapture(
            DomainResult.Ok(
                CaptureResult(
                    text = "From clip",
                    source = CaptureSource.Clipboard,
                    metadata = CaptureMetadata(capturedAtEpochMs = 5L),
                )
            )
        )
        val coordinator = CaptureCoordinator(fake, holder)
        val result = coordinator.captureClipboard()
        assertTrue(result.isOk)
        assertEquals(1, fake.calls)
        assertEquals("From clip", holder.current?.value)
        assertEquals(CaptureSource.Clipboard, holder.current?.source)
    }

    @Test
    fun captureClipboard_singleCall_notAPollLoop() = runBlocking {
        val holder = InMemoryActiveTextHolder()
        val fake = FakeCapture(
            DomainResult.Ok(CaptureResult("x", CaptureSource.Clipboard))
        )
        val coordinator = CaptureCoordinator(fake, holder)
        coordinator.captureClipboard()
        coordinator.captureClipboard()
        assertEquals(2, fake.calls) // only explicit calls, still not background polling
    }
}
