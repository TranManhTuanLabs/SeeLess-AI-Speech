package com.seeless.ai.speech.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.seeless.ai.speech.BuildConfig
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.overlay.OverlayPermission
import com.seeless.ai.speech.providersandroid.AndroidTtsEngineDiscovery
import com.seeless.ai.speech.ui.read.ShareRow

/** App links / developer info / voluntary support — Home about section. */
object HomeAppInfo {
    const val APP_NAME = "SeeLess AI Speech"
    const val HEADLINE = "AI Text to Speech layer"
    const val HEADLINE_SUFFIX = "for Android."
    const val SUPPORT_LINE_1 = "Turn any text into voice."
    const val SUPPORT_LINE_2 = "Listen anywhere with Smart Bubble."
    /** @deprecated prefer structured headline fields */
    const val TAGLINE =
        "AI Text to Speech layer for Android.\n\nTurn any text into voice. Listen anywhere with Smart Bubble."
    const val DEVELOPER_NAME = "Trần Mạnh Tuấn"
    const val DEVELOPER_EMAIL = "tuanmanhtran.vn@gmail.com"
    const val GITHUB_URL = "https://github.com/TranManhTuanLabs/SeeLess-AI-Speech"
    const val GITHUB_ISSUES_URL = "https://github.com/TranManhTuanLabs/SeeLess-AI-Speech/issues"
    const val FACEBOOK_URL = "https://facebook.com"
    /** Placeholder until Play listing is live; Sharesheet uses this for "Share with friends". */
    const val PLAY_STORE_URL =
        "https://play.google.com/store/apps/details?id=com.seeless.ai.speech"
    const val PRIVACY_POLICY_URL = "" // set public HTTPS URL before Play release
    // Display version ("0.9.12 (Build 102)"): short version + CI build
    // number from BuildConfig (GITHUB_RUN_NUMBER on CI, "local" locally).
    val DISPLAY_VERSION: String
        get() = displayVersion(BuildConfig.SHORT_VERSION, BuildConfig.CI_BUILD_NUMBER)
    // Share text for About/Home (Mac About shares the tagline): the
    // structured headline fields, same words as TAGLINE.
    val SHARE_TAGLINE: String
        get() = "$HEADLINE $HEADLINE_SUFFIX\n\n$SUPPORT_LINE_1 $SUPPORT_LINE_2"

    const val BANK_NAME = "BIDV (Bank for Investment and Development of Vietnam)"
    const val BANK_ACCOUNT = "2600786466"
    const val BANK_HOLDER = "TRAN MANH TUAN"
    const val COFFEE_URL = ""
}

// "0.9.12 (Build 102)" — short version + CI build number.
internal fun displayVersion(shortVersion: String, buildNumber: String): String =
    "$shortVersion (Build $buildNumber)"

@Composable
fun HomeScreen(showTopTitle: Boolean = true) {
    val context = LocalContext.current
    val app = context.applicationContext as SeeLessApp
    val lifecycleOwner = LocalLifecycleOwner.current
    var canOverlay by remember { mutableStateOf(OverlayPermission.canDrawOverlays(context)) }
    // Package identity: com.google.android.tts — not localized display name.
    var hasGoogleTts by remember {
        mutableStateOf(AndroidTtsEngineDiscovery.isGoogleTtsInstalled(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canOverlay = OverlayPermission.canDrawOverlays(context)
                hasGoogleTts = AndroidTtsEngineDiscovery.isGoogleTtsInstalled(context)
                if (app.isPipelineActive()) {
                    app.smartBubbleController.refresh()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Primary product identity — compact header (no empty line after title)
        Text(
            text = HomeAppInfo.APP_NAME,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "AI Text to Speech layer for Android.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = HomeAppInfo.SUPPORT_LINE_1,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = HomeAppInfo.SUPPORT_LINE_2,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Attention permission panel — Light must match Dark fill + text
        // (tertiaryContainer #3E2F61 / onTertiaryContainer #EDE0FF). Force contentColor
        // so Card defaults cannot fall back to onSurface (dark text on purple in Light).
        // Enable permission button is locked: primary + onPrimary only.
        if (!canOverlay) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Enable Smart Bubble",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text = "Allow SeeLess AI Speech to display Smart Bubble over other apps so you can capture and speak from anywhere.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.90f),
                    )
                    Button(
                        onClick = {
                            context.startActivity(OverlayPermission.settingsIntent(context))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text("Enable permission")
                    }
                }
            }
        }

        // Conditional: Google TTS minimum runtime requirement (package identity).
        // Hidden when com.google.android.tts is installed — not based on label/locale.
        if (!hasGoogleTts) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Google Text-to-Speech Required",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text = "Install Google Text-to-Speech to enable speech playback in SeeLess AI Speech.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.90f),
                    )
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(
                                            "https://play.google.com/store/apps/details?id=${AndroidTtsEngineDiscovery.GOOGLE_TTS_PACKAGE}",
                                        ),
                                    ),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text("Install Google TTS")
                    }
                }
            }
        }

        // Border-only card — Quick Start (always expanded)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
                Text(
                    "Quick Start",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "1. Enable Smart Bubble overlay (if prompted).\n" +
                        "2. Install Google Text-to-Speech if needed.\n" +
                        "3. Copy text in any app.\n" +
                        "4. Tap Smart Bubble → Capture → Speak.\n" +
                        "5. Playback can continue while Bubble is docked.\n" +
                        "6. AI features are optional.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Privacy: clipboard is read only on explicit capture; no History library; AI keys stay on device prefs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
                // ActiveText status last — hierarchy: actions → Privacy → status
                val current = app.activeTextHolder.current
                Text(
                    text = if (current == null) {
                        "No ActiveText"
                    } else {
                        "ActiveText: ${current.value.take(100)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
        }

        // Expandable intro card (temporary VN content; not full localization)
        DiscoverSeeLessSection()

        // Clearance above floating bottom navigation
        // (Support section follows; final spacer after all Home content)

        // Border-only card (no surface fill) — Developer / Project
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
                Text(
                    text = "Developer / Project",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(HomeAppInfo.GITHUB_URL)),
                                )
                            }
                        },
                    ) { Text("GitHub") }
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(HomeAppInfo.FACEBOOK_URL)),
                                )
                            }
                        },
                    ) { Text("Facebook") }
                }
                // Same emphasis as Support card heading (titleMedium), name only.
                Text(
                    text = HomeAppInfo.DEVELOPER_NAME,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:${HomeAppInfo.DEVELOPER_EMAIL}")
                                },
                            )
                        }
                    },
                ) {
                    Icon(imageVector = Icons.Filled.Email, contentDescription = null)
                    Text(text = "  ${HomeAppInfo.DEVELOPER_EMAIL}")
                }
                Text(
                    text = "Version ${HomeAppInfo.DISPLAY_VERSION}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                // Share row (same component + icons as the celebration
                // screen): the tagline, no read stats here.
                ShareRow(text = HomeAppInfo.SHARE_TAGLINE)
        }

        SupportSection()
        // Safe space above floating bottom navigation
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun DiscoverSeeLessSection() {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (expanded) "Khám phá SeeLess ▲" else "Khám phá SeeLess ▼",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
        )
        if (expanded) {
            Text(
                text = "👀 Để mắt được nghỉ ngơi, hãy để SeeLess đọc cho bạn nghe",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Thay vì phải nhìn màn hình để đọc văn bản, SeeLess AI Speech giúp bạn nghe nội dung bằng giọng nói — giảm thời gian phải nhìn màn hình liên tục và cho đôi mắt được nghỉ ngơi nhiều hơn.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Gặp bất kỳ đoạn văn bản nào bạn muốn nghe:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "COPY TEXT → chạm Smart Bubble / Smart Sidebar → SPEAK",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Nhấn và giữ Smart Sidebar để mở Menu Tính năng mở rộng:\n" +
                    "Press and hold Smart Sidebar to open\n" +
                    "Expand Features Menu\n" +
                    "├── 🔊 Speak From Clipboard\n" +
                    "├── ⏹️ STOP\n" +
                    "├── 🔁 Replay\n" +
                    "├── 🌐 Translate + Speak\n" +
                    "├── ✨ Summarize + Speak\n" +
                    "├── 🚫 Hide sidebar\n" +
                    "└── 🫧 Open AI Speech 🍭",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Có 3 cách sử dụng:",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "1. Dùng trực tiếp\n" +
                    "COPY TEXT → chạm Smart Sidebar → SPEAK\n\n" +
                    "2. Chọn SeeLess từ Share\n" +
                    "COPY hoặc chọn TEXT → Share → SeeLess AI Speech\n\n" +
                    "3. Chọn “SeeLess AI Speech” từ menu văn bản\n" +
                    "Chọn TEXT → SeeLess AI Speech",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Chỉ cần chọn văn bản, SeeLess sẽ nói cho bạn nghe.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SupportSection() {
    val context = LocalContext.current
    // Border-only card (no surface fill) — Support
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "☕ Support SeeLess AI Speech",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "If SeeLess AI Speech is useful to you, you can support the project by buying me a coffee.\n\n" +
                "Nếu SeeLess hữu ích với bạn, bạn có thể ủng hộ dự án bằng một ly cà phê.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (HomeAppInfo.COFFEE_URL.isNotBlank()) {
            Button(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(HomeAppInfo.COFFEE_URL)),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("☕ Buy me a coffee")
            }
        }
        Text(
            text = "Bank Transfer",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = HomeAppInfo.BANK_NAME,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "Account: ${HomeAppInfo.BANK_ACCOUNT}",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Holder:",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Name only — same weight as "Support SeeLess AI Speech" heading.
        Text(
            text = HomeAppInfo.BANK_HOLDER,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("BIDV account", HomeAppInfo.BANK_ACCOUNT))
                    Toast.makeText(context, "Account number copied", Toast.LENGTH_SHORT).show()
                },
            ) { Text("Copy account number") }
            TextButton(
                onClick = {
                    Toast.makeText(context, "QR coming soon", Toast.LENGTH_SHORT).show()
                },
            ) { Text("Show QR") }
        }
        Text(
            text = "Thank you for using SeeLess AI Speech ❤️",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
