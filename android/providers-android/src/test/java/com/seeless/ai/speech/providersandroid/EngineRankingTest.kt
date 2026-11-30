package com.seeless.ai.speech.providersandroid

import org.junit.Assert.assertEquals
import org.junit.Test

class EngineRankingTest {
    @Test
    fun ranksGoogleFirstWhenPresent() {
        val ranked = AndroidTtsEngineDiscovery.rankPackages(
            listOf(
                "com.k2fsa.sherpa.onnx.tts.engine",
                "com.google.android.tts",
                "dev.ahmedmohamed.hayaitts",
            )
        )
        assertEquals("com.google.android.tts", ranked.first())
        assertEquals("dev.ahmedmohamed.hayaitts", ranked[1])
        assertEquals("com.k2fsa.sherpa.onnx.tts.engine", ranked[2])
    }

    @Test
    fun preservesUnknownEnginesAfterKnown() {
        val ranked = AndroidTtsEngineDiscovery.rankPackages(
            listOf("com.example.other.tts", "com.google.android.tts")
        )
        assertEquals(listOf("com.google.android.tts", "com.example.other.tts"), ranked)
    }
}
