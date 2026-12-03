package com.seeless.ai.speech.reader

import org.junit.Assert.assertEquals
import org.junit.Test

// Celebration text + share URLs for a finished read (Mac formats).
class ReaderCelebrationTest {

    @Test
    fun elapsedNaturalText_secondsUnderAMinute() {
        assertEquals("45 seconds", elapsedNaturalText(45))
        assertEquals("0 seconds", elapsedNaturalText(0))
    }

    @Test
    fun elapsedNaturalText_minutes() {
        assertEquals("1 minute", elapsedNaturalText(60))
        assertEquals("2 minutes", elapsedNaturalText(120))
        assertEquals("1 minute, 30 seconds", elapsedNaturalText(90))
        assertEquals("2 minutes, 30 seconds", elapsedNaturalText(150))
    }

    @Test
    fun completionText_macFormat() {
        assertEquals(
            "Congratulations! You just read 120 words in 2 minutes, 5 seconds!",
            completionText(120, 125),
        )
    }

    @Test
    fun shareText_usesRealStatsAndSeeLessName() {
        assertEquals(
            "I just read 120 words in 2 minutes, 5 seconds with SeeLess " +
                "Fast Read — read 2–3x faster and improve your learning experience!",
            shareText(120, 125),
        )
    }

    @Test
    fun shareUrl_facebookAndLinkedInTakeOnlyTheLink() {
        val repo = "https%3A%2F%2Fgithub.com%2FTranManhTuanLabs%2FSeeLess-AI-Speech"
        assertEquals(
            "https://www.facebook.com/sharer/sharer.php?u=$repo",
            shareUrl(SharePlatform.Facebook, "I just read 120 words"),
        )
        assertEquals(
            "https://www.linkedin.com/sharing/share-offsite/?url=$repo",
            shareUrl(SharePlatform.LinkedIn, "I just read 120 words"),
        )
    }

    @Test
    fun shareUrl_xThreadsRedditMailTakeTextAndLink() {
        val text = "I just read 120 words in 2 minutes"
        assertEquals(
            "https://twitter.com/intent/tweet?text=I+just+read+120+words+in+2+minutes" +
                "&url=https%3A%2F%2Fgithub.com%2FTranManhTuanLabs%2FSeeLess-AI-Speech",
            shareUrl(SharePlatform.X, text),
        )
        assertEquals(
            "https://www.reddit.com/submit?url=https%3A%2F%2Fgithub.com%2FTranManhTuanLabs%2FSeeLess-AI-Speech" +
                "&title=I+just+read+120+words+in+2+minutes",
            shareUrl(SharePlatform.Reddit, text),
        )
        assertEquals(
            "https://www.threads.net/intent/post?text=I+just+read+120+words+in+2+minutes+" +
                "https%3A%2F%2Fgithub.com%2FTranManhTuanLabs%2FSeeLess-AI-Speech",
            shareUrl(SharePlatform.Threads, text),
        )
        assertEquals(
            "mailto:?subject=SeeLess&body=I+just+read+120+words+in+2+minutes%0A%0A" +
                "https%3A%2F%2Fgithub.com%2FTranManhTuanLabs%2FSeeLess-AI-Speech",
            shareUrl(SharePlatform.Mail, text),
        )
    }
}
