package com.seeless.ai.speech.ui.read

import androidx.compose.ui.graphics.Color
import com.seeless.ai.speech.reader.SharePlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Tests for the hand-drawn share icons (Mac ShareRowView.shareIcon):
// letter + size + circle + letter colors per platform.
class ReaderCelebrationUiTest {

    private val onSurface = Color(0xFF000000)
    private val surface = Color(0xFFFFFFFF)
    private val onSurfaceVariant = Color(0xFF666666)

    @Test
    fun shareIconSpec_facebook_isWhiteFOnBlue() {
        val spec = shareIconSpec(SharePlatform.Facebook, onSurface, surface, onSurfaceVariant)
        assertEquals("f", spec.letter)
        assertEquals(15f, spec.letterSizeSp, 0.001f)
        assertEquals(Color(0xFF1778F2), spec.circleColor)
        assertEquals(Color.White, spec.letterColor)
    }

    @Test
    fun shareIconSpec_threadsAndX_invertWithTheme() {
        val threads = shareIconSpec(SharePlatform.Threads, onSurface, surface, onSurfaceVariant)
        assertEquals("@", threads.letter)
        assertEquals(15f, threads.letterSizeSp, 0.001f)
        assertEquals(onSurface, threads.circleColor)
        assertEquals(surface, threads.letterColor)
        val x = shareIconSpec(SharePlatform.X, onSurface, surface, onSurfaceVariant)
        assertEquals("X", x.letter)
        assertEquals(13f, x.letterSizeSp, 0.001f)
        assertEquals(onSurface, x.circleColor)
        assertEquals(surface, x.letterColor)
    }

    @Test
    fun shareIconSpec_reddit_isWhiteROnOrange() {
        val spec = shareIconSpec(SharePlatform.Reddit, onSurface, surface, onSurfaceVariant)
        assertEquals("R", spec.letter)
        assertEquals(15f, spec.letterSizeSp, 0.001f)
        assertEquals(Color(0xFFFF4500), spec.circleColor)
        assertEquals(Color.White, spec.letterColor)
    }

    @Test
    fun shareIconSpec_linkedIn_isWhiteInOnBlue() {
        val spec = shareIconSpec(SharePlatform.LinkedIn, onSurface, surface, onSurfaceVariant)
        assertEquals("in", spec.letter)
        assertEquals(11f, spec.letterSizeSp, 0.001f)
        assertEquals(Color(0xFF0A66C2), spec.circleColor)
        assertEquals(Color.White, spec.letterColor)
    }

    @Test
    fun shareIconSpec_mail_isEnvelopeOnFaintCircle() {
        val spec = shareIconSpec(SharePlatform.Mail, onSurface, surface, onSurfaceVariant)
        assertNull(spec.letter)
        assertEquals(13f, spec.letterSizeSp, 0.001f)
        assertEquals(onSurfaceVariant.copy(alpha = 0.2f), spec.circleColor)
        assertEquals(onSurface, spec.letterColor)
    }
}
