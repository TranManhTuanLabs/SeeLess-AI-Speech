package com.seeless.ai.speech.core

/**
 * Where text entered the product.
 * Clipboard is one capture source (primary daily path); others enter the same Capture Event Engine.
 */
enum class CaptureSource {
    /** Primary path — clipboard-first */
    Clipboard,
    /** Android share target */
    Share,
    /** Process Text system entry */
    ProcessText,
    /** Manual paste/type on Speak screen */
    Manual,
    /** Future OCR pipeline */
    Ocr,
    Unknown,
}
