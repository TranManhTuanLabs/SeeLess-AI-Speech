package com.seeless.ai.speech.reader

import java.net.URLEncoder

// Completion + share text for a finished read (Mac RSVPView §14.5 /
// RSVPShare.swift — same words, SeeLess name + repo link).
const val SEELESS_REPO_URL = "https://github.com/TranManhTuanLabs/SeeLess-AI-Speech"

// Elapsed time in natural words ("45 seconds", "1 minute",
// "2 minutes, 30 seconds") — for the share text.
fun elapsedNaturalText(elapsedSeconds: Long): String {
    val total = elapsedSeconds.coerceAtLeast(0)
    if (total < 60) return if (total == 1L) "1 second" else "$total seconds"
    val minutes = total / 60
    val seconds = total % 60
    val minuteText = if (minutes == 1L) "1 minute" else "$minutes minutes"
    if (seconds == 0L) return minuteText
    val secondText = if (seconds == 1L) "1 second" else "$seconds seconds"
    return "$minuteText, $secondText"
}

// "Congratulations! You just read X words in Y minutes, Z seconds!"
fun completionText(wordCount: Int, elapsedSeconds: Long): String {
    return "Congratulations! You just read $wordCount words in " +
        "${elapsedNaturalText(elapsedSeconds)}!"
}

// Share text: the real stats of the finished read, so the share is personal.
fun shareText(wordCount: Int, elapsedSeconds: Long): String =
    "I just read $wordCount words in ${elapsedNaturalText(elapsedSeconds)} " +
        "with SeeLess Fast Read — read 2–3x faster and improve your " +
        "learning experience!"

// Where a finished read can be shared to (Mac share row, 6 platforms).
enum class SharePlatform {
    Facebook, Threads, X, Reddit, LinkedIn, Mail;

    /** Short name shown on the button. */
    val displayName: String
        get() = when (this) {
            Facebook -> "Facebook"
            Threads -> "Threads"
            X -> "X"
            Reddit -> "Reddit"
            LinkedIn -> "LinkedIn"
            Mail -> "Mail"
        }
}

// Share URL for this platform. Facebook and LinkedIn take only the link
// (Facebook removed the `quote` param; LinkedIn's share-offsite takes
// only a URL); the rest take the text too. The link is always the repo.
fun shareUrl(platform: SharePlatform, text: String): String {
    val repo = URLEncoder.encode(SEELESS_REPO_URL, "UTF-8")
    val encodedText = URLEncoder.encode(text, "UTF-8")
    return when (platform) {
        SharePlatform.Facebook ->
            "https://www.facebook.com/sharer/sharer.php?u=$repo"
        SharePlatform.Threads ->
            "https://www.threads.net/intent/post?text=" +
                URLEncoder.encode("$text $SEELESS_REPO_URL", "UTF-8")
        SharePlatform.X ->
            "https://twitter.com/intent/tweet?text=$encodedText&url=$repo"
        SharePlatform.Reddit ->
            "https://www.reddit.com/submit?url=$repo&title=$encodedText"
        SharePlatform.LinkedIn ->
            "https://www.linkedin.com/sharing/share-offsite/?url=$repo"
        SharePlatform.Mail ->
            "mailto:?subject=SeeLess&body=" +
                URLEncoder.encode("$text\n\n$SEELESS_REPO_URL", "UTF-8")
    }
}
