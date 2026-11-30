package com.seeless.ai.speech.ui.voice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.seeless.ai.speech.SeeLessApp

/** Diagnostics for current TTS binding. Selection lives in Settings. */
@Composable
fun VoiceScreen() {
    val app = LocalContext.current.applicationContext as SeeLessApp
    val selection by app.ttsSelection.collectAsState()
    val active by app.masterActive.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Voice engine", style = MaterialTheme.typography.headlineSmall)
        Text("SeeLess Active: ${if (active) "ON" else "OFF"}")
        Text("Mode: ${if (selection.modeAuto) "Auto" else "Manual"}")
        Text("Current: ${selection.selectedLabel ?: "—"}")
        Text("Package: ${selection.selectedPackage ?: "—"}")
        Text("State: ${selection.readyState}")
        Text(selection.statusMessage, style = MaterialTheme.typography.bodySmall)
        Text("Discovered engines", style = MaterialTheme.typography.titleSmall)
        selection.engines.filter { it.discovered }.forEach { row ->
            Text("${row.label} — ${row.detail}")
            Text(row.packageName, style = MaterialTheme.typography.bodySmall)
        }
        Text(
            "Change provider in Settings → TTS Provider.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
