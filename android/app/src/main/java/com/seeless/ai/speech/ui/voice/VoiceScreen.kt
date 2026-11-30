package com.seeless.ai.speech.ui.voice

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.seeless.ai.speech.providersandroid.AndroidTtsEngineDiscovery
import androidx.compose.ui.unit.dp
import com.seeless.ai.speech.AppFeaturePreferences
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.providersapi.SpeakOptions
import com.seeless.ai.speech.providersapi.VoiceInfo
import com.seeless.ai.speech.ui.settings.TtsProviderAction
import com.seeless.ai.speech.ui.settings.TtsProviderActions
import kotlinx.coroutines.launch

private const val DEFAULT_VOICE_LABEL = "Default (Auto-pick best)"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceScreen(showTopTitle: Boolean = true) {
    val context = LocalContext.current
    val app = context.applicationContext as SeeLessApp
    val selection by app.ttsSelection.collectAsState()
    val active by app.masterActive.collectAsState()
    val scope = rememberCoroutineScope()
    val prefs = app.featurePreferences

    var speakLang by remember { mutableStateOf(prefs.speakingLanguage) }
    var rate by remember { mutableFloatStateOf(prefs.speechRate) }
    var pitch by remember { mutableFloatStateOf(prefs.speechPitch) }
    var volume by remember { mutableFloatStateOf(prefs.speechVolume) }
    var voiceVi by remember { mutableStateOf(prefs.voiceViName) }
    var voiceEn by remember { mutableStateOf(prefs.voiceEnName) }
    var experiment by remember { mutableStateOf(prefs.voiceExperimentEnabled) }
    var voices by remember { mutableStateOf<List<VoiceInfo>>(emptyList()) }
    var sampleStatus by remember { mutableStateOf("") }
    var voiceMenuViExpanded by remember { mutableStateOf(false) }
    var voiceMenuEnExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(selection.selectedPackage, selection.readyState, experiment) {
        voiceVi = prefs.voiceViName
        voiceEn = prefs.voiceEnName
        if (experiment) {
            // suspend API — only valid inside LaunchedEffect / coroutine
            voices = runCatching { app.listBoundVoices() }.getOrDefault(emptyList())
        } else {
            voices = emptyList()
        }
    }

    val viVoices = remember(voices) {
        voices.filter { it.languageTag.lowercase().startsWith("vi") }
    }
    val enVoices = remember(voices) {
        voices.filter { it.languageTag.lowercase().startsWith("en") }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (showTopTitle) {
            Text(
                "Voices",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            "Engine: ${selection.readyState} · Active: ${if (active) "ON" else "OFF"}",
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            selection.statusMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Card 1: Language & Voice
        BorderCard {
            Text(
                "Language & Voice",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "Speaking language",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "Auto-detect is best-effort (research pending for mixed-language segments).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    AppFeaturePreferences.SPEAK_LANG_AUTO to "Auto-detect",
                    AppFeaturePreferences.SPEAK_LANG_VI to "Tiếng Việt",
                    AppFeaturePreferences.SPEAK_LANG_EN to "English",
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = speakLang == code,
                        onClick = {
                            speakLang = code
                            prefs.speakingLanguage = code
                        },
                        label = {
                            Text(
                                label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        // Default Material FilterChip colors (same semantic source as Settings).
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Experiment",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "Manual voice picker (advanced). Provider voice IDs may change across updates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = experiment,
                    onCheckedChange = { on ->
                        experiment = on
                        // Preference setter clears VI/EN/name/lang when OFF
                        prefs.voiceExperimentEnabled = on
                        if (!on) {
                            // Defensive: local state + provider must match cleared prefs
                            voiceVi = null
                            voiceEn = null
                            voices = emptyList()
                            voiceMenuViExpanded = false
                            voiceMenuEnExpanded = false
                            sampleStatus = ""
                            prefs.clearSelectedVoices()
                            app.applyPreferredVoiceToProvider()
                        }
                        // ON: LaunchedEffect(experiment) reloads bound voices in a coroutine
                    },
                )
            }

            if (experiment) {
                Text(
                    "Voice (Vietnamese)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                VoiceLangRow(
                    expanded = voiceMenuViExpanded,
                    onExpandedChange = { voiceMenuViExpanded = it },
                    selectedLabel = voiceVi?.takeIf { it.isNotBlank() } ?: DEFAULT_VOICE_LABEL,
                    options = viVoices,
                    onDefault = {
                        applyVoiceSelection(
                            speakLang = AppFeaturePreferences.SPEAK_LANG_VI,
                            voiceName = null,
                            prefs = prefs,
                            app = app,
                            setVi = { voiceVi = it },
                            setEn = { voiceEn = it },
                        )
                        voiceMenuViExpanded = false
                    },
                    onPick = { name ->
                        applyVoiceSelection(
                            speakLang = AppFeaturePreferences.SPEAK_LANG_VI,
                            voiceName = name,
                            prefs = prefs,
                            app = app,
                            setVi = { voiceVi = it },
                            setEn = { voiceEn = it },
                        )
                        voiceMenuViExpanded = false
                    },
                    onSample = {
                        scope.launch {
                            sampleStatus = sampleVoice(
                                app,
                                "Xin chào, đây là giọng mẫu.",
                                "vi",
                                voiceVi,
                                rate,
                                pitch,
                            )
                        }
                    },
                )
                if (viVoices.isEmpty()) {
                    Text(
                        "No Vietnamese voices listed — Default still available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    "Voice (English)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                VoiceLangRow(
                    expanded = voiceMenuEnExpanded,
                    onExpandedChange = { voiceMenuEnExpanded = it },
                    selectedLabel = voiceEn?.takeIf { it.isNotBlank() } ?: DEFAULT_VOICE_LABEL,
                    options = enVoices,
                    onDefault = {
                        applyVoiceSelection(
                            speakLang = AppFeaturePreferences.SPEAK_LANG_EN,
                            voiceName = null,
                            prefs = prefs,
                            app = app,
                            setVi = { voiceVi = it },
                            setEn = { voiceEn = it },
                        )
                        voiceMenuEnExpanded = false
                    },
                    onPick = { name ->
                        applyVoiceSelection(
                            speakLang = AppFeaturePreferences.SPEAK_LANG_EN,
                            voiceName = name,
                            prefs = prefs,
                            app = app,
                            setVi = { voiceVi = it },
                            setEn = { voiceEn = it },
                        )
                        voiceMenuEnExpanded = false
                    },
                    onSample = {
                        scope.launch {
                            sampleStatus = sampleVoice(
                                app,
                                "Hello, this is a sample English voice.",
                                "en",
                                voiceEn,
                                rate,
                                pitch,
                            )
                        }
                    },
                )
                if (enVoices.isEmpty()) {
                    Text(
                        "No English voices listed — Default still available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (sampleStatus.isNotEmpty()) {
                    Text(
                        sampleStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    "Voice: Default (Auto-pick best) for Vietnamese and English.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Card 2: Audio (rate + fine-tuning)
        BorderCard {
            Text(
                "Audio",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "Speech rate · ${"%.1f".format(rate)}x",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(0.8f, 1.0f, 1.2f, 1.5f, 2.0f).forEach { v ->
                    FilterChip(
                        selected = kotlin.math.abs(rate - v) < 0.05f,
                        onClick = {
                            rate = v
                            prefs.speechRate = v
                        },
                        label = {
                            Text(
                                "${v}x",
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        // Default Material FilterChip colors (same semantic source as Settings).
                    )
                }
            }
            CompactSlider(
                value = rate,
                onValueChange = { rate = it },
                onValueChangeFinished = { prefs.speechRate = rate },
                valueRange = 0.5f..2.0f,
            )

            Text(
                "Audio fine-tuning",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Voice pitch",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "${"%.1f".format(pitch)}x",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            CompactSlider(
                value = pitch,
                onValueChange = { pitch = it },
                onValueChangeFinished = { prefs.speechPitch = pitch },
                valueRange = 0.5f..2.5f,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Speaking volume",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "${(volume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            CompactSlider(
                value = volume,
                onValueChange = { volume = it },
                onValueChangeFinished = { prefs.speechVolume = volume },
                valueRange = 0.01f..1.0f,
            )
            Text(
                "Volume is preference-only. Android TTS has no independent setVolume; system media volume applies.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = {
                        prefs.restoreAudioDefaults()
                        rate = 1.0f
                        pitch = 1.0f
                        volume = 1.0f
                        // keep experiment gate; only clear voices if experiment off already cleared
                        if (!experiment) {
                            voiceVi = null
                            voiceEn = null
                        } else {
                            voiceVi = null
                            voiceEn = null
                            prefs.clearSelectedVoices()
                        }
                        speakLang = AppFeaturePreferences.SPEAK_LANG_AUTO
                        sampleStatus = "Audio defaults restored"
                    },
                ) { Text("Restore audio default") }
            }
        }

        HorizontalDivider()

        // TTS Provider card — selected + Auto; expandable full list + download help
        var providersExpanded by remember { mutableStateOf(false) }
        var downloadEnginesExpanded by remember { mutableStateOf(false) }
        val discovered = selection.engines.filter { it.discovered }
        // Prefer Google / RANKING order first (same preference as Auto)
        val rankedProviders = remember(discovered) {
            val rank = listOf(
                "com.google.android.tts",
                "dev.ahmedmohamed.hayaitts",
                "com.k2fsa.sherpa.onnx.tts.engine",
            )
            discovered.sortedWith(
                compareBy<SeeLessApp.EngineUiRow> { eng ->
                    val i = rank.indexOf(eng.packageName)
                    if (i >= 0) i else rank.size
                }.thenBy { it.label.lowercase() },
            )
        }
        val selectedEngine = rankedProviders.firstOrNull {
            !selection.modeAuto && it.packageName == selection.selectedPackage
        } ?: rankedProviders.firstOrNull {
            selection.modeAuto && it.packageName == selection.selectedPackage
        }

        BorderCard {
            Text(
                "TTS Provider",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = selection.modeAuto, onClick = { app.setTtsAuto() })
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selection.modeAuto, onClick = { app.setTtsAuto() })
                Text(
                    "Auto (ranked usable engines)",
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            // Presentation only: reflect Auto resolver / selected engine label (not a second registry).
            if (selectedEngine != null) {
                val engineTitle = selectedEngine.label.ifBlank {
                    selectedEngine.packageName.substringAfterLast('.').ifBlank { selectedEngine.packageName }
                }
                Text(
                    "Current Engine: $engineTitle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 40.dp, bottom = 4.dp),
                )
                if (!selection.modeAuto) {
                    ProviderCard(
                        engLabel = selectedEngine.label,
                        packageName = selectedEngine.packageName,
                        detail = selectedEngine.detail,
                        selected = true,
                        onSelect = { app.setTtsManual(selectedEngine.packageName) },
                        actions = TtsProviderActions.actionsFor(context, selectedEngine.packageName),
                    )
                }
            } else {
                Text(
                    "Current Engine: None usable",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 40.dp, bottom = 4.dp),
                )
            }
            TextButton(
                onClick = { providersExpanded = !providersExpanded },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (providersExpanded) {
                        "▼ All available TTS providers"
                    } else {
                        "▶ All available TTS providers"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start,
                )
            }
            if (providersExpanded) {
                rankedProviders.forEach { eng ->
                    ProviderCard(
                        engLabel = eng.label,
                        packageName = eng.packageName,
                        detail = eng.detail,
                        selected = !selection.modeAuto && selection.selectedPackage == eng.packageName,
                        onSelect = { app.setTtsManual(eng.packageName) },
                        actions = TtsProviderActions.actionsFor(context, eng.packageName),
                    )
                }
            }
            // Download help surface only — does not change provider selection architecture.
            TextButton(
                onClick = { downloadEnginesExpanded = !downloadEnginesExpanded },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (downloadEnginesExpanded) {
                        "▼ Download Text-To-Speech Provider"
                    } else {
                        "▶ Download Text-To-Speech Provider"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start,
                )
            }
            if (downloadEnginesExpanded) {
                TtsEngineDownloadLinks.entries.forEach { entry ->
                    // Display name: PackageManager label when installed; fallback title otherwise.
                    val displayTitle = if (entry.packageName != null) {
                        AndroidTtsEngineDiscovery.applicationLabel(
                            context,
                            entry.packageName,
                            entry.title,
                        ).let { resolved ->
                            if (entry.recommended && !resolved.contains("Recommended", ignoreCase = true)) {
                                "$resolved (Recommended)"
                            } else {
                                resolved
                            }
                        }
                    } else {
                        entry.title
                    }
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(entry.url)),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                displayTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                entry.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        // Safe space above floating bottom navigation
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * Official external TTS engine download links shown in Voices → TTS Provider.
 * Help surface only — not a second provider registry.
 * [packageName] when set: UI title resolved via PackageManager (localized).
 */
private data class TtsEngineDownloadEntry(
    val title: String,
    val subtitle: String,
    val url: String,
    val packageName: String? = null,
    val recommended: Boolean = false,
)

private object TtsEngineDownloadLinks {
    val entries: List<TtsEngineDownloadEntry> = listOf(
        TtsEngineDownloadEntry(
            title = "Speech Recognition and Synthesis from Google",
            subtitle = "Play Store",
            url = "https://play.google.com/store/apps/details?id=${AndroidTtsEngineDiscovery.GOOGLE_TTS_PACKAGE}",
            packageName = AndroidTtsEngineDiscovery.GOOGLE_TTS_PACKAGE,
            recommended = true,
        ),
        TtsEngineDownloadEntry(
            title = "HayaiTTS",
            subtitle = "GitHub",
            url = "https://github.com/HayaiApp/HayaiTTS",
            packageName = "dev.ahmedmohamed.hayaitts",
        ),
        TtsEngineDownloadEntry(
            title = "NekoSpeak",
            subtitle = "GitHub",
            url = "https://github.com/siva-sub/nekospeak",
        ),
        TtsEngineDownloadEntry(
            title = "Next-gen Kaldi: TTS",
            subtitle = "GitHub",
            url = "https://github.com/jing332/SherpaOnnxTtsEngineAndroid",
        ),
        TtsEngineDownloadEntry(
            title = "sherpa-onnx",
            subtitle = "GitHub · Dev only · self-build APK",
            url = "https://github.com/k2-fsa/sherpa-onnx",
        ),
    )
}

private fun applyVoiceSelection(
    speakLang: String,
    voiceName: String?,
    prefs: AppFeaturePreferences,
    app: SeeLessApp,
    setVi: (String?) -> Unit,
    setEn: (String?) -> Unit,
) {
    when (speakLang) {
        AppFeaturePreferences.SPEAK_LANG_EN -> {
            setEn(voiceName)
            prefs.voiceEnName = voiceName
            if (voiceName != null) app.setSelectedVoiceName(voiceName, "en")
            else {
                prefs.selectedVoiceName = null
                app.applyPreferredVoiceToProvider()
            }
        }
        AppFeaturePreferences.SPEAK_LANG_VI -> {
            setVi(voiceName)
            prefs.voiceViName = voiceName
            if (voiceName != null) app.setSelectedVoiceName(voiceName, "vi")
            else {
                prefs.selectedVoiceName = null
                app.applyPreferredVoiceToProvider()
            }
        }
        else -> {
            if (voiceName != null) app.setSelectedVoiceName(voiceName, null)
            else {
                prefs.clearSelectedVoices()
                app.applyPreferredVoiceToProvider()
                setVi(null)
                setEn(null)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceLangRow(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    selectedLabel: String,
    options: List<VoiceInfo>,
    onDefault: () -> Unit,
    onPick: (String) -> Unit,
    onSample: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = onExpandedChange,
            modifier = Modifier.weight(1f),
        ) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth(),
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                },
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) },
            ) {
                DropdownMenuItem(
                    text = { Text(DEFAULT_VOICE_LABEL) },
                    onClick = onDefault,
                )
                options.take(40).forEach { v ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                v.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        onClick = { onPick(v.name) },
                    )
                }
            }
        }
        IconButton(onClick = onSample) {
            Icon(Icons.Filled.PlayArrow, contentDescription = "Play sample")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
) {
    // Bead thumb: solid circle, no white halo / elevation plate
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            disabledThumbColor = MaterialTheme.colorScheme.primary,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
        ),
        thumb = {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        },
    )
}

@Composable
private fun BorderCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = { content() },
    )
}

@Composable
private fun ProviderCard(
    engLabel: String,
    packageName: String,
    detail: String,
    selected: Boolean,
    onSelect: () -> Unit,
    actions: List<TtsProviderAction>,
) {
    val context = LocalContext.current
    val statusLabel = when {
        detail.contains("ready", ignoreCase = true) || detail.contains("available", ignoreCase = true) ->
            "Available"
        detail.contains("unavailable", ignoreCase = true) -> "Unavailable"
        else -> detail.take(40).ifBlank { "Discovered" }
    }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(selected = selected, onClick = onSelect),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = onSelect)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "$engLabel ($statusLabel)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        actions.forEach { action ->
            val subtitle = when (action.id) {
                "manage_voices" -> "Configure language packs and voices"
                "open_app" -> "Open provider application"
                "app_info" -> "Android application settings"
                else -> null
            }
            TextButton(
                onClick = { runCatching { context.startActivity(action.intent) } },
                modifier = Modifier.fillMaxWidth().padding(start = 40.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "▶ ${action.label}",
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private suspend fun sampleVoice(
    app: SeeLessApp,
    sample: String,
    lang: String,
    voiceName: String?,
    rate: Float,
    pitch: Float,
): String {
    if (!app.isTtsReady()) return "TTS not ready"
    val opts = SpeakOptions(
        speechRate = rate,
        pitch = pitch,
        voiceId = voiceName,
        languageTag = lang,
    )
    return when (val r = app.playbackController.play(sample, opts)) {
        is com.seeless.ai.speech.core.DomainResult.Ok -> "Playing sample…"
        is com.seeless.ai.speech.core.DomainResult.Err -> r.error.message
    }
}

/* Voices FilterChips use default Material3 colors — same semantic roles as Settings. */
