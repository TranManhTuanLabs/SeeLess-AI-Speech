package com.seeless.ai.speech.ui.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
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
    val viewModel = remember { ReaderViewModel(scope, speaker, app.readerSettingsStore) }
    val uiState by viewModel.uiState.collectAsState()
    val activeText by app.activeTextHolder.changes.collectAsState()
    var loaded by remember { mutableStateOf(false) }
    // Speed slider replaces the control row while open (item 7b).
    var showSpeedSlider by remember { mutableStateOf(false) }
    // Same shared settings panel as Lite (item 14).
    var showSettings by remember { mutableStateOf(false) }

    // One voice: stop Speak playback when the reader starts speaking.
    LaunchedEffect(viewModel) {
        viewModel.speechStarting.collect { app.playbackController.stop() }
    }
    // One voice, other direction: Speak pauses this reader (registered
    // with the app; cleared when the tab leaves composition).
    DisposableEffect(viewModel) {
        app.fullReaderPause = { viewModel.pause() }
        onDispose { app.fullReaderPause = null }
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
        // Topbar: title (when shown) + reload + open Lite + settings gear.
        // The icon row is always shown: the tab hides only the headline.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showTopTitle) {
                Text(
                    "Read Full",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            } else {
                // Active text lives in the top row (1 line): saves a row.
                Text(
                    text = activeText?.value ?: "(none)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            IconButton(
                onClick = {
                    val text = activeText?.value
                    if (!text.isNullOrBlank()) {
                        viewModel.loadText(text, app.defaultSpeakOptions().languageTag)
                        loaded = true
                    }
                },
                enabled = !activeText?.value.isNullOrBlank(),
            ) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "Reload active text",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(
                onClick = {
                    val text = activeText?.value
                    if (!text.isNullOrBlank()) {
                        app.liteReaderOverlay.show(text, app.defaultSpeakOptions().languageTag)
                    }
                },
                enabled = !activeText?.value.isNullOrBlank(),
            ) {
                Icon(
                    Icons.Filled.OpenInNew,
                    contentDescription = "Open Lite overlay",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = { showSettings = !showSettings }) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = "Reading settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        if (showSettings) {
            ReaderSettingsPanel(
                viewModel = viewModel,
                uiState = uiState,
                onBack = { showSettings = false },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            ReaderContent(
                viewModel = viewModel,
                uiState = uiState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                onCentreTap = { showSpeedSlider = false },
            )
            ReaderControls(
                viewModel = viewModel,
                uiState = uiState,
                showSpeedSlider = showSpeedSlider,
                onShowSpeedSliderChange = { showSpeedSlider = it },
            )
        }
    }
}
