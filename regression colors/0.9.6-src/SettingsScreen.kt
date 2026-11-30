package com.seeless.ai.speech.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.ai.AiConfig
import com.seeless.ai.speech.ai.HttpOpenAiCompatibleAiProvider
import com.seeless.ai.speech.ai.PassthroughAiProvider
import com.seeless.ai.speech.overlay.OverlayPermission

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as SeeLessApp
    var canOverlay by remember { mutableStateOf(OverlayPermission.canDrawOverlays(context)) }
    var apiKey by remember { mutableStateOf(app.aiPreferences.load().apiKey) }
    var status by remember { mutableStateOf("") }
    val lifecycleOwner = LocalLifecycleOwner.current
    val active by app.masterActive.collectAsState()
    val tts by app.ttsSelection.collectAsState()
    var bubbleOn by remember { mutableStateOf(app.featurePreferences.smartBubbleEnabled) }
    var autoSpeak by remember { mutableStateOf(app.featurePreferences.autoSpeakEnabled) }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canOverlay = OverlayPermission.canDrawOverlays(context)
                if (app.isPipelineActive()) app.smartBubbleController.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)

        Text("SeeLess", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Active")
                Text(
                    "Master switch for the whole SeeLess pipeline",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(
                checked = active,
                onCheckedChange = { app.setMasterActive(it) },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Smart Bubble")
            Switch(
                checked = bubbleOn,
                onCheckedChange = {
                    bubbleOn = it
                    app.setSmartBubbleEnabled(it)
                },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Auto Speak")
            Switch(
                checked = autoSpeak,
                onCheckedChange = {
                    autoSpeak = it
                    app.setAutoSpeakEnabled(it)
                },
            )
        }

        Text("TTS Provider", style = MaterialTheme.typography.titleMedium)
        Text("Status: ${tts.statusMessage}", style = MaterialTheme.typography.bodySmall)
        Row(
            Modifier
                .fillMaxWidth()
                .selectable(selected = tts.modeAuto, onClick = { app.setTtsAuto() })
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = tts.modeAuto, onClick = { app.setTtsAuto() })
            Text("Auto (ranked usable engines)")
        }
        tts.engines.filter { it.discovered }.forEach { eng ->
            ProviderEngineRow(
                engLabel = eng.label,
                packageName = eng.packageName,
                detail = eng.detail,
                selected = !tts.modeAuto && tts.selectedPackage == eng.packageName,
                onSelect = { app.setTtsManual(eng.packageName) },
                actions = TtsProviderActions.actionsFor(context, eng.packageName),
            )
        }

        Text(
            "Voices and language packs are managed in each provider app.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Overlay: ${if (canOverlay) "granted" else "not granted"}")
        Button(
            onClick = { context.startActivity(OverlayPermission.settingsIntent(context)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Overlay permission") }

        Text("AI / API (optional)", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("API Key") },
            singleLine = true,
        )
        Button(
            onClick = {
                val cfg = AiConfig(apiKey = apiKey.trim())
                app.aiPreferences.save(cfg)
                val provider = if (cfg.apiKey.isNotBlank()) {
                    HttpOpenAiCompatibleAiProvider { app.aiPreferences.load() }
                } else PassthroughAiProvider()
                app.aiRepository.setProvider(provider)
                status = "Saved. Provider=${provider.displayName}"
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save AI settings") }
        if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodySmall)
        Button(
            onClick = {
                context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Accessibility settings") }
    }
}

@Composable
private fun ProviderEngineRow(
    engLabel: String,
    packageName: String,
    detail: String,
    selected: Boolean,
    onSelect: () -> Unit,
    actions: List<TtsProviderAction>,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(selected = selected, onClick = onSelect),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = onSelect)
            Column(modifier = Modifier.weight(1f)) {
                Text(engLabel, style = MaterialTheme.typography.bodyLarge)
                Text(
                    packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (actions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                actions.forEach { action ->
                    TextButton(
                        onClick = { runCatching { context.startActivity(action.intent) } },
                    ) { Text(action.label) }
                }
            }
        }
    }
}
