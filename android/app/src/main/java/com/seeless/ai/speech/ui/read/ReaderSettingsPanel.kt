package com.seeless.ai.speech.ui.read

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.seeless.ai.speech.AppFeaturePreferences
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.reader.ReaderStyle
import com.seeless.ai.speech.reader.ReaderUiState
import com.seeless.ai.speech.reader.ReaderViewModel
import kotlin.math.abs

// Context size options, as a percent of the focus font size (Mac
// RSVPView.swift: the top bar's "Context size" picker, default 40%).
internal val CONTEXT_SIZE_OPTIONS = listOf(25, 30, 35, 40, 50, 60, 75, 100)

// Index of the option nearest to a ratio (a stored ratio from an older
// build snaps to the closest Mac option).
internal fun contextSizeOptionIndex(ratio: Float): Int {
    val percent = ratio * 100f
    return CONTEXT_SIZE_OPTIONS.indices.minByOrNull {
        abs(CONTEXT_SIZE_OPTIONS[it] - percent)
    } ?: 3
}

// Reader settings (shared by Lite panel + Read tab): speed, font size,
// chunk size, style, sound, around-text. Shown instead of the reader —
// never alongside it. One component, one settings set; the two surfaces
// only lay it out differently if needed. The dictionary-links section
// is Full-only (showDictionaryLinkCustomization): Lite's Settings
// hides it — the panel is too small for a link list.
@Composable
fun ReaderSettingsPanel(
    viewModel: ReaderViewModel,
    uiState: ReaderUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showDictionaryLinkCustomization: Boolean = false,
) {
    var sliderWpm by remember { mutableStateOf(uiState.wpm.toFloat()) }
    var sliderFont by remember { mutableStateOf(uiState.fontSizeSp) }
    var sliderContext by remember {
        mutableStateOf(contextSizeOptionIndex(uiState.contextSizeRatio).toFloat())
    }
    var sliderChunk by remember { mutableStateOf(uiState.chunkSize.toFloat()) }
    // Dictionary open mode (persisted SharedPreferences, not the
    // in-memory reader store): Custom Tab now, WebView in commit 2.
    val app = LocalContext.current.applicationContext as SeeLessApp
    var dictMode by remember { mutableStateOf(app.featurePreferences.dictionaryOpenMode) }
    val setDictMode: (String) -> Unit = { mode ->
        app.featurePreferences.dictionaryOpenMode = mode
        dictMode = mode
    }
    // Dictionary links customization (Full only): the effective list,
    // kept in state so add/delete/reset refresh the list at once;
    // every change writes through to preferences.
    var dictLinks by remember {
        mutableStateOf(effectiveDictionaryLinks(app.featurePreferences.dictionaryLinksOverride))
    }
    var newLinkName by remember { mutableStateOf("") }
    var newLinkTemplate by remember { mutableStateOf("") }
    var addLinkError by remember { mutableStateOf<String?>(null) }
    // Card collapsed by default (Manh 2026-12-04): the open list +
    // add form took the whole Settings; tap the header to expand.
    var dictLinksExpanded by remember { mutableStateOf(false) }
    val saveDictLinks: (List<DictionaryLink>) -> Unit = { updated ->
        app.featurePreferences.dictionaryLinksOverride = encodeDictionaryLinks(updated)
        dictLinks = updated
    }
    val deleteDictLink: (Int) -> Unit = { index ->
        if (index in dictLinks.indices) {
            saveDictLinks(dictLinks.filterIndexed { i, _ -> i != index })
        }
    }
    val addDictLink: () -> Unit = {
        val name = newLinkName.trim()
        val template = newLinkTemplate.trim()
        addLinkError = when {
            name.isBlank() -> "Enter a name for the link."
            name.contains('|') || name.contains('\n') || name.contains('\r') ->
                "The name cannot contain | or a line break."
            !isValidCustomDictionaryLink(name, template) ->
                "Enter a link with {word} or {text} (http or https)."
            else -> null
        }
        if (addLinkError == null) {
            saveDictLinks(dictLinks + DictionaryLink(name, template))
            newLinkName = ""
            newLinkTemplate = ""
        }
    }
    val resetDictLinks: () -> Unit = {
        app.featurePreferences.resetDictionaryLinks()
        dictLinks = DictionaryLink.defaults
    }
    LaunchedEffect(uiState.wpm) { sliderWpm = uiState.wpm.toFloat() }
    LaunchedEffect(uiState.fontSizeSp) { sliderFont = uiState.fontSizeSp }
    LaunchedEffect(uiState.contextSizeRatio) {
        sliderContext = contextSizeOptionIndex(uiState.contextSizeRatio).toFloat()
    }
    LaunchedEffect(uiState.chunkSize) { sliderChunk = uiState.chunkSize.toFloat() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Header: the whole row is the back button (icon + title).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = "Back to reading" },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Plain icon (no IconButton): the row itself is the tap target.
            // Explicit tint: the Read tab has no Surface ancestor.
            Icon(
                Icons.Filled.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Reading settings",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
        // Speed slider.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Speed",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 8.dp),
            )
            Slider(
                value = sliderWpm,
                onValueChange = { sliderWpm = it },
                valueRange = 50f..2000f,
                onValueChangeFinished = { viewModel.setWpm(sliderWpm.toInt()) },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${sliderWpm.toInt()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        // Focus font size slider.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Focus font size",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 8.dp),
            )
            Slider(
                value = sliderFont,
                onValueChange = { sliderFont = it },
                valueRange = 14f..72f,
                onValueChangeFinished = { viewModel.setFontSizeSp(sliderFont) },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${sliderFont.toInt()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        // Context size slider (around-text size as % of the focus size).
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Context size",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 8.dp),
            )
            Slider(
                value = sliderContext,
                onValueChange = { sliderContext = it },
                valueRange = 0f..CONTEXT_SIZE_OPTIONS.lastIndex.toFloat(),
                steps = CONTEXT_SIZE_OPTIONS.size - 2,
                onValueChangeFinished = {
                    viewModel.setContextSizeRatio(
                        CONTEXT_SIZE_OPTIONS[sliderContext.toInt()] / 100f,
                    )
                },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${CONTEXT_SIZE_OPTIONS[sliderContext.toInt()]}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        // Chunk size slider (words per RSVP slide).
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Words per slide",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 8.dp),
            )
            Slider(
                value = sliderChunk,
                onValueChange = { sliderChunk = it },
                valueRange = 1f..6f,
                steps = 4,
                onValueChangeFinished = { viewModel.setChunkSize(sliderChunk.toInt()) },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${sliderChunk.toInt()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        // Style (all four): Focus 1 / Focus 2 / Basic 1 / Basic 2.
        Text(
            text = "Reading style",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReaderStyle.entries.take(2).forEach { style ->
                FilterChip(
                    selected = uiState.style == style,
                    onClick = { viewModel.setStyle(style) },
                    label = { Text(style.displayName) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReaderStyle.entries.drop(2).forEach { style ->
                FilterChip(
                    selected = uiState.style == style,
                    onClick = { viewModel.setStyle(style) },
                    label = { Text(style.displayName) },
                )
            }
        }
        // Sound switch.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Sound",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = uiState.speechEnabled,
                onCheckedChange = { viewModel.setSpeechEnabled(it) },
            )
        }
        // Around-text switch: pause view shows the words around the slide.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Show surrounding text",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = uiState.showContext,
                onCheckedChange = { viewModel.setShowContext(it) },
            )
        }
        // Dictionary open mode: Custom Tab now; choosing WebView falls
        // back to the browser until commit 2 wires the embedded screen.
        Text(
            text = "Mở từ điển bằng",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = dictMode == AppFeaturePreferences.DICT_CUSTOM_TAB,
                onClick = { setDictMode(AppFeaturePreferences.DICT_CUSTOM_TAB) },
                label = { Text("Custom Tab") },
            )
            FilterChip(
                selected = dictMode == AppFeaturePreferences.DICT_WEBVIEW,
                onClick = { setDictMode(AppFeaturePreferences.DICT_WEBVIEW) },
                label = { Text("WebView") },
            )
        }
        // Dictionary links (Full only): delete any link, add custom
        // ones, reset to the 5 defaults. No editing — a wrong link is
        // deleted and re-added (Manh: people learning another language
        // remove the English links they do not use).
        if (showDictionaryLinkCustomization) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    // Card header: tap to expand / collapse the list.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) {
                                dictLinksExpanded = !dictLinksExpanded
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Dictionary links (${dictLinks.size})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            if (dictLinksExpanded) Icons.Filled.ExpandLess
                            else Icons.Filled.ExpandMore,
                            contentDescription = if (dictLinksExpanded) "Collapse" else "Expand",
                        )
                    }
                    if (dictLinksExpanded) {
                        dictLinks.forEachIndexed { index, link ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Icon + name, same style as the dictionary row.
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    DictionaryLinkIcon(link)
                                    Text(
                                        text = link.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                IconButton(onClick = { deleteDictLink(index) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete ${link.name}",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                        // Add a custom link: name + URL template with
                        // {word} / {text}. Each field has a description
                        // below it (Mac-style): a placeholder alone does
                        // not explain what to type.
                        OutlinedTextField(
                            value = newLinkName,
                            onValueChange = { newLinkName = it; addLinkError = null },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "The name shown on the dictionary row.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        OutlinedTextField(
                            value = newLinkTemplate,
                            onValueChange = { newLinkTemplate = it; addLinkError = null },
                            label = { Text("Link (URL with {word} or {text})") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "Use {word} for the selected word, {text} for the whole selection. Only http(s) addresses work.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        if (addLinkError != null) {
                            Text(
                                text = addLinkError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(onClick = addDictLink) {
                                Text("Add link")
                            }
                            TextButton(onClick = resetDictLinks) {
                                Text("Reset to defaults")
                            }
                        }
                    }
                }
            }
        }
    }
}
