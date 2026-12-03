package com.seeless.ai.speech.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

// Tests for the display version ("0.9.12 (Build 102)") + share tagline.
class HomeAppInfoTest {

    @Test
    fun displayVersion_showsShortVersionAndCiBuildNumber() {
        assertEquals("0.9.12 (Build 102)", displayVersion("0.9.12", "102"))
    }

    @Test
    fun displayVersion_localBuildFallsBackToLocal() {
        assertEquals("0.9.12 (Build local)", displayVersion("0.9.12", "local"))
    }

    @Test
    @Suppress("DEPRECATION")
    fun shareTagline_hasTheSameWordsAsTagline() {
        assertEquals(HomeAppInfo.TAGLINE, HomeAppInfo.SHARE_TAGLINE)
    }
}
