package com.seeless.ai.speech.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.overlay.OverlayPermission

/** App links / developer info / voluntary support — Home about section. */
object HomeAppInfo {
    const val APP_NAME = "SeeLess AI Speech"
    const val TAGLINE = "AI Text to Speech layer\nListen anywhere with Smart Bubble"
    const val DEVELOPER_NAME = "Trần Mạnh Tuấn"
    const val DEVELOPER_EMAIL = "tuantran93hb@gmail.com"
    const val GITHUB_URL = "https://github.com/boykensoidong/SeeLess-AI-Speech"
    const val FACEBOOK_URL = "https://facebook.com"
    const val VERSION_NAME = "0.9.6"

    const val BANK_NAME = "BIDV (Bank for Investment and Development of Vietnam)"
    const val BANK_ACCOUNT = "2600786466"
    const val BANK_HOLDER = "Tran Manh Tuan"
    /** Optional external coffee link; empty = hide primary CTA until configured. */
    const val COFFEE_URL = ""
}

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as SeeLessApp
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(HomeAppInfo.APP_NAME, style = MaterialTheme.typography.headlineSmall)
        Text("Onboarding", style = MaterialTheme.typography.titleMedium)
        Text(
            "1. Grant overlay permission for Smart Bubble.\n" +
                "2. Copy text in any app.\n" +
                "3. Capture → Bubble → Speak.\n" +
                "4. Playback continues if Bubble is hidden.\n" +
                "5. AI features are optional.",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (!OverlayPermission.canDrawOverlays(context)) {
            Button(
                onClick = { context.startActivity(OverlayPermission.settingsIntent(context)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Grant overlay permission")
            }
        }
        val current = app.activeTextHolder.current
        Text(
            text = if (current == null) {
                "No ActiveText"
            } else {
                "ActiveText: ${current.value.take(100)}"
            },
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            text = "Privacy: clipboard is read only on explicit capture; no History library; AI keys stay on device prefs.",
            style = MaterialTheme.typography.bodySmall,
        )

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))

        // About
        Text(
            text = HomeAppInfo.APP_NAME,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = HomeAppInfo.TAGLINE,
            style = MaterialTheme.typography.bodyMedium,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            ) {
                Text("GitHub")
            }
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(HomeAppInfo.FACEBOOK_URL)),
                        )
                    }
                },
            ) {
                Text("Facebook")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Người phát triển ứng dụng",
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = HomeAppInfo.DEVELOPER_NAME,
            style = MaterialTheme.typography.bodyLarge,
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
            Icon(
                imageVector = Icons.Filled.Email,
                contentDescription = null,
            )
            Text(text = "  ${HomeAppInfo.DEVELOPER_EMAIL}")
        }

        Text(
            text = "Version ${HomeAppInfo.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Voluntary support — bottom of Home, not a primary tab
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(12.dp))
        SupportSection()
    }
}

@Composable
private fun SupportSection() {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "☕ Support SeeLess AI Speech",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            textAlign = TextAlign.Center,
        )
        Text(
            text = HomeAppInfo.BANK_NAME,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "Account: ${HomeAppInfo.BANK_ACCOUNT}",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "Holder: ${HomeAppInfo.BANK_HOLDER}",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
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
            ) {
                Text("Copy account number")
            }
            // QR deferred until asset is available
            TextButton(
                onClick = {
                    Toast.makeText(context, "QR coming soon", Toast.LENGTH_SHORT).show()
                },
            ) {
                Text("Show QR")
            }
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
