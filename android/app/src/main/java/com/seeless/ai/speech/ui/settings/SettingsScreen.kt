package com.seeless.ai.speech.ui.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SliderDefaults
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Slider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.seeless.ai.speech.BuildConfig
import com.seeless.ai.speech.AppFeaturePreferences
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.entitlement.EntitlementPlan
import com.seeless.ai.speech.overlay.OverlayPermission
import com.seeless.ai.speech.ui.home.HomeAppInfo
import com.seeless.ai.speech.ui.read.ShareRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(showTopTitle: Boolean = true) {
    val context = LocalContext.current
    val app = context.applicationContext as SeeLessApp
    val prefs = app.featurePreferences
    val lifecycleOwner = LocalLifecycleOwner.current
    val active by app.masterActive.collectAsState()
    var canOverlay by remember { mutableStateOf(OverlayPermission.canDrawOverlays(context)) }
    var bubbleOn by remember { mutableStateOf(app.featurePreferences.smartBubbleEnabled) }
    var autoSpeak by remember { mutableStateOf(app.featurePreferences.autoSpeakEnabled) }
    var bubbleMode by remember { mutableStateOf(app.featurePreferences.bubbleMode) }
    var themeMode by remember { mutableStateOf(app.featurePreferences.themeMode) }
    var bsPreset by remember { mutableStateOf(app.featurePreferences.bubbleSidebarPreset) }
    var bsOpacity by remember { mutableFloatStateOf(app.featurePreferences.bubbleSidebarOpacity) }
    var bsAuto by remember { mutableStateOf(app.featurePreferences.bubbleSidebarAutoRotate) }
    var bsInterval by remember { mutableStateOf(app.featurePreferences.bubbleSidebarRotateIntervalMs) }
    var devPaidOn by remember { mutableStateOf(app.featurePreferences.devPaidFeaturesEnabled) }
    var devPlan by remember { mutableStateOf(app.featurePreferences.devTestPlan) }
    var appLanguage by remember { mutableStateOf(app.featurePreferences.appLanguage) }
    var onlineExpanded by remember { mutableStateOf(false) }
    var privacyExpanded by remember { mutableStateOf(false) }
    var aboutExpanded by remember { mutableStateOf(false) }
    var customBgExpanded by remember { mutableStateOf(false) }
    var gcloudKey by remember { mutableStateOf(app.featurePreferences.googleCloudTtsApiKey) }
    var showKey by remember { mutableStateOf(false) }
    var keyStatus by remember { mutableStateOf(if (gcloudKey.isBlank()) "No API key entered yet." else "API key saved on device.") }
    var langExpanded by remember { mutableStateOf(false) }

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

    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (showTopTitle) {
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Core toggles
        SettingsCard {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Active",
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "Master switch for SeeLess pipeline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = active, onCheckedChange = { app.setMasterActive(it) })
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("Smart Bubble", color = MaterialTheme.colorScheme.onSurface)
                Switch(checked = bubbleOn, onCheckedChange = {
                    bubbleOn = it
                    app.setSmartBubbleEnabled(it)
                })
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("Auto Speak", color = MaterialTheme.colorScheme.onSurface)
                Switch(checked = autoSpeak, onCheckedChange = {
                    autoSpeak = it
                    app.setAutoSpeakEnabled(it)
                })
            }
            // Smart Bubble tap mode: Speak (listen) or Fast Read (read aloud + show).
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("Use Bubble For", color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppFeaturePreferences.MODE_SPEAK to "Speak",
                        AppFeaturePreferences.MODE_FAST_READ to "Fast Read",
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = bubbleMode == mode,
                            onClick = {
                                bubbleMode = mode
                                app.featurePreferences.bubbleMode = mode
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
            if (!canOverlay) {
                Button(
                    onClick = { context.startActivity(OverlayPermission.settingsIntent(context)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Enable overlay permission") }
            }
        }

        // App language + Theme (one card)
        SettingsCard {
            Text(
                "App language",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val labels = listOf(
                AppFeaturePreferences.LANG_SYSTEM to "System default",
                AppFeaturePreferences.LANG_EN to "English",
                AppFeaturePreferences.LANG_VI to "Tiếng Việt",
            )
            ExposedDropdownMenuBox(expanded = langExpanded, onExpandedChange = { langExpanded = it }) {
                OutlinedTextField(
                    value = labels.firstOrNull { it.first == appLanguage }?.second ?: "System default",
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = langExpanded) },
                )
                ExposedDropdownMenu(expanded = langExpanded, onDismissRequest = { langExpanded = false }) {
                    labels.forEach { (code, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                appLanguage = code
                                app.featurePreferences.appLanguage = code
                                langExpanded = false
                                Toast.makeText(context, "Language preference saved", Toast.LENGTH_SHORT).show()
                            },
                        )
                    }
                }
            }
            Text(
                "Theme",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    AppFeaturePreferences.THEME_SYSTEM to "System",
                    AppFeaturePreferences.THEME_LIGHT to "Light",
                    AppFeaturePreferences.THEME_DARK to "Dark",
                    AppFeaturePreferences.THEME_PURE_DARK to "PureDark",
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = {
                            themeMode = mode
                            app.setThemeMode(mode)
                        },
                        label = { Text(label) },
                    )
                }
            }
        }

        // Bubble & Sidebar shared appearance
        SettingsCard {
            Text(
                "Bubble & Sidebar",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "Choose the color and transparency used by Smart Bubble and Smart Sidebar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Display order: Blue | Purple | Pearl | Dark (Milk renamed → Dark)
                val bubbleSidebarPresets: List<Pair<String, String>> = listOf(
                    AppFeaturePreferences.PRESET_BLUE to "Blue",
                    AppFeaturePreferences.PRESET_PURPLE to "Purple",
                    AppFeaturePreferences.PRESET_PEARL to "Pearl",
                    AppFeaturePreferences.PRESET_DARK to "Dark",
                )
                bubbleSidebarPresets.forEach { (key, label) ->
                    val selected = bsPreset == key ||
                        (key == AppFeaturePreferences.PRESET_DARK &&
                            bsPreset == AppFeaturePreferences.PRESET_MILK)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            bsPreset = key
                            prefs.bubbleSidebarPreset = key
                            app.notifyBubbleSidebarAppearanceChanged()
                        },
                        label = { Text(label) },
                    )
                }
            }
            Text(
                "Opacity",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Slider(
                value = bsOpacity,
                onValueChange = { bsOpacity = it },
                valueRange = 0.2f..1.0f,
                onValueChangeFinished = {
                    prefs.bubbleSidebarOpacity = bsOpacity
                    app.notifyBubbleSidebarAppearanceChanged()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    activeTickColor = androidx.compose.ui.graphics.Color.Transparent,
                    inactiveTickColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
                thumb = {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                    )
                },
            )
            Text(
                "${(bsOpacity * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Automatically change color",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "Cycles Blue → Purple → Pearl → Dark",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = bsAuto,
                    onCheckedChange = {
                        bsAuto = it
                        prefs.bubbleSidebarAutoRotate = it
                        app.notifyBubbleSidebarAppearanceChanged()
                    },
                )
            }
            if (bsAuto) {
                // Tight spacing under the switch — avoid large empty gap inside the card.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "Change every",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val intervals = listOf(
                            60_000L to "1 min",
                            120_000L to "2 min",
                            300_000L to "5 min",
                            600_000L to "10 min",
                        )
                        intervals.forEach { (ms, label) ->
                            FilterChip(
                                selected = bsInterval == ms,
                                onClick = {
                                    bsInterval = ms
                                    prefs.bubbleSidebarRotateIntervalMs = ms
                                    app.notifyBubbleSidebarAppearanceChanged()
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        }


        // Online voices expandable
        SettingsCard {
            TextButton(onClick = { onlineExpanded = !onlineExpanded }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (onlineExpanded) "▼ Online voices" else "▶ Online voices",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (onlineExpanded) {
                Text(
                    "Use an online voice when connected",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = gcloudKey,
                    onValueChange = { gcloudKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Google Cloud TTS API key") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null,
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Button(
                    onClick = {
                        app.featurePreferences.googleCloudTtsApiKey = gcloudKey.trim()
                        keyStatus = if (gcloudKey.isBlank()) {
                            "No API key entered yet."
                        } else {
                            "Key saved on device. Cloud TTS not wired in this build — on-device voices remain default."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Test API key") }
                Text(
                    keyStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Requires your own API key from Google Cloud Console with Text-to-Speech API enabled.\n" +
                        "When enabled, copied text may be sent to Google for speech processing.\n" +
                        "If cloud fails or offline: fallback automatically to on-device voices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Developer / Testing — DEV builds only (hidden in release via BuildConfig.DEBUG)
        // Order: Developer → Privacy → About & Support
        if (BuildConfig.DEBUG) {
            SettingsCard {
                Text(
                    "Developer / Testing",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "DEV only — simulates paid entitlement. Not Google Play Billing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Paid features (test)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "OFF = always Free for gates",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = devPaidOn,
                        onCheckedChange = {
                            devPaidOn = it
                            prefs.devPaidFeaturesEnabled = it
                        },
                    )
                }
                if (devPaidOn) {
                    Text(
                        "Test plan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val plans: List<Pair<String, String>> = listOf(
                            AppFeaturePreferences.PLAN_FREE to "Free",
                            AppFeaturePreferences.PLAN_PLUS to "Plus",
                            AppFeaturePreferences.PLAN_PRO to "Pro",
                        )
                        plans.forEach { (key, label) ->
                            FilterChip(
                                selected = devPlan == key,
                                onClick = {
                                    devPlan = key
                                    prefs.devTestPlan = key
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                    val resolved = when {
                        !devPaidOn -> "FREE (dev off)"
                        devPlan == AppFeaturePreferences.PLAN_PLUS -> "PLUS"
                        devPlan == AppFeaturePreferences.PLAN_PRO -> "PRO"
                        else -> "FREE"
                    }
                    Text(
                        "Resolved entitlement: $resolved · source=dev_test",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                // Dark Theme: Custom Background — expand/collapse UI only (not ON/OFF setting)
                Text(
                    if (customBgExpanded) {
                        "Dark Theme: Custom Background ▲"
                    } else {
                        "Dark Theme: Custom Background ▼"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { customBgExpanded = !customBgExpanded },
                )
                if (customBgExpanded) {
                    Text(
                        "Set Dark theme first.\n" +
                            "Choose a custom Dark theme page background only (#RRGGBB).\n" +
                            "Surfaces, cards, text, purple accents, and selected states stay unchanged.\n" +
                            "Does not affect Light or Pure Dark.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    var customBgDraft by remember {
                        mutableStateOf(prefs.customDarkBackgroundHex.ifBlank { "#252628" })
                    }
                    var customBgError by remember { mutableStateOf<String?>(null) }
                    val activeCustom = prefs.customDarkBackgroundHex
                    if (activeCustom.isNotBlank()) {
                        Text(
                            "Active override: $activeCustom",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    OutlinedTextField(
                        value = customBgDraft,
                        onValueChange = {
                            customBgDraft = it
                            customBgError = null
                        },
                        label = { Text("Background color") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        isError = customBgError != null,
                        supportingText = customBgError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val normalized = customBgDraft.trim().let {
                                    if (it.startsWith("#")) it else "#$it"
                                }
                                val ok = com.seeless.ai.speech.ui.theme.parseRgbHex(normalized) != null
                                if (!ok) {
                                    customBgError = "Use #RRGGBB (6 hex digits)"
                                } else {
                                    customBgError = null
                                    customBgDraft = normalized.uppercase()
                                    app.setCustomDarkBackgroundHex(normalized.uppercase())
                                }
                            },
                        ) {
                            Text("Apply")
                        }
                        TextButton(
                            onClick = {
                                customBgError = null
                                customBgDraft = "#252628"
                                app.setCustomDarkBackgroundHex("")
                            },
                        ) {
                            Text("Reset to Dark default")
                        }
                    }
                }
            }
        }

        // Privacy — expandable (same pattern as Home Discover SeeLess)
        SettingsCard {
            Text(
                if (privacyExpanded) "Privacy ▲" else "Privacy ▼",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { privacyExpanded = !privacyExpanded },
            )
            if (privacyExpanded) {
                Text(
                    "Clipboard to Speech never monitors the clipboard continuously.\n\n" +
                        "Reading history is off by default.\n\n" +
                        "Words explicitly saved for study, example sentences, and enabled history remain inside a private on-device database.\n\n" +
                        "Sensitive-looking codes and credentials are never stored.\n\n" +
                        "Speech processing happens on-device unless cloud voices are enabled.\n\n" +
                        "Private mode blocks new history and vocabulary saves.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // About & support — expandable (same pattern as Home Discover SeeLess)
        SettingsCard {
            Text(
                if (aboutExpanded) "About & support ▲" else "About & support ▼",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { aboutExpanded = !aboutExpanded },
            )
            if (aboutExpanded) {
                AboutRow("⭐ Rate this app", "Open Play Store listing when available") {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(HomeAppInfo.PLAY_STORE_URL)),
                        )
                    }.onFailure {
                        Toast.makeText(context, "Play Store listing coming soon", Toast.LENGTH_SHORT).show()
                    }
                }
                AboutRow("👥 Share with friends", "Share SeeLess AI Speech with others") {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Try SeeLess AI Speech — turn any text into voice.\n${HomeAppInfo.PLAY_STORE_URL}",
                        )
                    }
                    context.startActivity(Intent.createChooser(send, "Share with friends"))
                }
                AboutRow("💬 Send feedback", "Suggestions, ideas, or general feedback") {
                    context.startActivity(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${HomeAppInfo.DEVELOPER_EMAIL}")).apply {
                            putExtra(Intent.EXTRA_SUBJECT, "SeeLess feedback")
                        },
                    )
                }
                AboutRow("🐞 Report a problem", "User support for app problems") {
                    context.startActivity(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${HomeAppInfo.DEVELOPER_EMAIL}")).apply {
                            putExtra(Intent.EXTRA_SUBJECT, "SeeLess problem report")
                        },
                    )
                }
                AboutRow("🛠 Report an issue", "GitHub developer issue tracker") {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(HomeAppInfo.GITHUB_ISSUES_URL)),
                        )
                    }
                }
                AboutRow("🔒 Privacy Policy", null) {
                    val url = HomeAppInfo.PRIVACY_POLICY_URL
                    if (url.isNotBlank()) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } else {
                        Toast.makeText(context, "Privacy policy page coming soon", Toast.LENGTH_SHORT).show()
                    }
                }
                Text(
                    "Version ${HomeAppInfo.DISPLAY_VERSION}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Share row (same component + icons as the celebration
                // screen): the tagline, no read stats here.
                ShareRow(text = HomeAppInfo.SHARE_TAGLINE)
            }
        }

        Text(
            "TTS providers are managed in the Voices tab.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Clearance above floating bottom navigation
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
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
private fun AboutRow(label: String, subtitle: String? = null, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                label,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
