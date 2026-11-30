package com.seeless.ai.speech.ui.speak

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.core.DomainResult
import com.seeless.ai.speech.core.PlaybackCommand
import com.seeless.ai.speech.playback.dispatchFully
import kotlinx.coroutines.launch

/**
 * Speak tab — manual path + M1 playback control surface / test harness.
 * Shares ActiveTextHolder with Home / Bubble (no second ActiveText state).
 */
@Composable
fun SpeakScreen(showTopTitle: Boolean = true) {
    val context = LocalContext.current
    val app = context.applicationContext as SeeLessApp
    val scope = rememberCoroutineScope()
    val sessionState by app.playbackController.state.collectAsState()
    val active by app.masterActive.collectAsState()
    val tts by app.ttsSelection.collectAsState()
    val activeText by app.activeTextHolder.changes.collectAsState()

    var text by remember { mutableStateOf("") }
    var status by remember {
        mutableStateOf("Ready. Clipboard → Smart Bubble is the primary interaction feature.")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showTopTitle) {
            Text(
                "Speak",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            "Session: $sessionState · Active: ${if (active) "ON" else "OFF"} · TTS: ${tts.readyState}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            "ActiveText: " + (
                activeText?.value?.let { v ->
                    if (v.length > 80) v.take(80) + "…" else v
                } ?: "(none)"
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Diagnostic: LatestClipboardSnapshot — relative time only (no epoch / no ticking seconds)
        val snapAvailable = runCatching { app.latestClipboardSnapshot.hasUsable }.getOrDefault(false)
        val snapLen = runCatching { app.latestClipboardSnapshot.debugLength() }.getOrDefault(0)
        val snapAt = runCatching { app.latestClipboardSnapshot.debugUpdatedAtEpochMs() }.getOrDefault(0L)
        Text(
            "Latest Clipboard Snapshot: " +
                if (snapAvailable) {
                    "AVAILABLE · Length: $snapLen" +
                        if (snapAt > 0L) " · Updated: ${relativeTimeLabel(snapAt)}" else ""
                } else {
                    "EMPTY"
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "This screen is for testing and debugging app features and modules, not for primary use.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Long-text UI safety: keep full string for speech; avoid heavy TextField layout.
        val uiSoftLimit = 2_000
        if (text.length > uiSoftLimit) {
            Text(
                "Long text: ${text.length} characters (full text kept for speech).",
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text.take(500) + "…",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                onClick = { text = "" },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Clear text")
            }
            TextButton(
                onClick = {
                    // Allow editing: collapse to first softLimit so TextField can load
                    text = text.take(uiSoftLimit)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Edit truncated copy")
            }
        } else {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                label = { Text("Text") },
            )
        }
        Button(
            onClick = {
                when (val result = app.captureCoordinator.captureManual(text)) {
                    is DomainResult.Ok -> {
                        status = "ActiveText set"
                        app.notifyActiveTextChanged()
                    }
                    is DomainResult.Err -> status = result.error.message
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Set as ActiveText") }

        Button(
            onClick = {
                scope.launch {
                    when (val result = app.captureCoordinator.captureClipboard()) {
                        is DomainResult.Ok -> {
                            text = result.value.value
                            status = "Clipboard captured"
                            app.notifyActiveTextChanged()
                        }
                        is DomainResult.Err -> status = result.error.message
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Capture clipboard now") }

        Button(
            onClick = {
                scope.launch {
                    if (!app.isPipelineActive()) {
                        status = "SeeLess Active is OFF"
                        return@launch
                    }
                    if (!app.isTtsReady()) {
                        status = "TTS not ready: ${tts.statusMessage}"
                        return@launch
                    }
                    val toSpeak = text.ifBlank { app.activeTextHolder.current?.value.orEmpty() }
                    when (val cap = app.captureCoordinator.captureManual(toSpeak)) {
                        is DomainResult.Err -> {
                            status = cap.error.message
                            return@launch
                        }
                        is DomainResult.Ok -> Unit
                    }
                    when (val result = app.playbackController.play(toSpeak, app.defaultSpeakOptions())) {
                        is DomainResult.Ok -> {
                            status = "Speaking…"
                            app.notifyActiveTextChanged()
                        }
                        is DomainResult.Err -> status = result.error.message
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Speak") }

        Button(
            onClick = {
                val r = app.playbackController.pause()
                status = when (r) {
                    is DomainResult.Ok -> "Paused"
                    is DomainResult.Err -> r.error.message
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Pause") }

        Button(
            onClick = {
                scope.launch {
                    // dispatchFully maps Resume → DefaultPlaybackController.resumeAsync()
                    // (Android TTS has no true mid-utterance pause; resume re-speaks retained text)
                    when (val result = app.playbackController.dispatchFully(PlaybackCommand.Resume)) {
                        is DomainResult.Ok -> status = "Resumed (re-speak from retained text) · $sessionState"
                        is DomainResult.Err -> status = "Resume failed: ${result.error.message} · $sessionState"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Resume") }

        Button(
            onClick = {
                scope.launch {
                    when (val result = app.playbackController.replay()) {
                        is DomainResult.Ok -> status = "Replay"
                        is DomainResult.Err -> status = result.error.message
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Replay") }

        Button(
            onClick = {
                val r = app.playbackController.stop()
                status = when (r) {
                    is DomainResult.Ok -> "Stopped"
                    is DomainResult.Err -> r.error.message
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Stop") }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            status,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        // Safe space above floating bottom navigation
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/** Minute-level relative label — no seconds, no live ticker. */
private fun relativeTimeLabel(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val deltaMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val minutes = deltaMs / 60_000L
    return when {
        minutes < 1L -> "Just now"
        minutes < 60L -> "$minutes minute${if (minutes == 1L) "" else "s"} ago"
        else -> {
            val hours = minutes / 60L
            when {
                hours < 24L -> "$hours hour${if (hours == 1L) "" else "s"} ago"
                hours < 48L -> "Yesterday"
                else -> {
                    val days = hours / 24L
                    "$days day${if (days == 1L) "" else "s"} ago"
                }
            }
        }
    }
}
