package com.seeless.ai.speech.ui.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.seeless.ai.speech.reader.ReaderViewModel
import com.seeless.ai.speech.reader.SpeechProviderSpeaker

// Read tab — full reader. Own ReaderViewModel (separate from Lite's);
// same content + controls as the Lite panel. First non-blank ActiveText
// loads once; Reload loads the current one again. "Open Lite overlay"
// opens the same text in the floating panel (test path until the bubble
// launches it in a later step).
@Composable
fun ReadScreen(showTopTitle: Boolean = true) {
    val context = LocalContext.current
    val app = context.applicationContext as SeeLessApp
    val scope = rememberCoroutineScope()
    // Supplier, not the instance: the live provider is bound after TTS
    // discovery, so the reader must resolve it at speak time.
    val speaker = remember { SpeechProviderSpeaker { app.speechProvider } }
    val viewModel = remember { ReaderViewModel(scope, speaker) }
    val uiState by viewModel.uiState.collectAsState()
    val activeText by app.activeTextHolder.changes.collectAsState()
    var loaded by remember { mutableStateOf(false) }

    // One voice: stop Speak playback when the reader starts speaking.
    LaunchedEffect(viewModel) {
        viewModel.speechStarting.collect { app.playbackController.stop() }
    }
    // First non-blank ActiveText loads once; later changes need Reload.
    LaunchedEffect(activeText) {
        val text = activeText?.value
        if (!loaded && !text.isNullOrBlank()) {
            viewModel.loadText(text, app.defaultSpeakOptions().languageTag)
            loaded = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showTopTitle) {
            Text(
                "Read",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            "ActiveText: " + (
                activeText?.value?.let { v ->
                    if (v.length > 80) v.take(80) + "…" else v
                } ?: "(none)"
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    val text = activeText?.value
                    if (!text.isNullOrBlank()) {
                        viewModel.loadText(text, app.defaultSpeakOptions().languageTag)
                        loaded = true
                    }
                },
                enabled = !activeText?.value.isNullOrBlank(),
            ) { Text("Reload ActiveText") }
            OutlinedButton(
                onClick = {
                    val text = activeText?.value
                    if (!text.isNullOrBlank()) {
                        app.liteReaderOverlay.show(text, app.defaultSpeakOptions().languageTag)
                    }
                },
                enabled = !activeText?.value.isNullOrBlank(),
            ) { Text("Open Lite overlay") }
        }
        ReaderContent(
            viewModel = viewModel,
            uiState = uiState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
        ReaderControls(viewModel = viewModel, uiState = uiState)
    }
}
