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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.unit.dp
import com.seeless.ai.speech.reader.ReaderUiState
import com.seeless.ai.speech.reader.ReaderViewModel
import com.seeless.ai.speech.ui.read.CelebrationOverlay
import com.seeless.ai.speech.ui.read.DictionaryLinksRow
import com.seeless.ai.speech.ui.read.ReaderContent
import com.seeless.ai.speech.ui.read.ReaderControls
import com.seeless.ai.speech.ui.read.ReaderSelectionMenuHost
import com.seeless.ai.speech.ui.read.ReaderSettingsPanel
import com.seeless.ai.speech.ui.read.ReaderTextToolbar
import kotlinx.coroutines.delay

// Lite reader panel: floating panel over other apps (topbar + content +
// bottom bar). The panel chrome lives here; content, controls and the
// settings panel are shared with the full Read tab (ui.read). Dragging
// moves only via the topbar; X stops reading + exits. Gear opens the
// shared settings panel: the reader hides entirely (not interactable)
// while settings show. No translate panel yet — translate is a
// placeholder with no backend; the two-shell panel (translate left,
// read right) comes later.
@Composable
fun LiteReaderPanel(
    viewModel: ReaderViewModel,
    onClose: () -> Unit,
    onTopBarDrag: (Offset) -> Unit,
    onOpenMainApp: () -> Unit,
    textToolbar: ReaderTextToolbar,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    var showSettings by remember { mutableStateOf(false) }
    // Speed slider replaces the control row while open (item 7b).
    var showSpeedSlider by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 16.dp,
    ) {
        Column(Modifier.fillMaxSize()) {
            // Drag handle (the only way to move the panel).
            // Slim top chrome (Manh 2026-12-04): topbar 60 -> 56dp —
            // handle top 4 -> 2dp, title row vertical padding 2 -> 1dp.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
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
            // Topbar: title + position + open app + settings + X (top-right stops + exits).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onTopBarDrag(dragAmount)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Read Lite",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = uiState.positionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Shortcut to the main app (left of Settings): open it, then close Lite.
                IconButton(onClick = { onOpenMainApp(); onClose() }) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = "Open main app")
                }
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
                    // Lite hides the dictionary-links section: the panel
                    // is too small for a link list (Full only).
                    showDictionaryLinkCustomization = false,
                )
            } else {
                // Selection menu (custom toolbar): the overlay window has
                // no DecorView, so the system menu never appears here.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    CompositionLocalProvider(LocalTextToolbar provides textToolbar) {
                        ReaderContent(
                            viewModel = viewModel,
                            uiState = uiState,
                            modifier = Modifier.fillMaxSize(),
                            onCentreTap = { showSpeedSlider = false },
                            isSelectionMenuShowing = { textToolbar.menuState != null },
                        )
                    }
                    ReaderSelectionMenuHost(toolbar = textToolbar)
                    // Finished read: congratulations + confetti + share
                    // row, then exit after ~6 s (raised from 5 s);
                    // the bubble stays.
                    val elapsedSeconds = uiState.elapsedSeconds
                    if (uiState.isFinished && elapsedSeconds != null) {
                        CelebrationOverlay(
                            wordCount = uiState.totalWords,
                            elapsedSeconds = elapsedSeconds,
                            modifier = Modifier.fillMaxSize(),
                        )
                        LaunchedEffect(Unit) {
                            delay(6000)
                            onClose()
                        }
                    }
                }
                // Bottom bar: the dictionary row lives with the controls,
                // never up in the reading area.
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Dictionary links: show for the selected word (hidden
                    // while the celebration shows, so the two never overlap).
                    val lookupText = textToolbar.lookupText()
                    if (lookupText != null && !uiState.isFinished) {
                        DictionaryLinksRow(lookupText = lookupText)
                    }
                    ReaderControls(
                        viewModel = viewModel,
                        uiState = uiState,
                        showSpeedSlider = showSpeedSlider,
                        onShowSpeedSliderChange = { showSpeedSlider = it },
                    )
                }
            }
        }
    }
}
