package com.seeless.ai.speech.ui.lite

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.seeless.ai.speech.reader.ReaderStyle
import com.seeless.ai.speech.reader.ReaderUiState
import com.seeless.ai.speech.reader.ReaderViewModel
import com.seeless.ai.speech.ui.read.ReaderContent
import com.seeless.ai.speech.ui.read.ReaderControls

// Lite reader panel: floating panel over other apps (topbar + content +
// bottom bar). The panel chrome lives here; content + controls are shared
// with the full Read tab (ui.read.ReaderContent / ReaderControls).
// Dragging moves only via the topbar; X stops reading + exits.
// Gear opens a settings-only panel: the reader hides entirely (not
// interactable) while settings show. No translate panel yet — translate is
// a placeholder with no backend; the two-shell panel (translate left,
// read right) comes later.
@Composable
fun LiteReaderPanel(
    viewModel: ReaderViewModel,
    onClose: () -> Unit,
    onTopBarDrag: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    var showSettings by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 16.dp,
    ) {
        Column(Modifier.fillMaxSize()) {
            // Drag handle (the only way to move the panel).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                )
            }
            // Topbar: title + position + settings + X (top-right stops + exits).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onTopBarDrag(dragAmount)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Fast Read",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = uiState.positionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(onClick = { showSettings = !showSettings }) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings")
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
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
                )
                ReaderControls(viewModel = viewModel, uiState = uiState)
            }
        }
    }
}

// Reader settings (Lite only): speed, font size, chunk size, style, sound,
// around-text. Shown instead of the reader — never alongside it.
@Composable
private fun ReaderSettingsPanel(
    viewModel: ReaderViewModel,
    uiState: ReaderUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sliderWpm by remember { mutableStateOf(uiState.wpm.toFloat()) }
    var sliderFont by remember { mutableStateOf(uiState.fontSizeSp) }
    var sliderChunk by remember { mutableStateOf(uiState.chunkSize.toFloat()) }
    LaunchedEffect(uiState.wpm) { sliderWpm = uiState.wpm.toFloat() }
    LaunchedEffect(uiState.fontSizeSp) { sliderFont = uiState.fontSizeSp }
    LaunchedEffect(uiState.chunkSize) { sliderChunk = uiState.chunkSize.toFloat() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Header: back to reading.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back to reading")
            }
            Text(
                text = "Cài đặt đọc",
                style = MaterialTheme.typography.titleMedium,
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
                text = "${uiState.wpm}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        // Font size slider.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Cỡ chữ",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(end = 8.dp),
            )
            Slider(
                value = sliderFont,
                onValueChange = { sliderFont = it },
                valueRange = 14f..48f,
                onValueChangeFinished = { viewModel.setFontSizeSp(sliderFont) },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${uiState.fontSizeSp.toInt()}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        // Chunk size slider (words per RSVP slide).
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Từ mỗi lần",
                style = MaterialTheme.typography.bodySmall,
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
                text = "${uiState.chunkSize}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        // Style chip (RSVP Focus / Basic).
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Kiểu đọc",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = uiState.style == ReaderStyle.Focus,
                onClick = {
                    viewModel.setStyle(
                        if (uiState.style == ReaderStyle.Focus) ReaderStyle.Basic
                        else ReaderStyle.Focus,
                    )
                },
                label = {
                    Text(if (uiState.style == ReaderStyle.Focus) "RSVP" else "Basic")
                },
            )
        }
        // Sound switch.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Âm thanh",
                style = MaterialTheme.typography.bodySmall,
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
                text = "Hiện text xung quanh",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = uiState.showContext,
                onCheckedChange = { viewModel.setShowContext(it) },
            )
        }
    }
}
