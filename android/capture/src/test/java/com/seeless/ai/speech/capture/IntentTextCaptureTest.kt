package com.seeless.ai.speech.capture

/**
 * Intent parsing tests require an Android instrumented/Robolectric environment
 * because they use android.content.Intent.
 *
 * Covered behaviors (verify on device/CI later):
 * - ACTION_SEND + EXTRA_TEXT → CaptureSource.Share
 * - ACTION_PROCESS_TEXT + EXTRA_PROCESS_TEXT → CaptureSource.ProcessText
 * - empty extras → DomainError.EmptyText / CaptureFailed
 *
 * Clipboard path is explicitly NOT used by IntentTextCapture.
 */
class IntentTextCaptureTestPlaceholder
