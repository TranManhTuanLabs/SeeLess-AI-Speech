package com.seeless.ai.speech.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun PlanScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) { Text("←") }
                Text(
                    text = "Choose your plan",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.padding(horizontal = 28.dp))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Intro block — no extra blank after first sentence (tight spacing)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Pay once and keep your plan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Core clipboard reading always stays free.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Current plan: Free",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Lifetime plans are available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Colors from docs-full-update-FullSource-2 PlanScreen tokens:
            // Free ref (selected+filled): border=primary@0.75, fill=primaryContainer@0.45
            // Plus ref (popular): border=primary, fill=primary@0.10
            // Pro ref: outlineVariant / transparent
            // Hierarchy: Free neutral; Plus gets Free-ref colors; Pro gets Plus-ref colors (distinct).
            PlanCard(
                title = "Free",
                subtitle = "Free forever",
                popular = false,
                style = PlanCardStyle.Neutral,
                bullets = listOf(
                    "Core clipboard reading and adaptive reader",
                    "Voice, speed, pitch and volume controls",
                    "Basic smart sidebar design",
                ),
                button = null,
            )

            PlanCard(
                title = "Plus",
                subtitle = "One-time purchase",
                popular = true,
                style = PlanCardStyle.StrongHighlight,
                bullets = listOf(
                    "Everything in Free, plus:",
                    "Auto switch voice in same provider",
                    "Dual language recognition",
                    "Smart bubble customization (color, animation, smooth interaction)",
                ),
                button = "Buy lifetime Plus · 49.000 VND",
            )

            PlanCard(
                title = "Pro",
                subtitle = "One-time purchase",
                popular = false,
                style = PlanCardStyle.SoftHighlight,
                bullets = listOf(
                    "Everything in Plus, plus:",
                    "Floating playback controls",
                    "Seek · Play · Pause",
                    "Speed control 1× / 1.2× / 1.5× / 2×",
                    "Custom online cloud voice with API",
                ),
                button = "Buy lifetime Pro · 99.000 VND",
            )

            OutlinedButton(
                onClick = { },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Restore purchases")
            }

            Text(
                text = "Google Play handles purchases.\nPending payments do not unlock plans until Play confirms them.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            // Extra bottom space above system navigation bar
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Plan card border/fill styles — token values match
 * docs-full-update-FullSource-2 PlanScreen.kt (selected/filled/popular branches).
 */
private enum class PlanCardStyle {
    /** Pro-ref / neutral: outlineVariant border, transparent fill. */
    Neutral,
    /** Plus-ref (popular): primary border, primary@0.10 fill. */
    SoftHighlight,
    /** Free-ref (selected+filled): primary@0.75 border, primaryContainer@0.45 fill. */
    StrongHighlight,
}

@Composable
private fun PlanCard(
    title: String,
    subtitle: String,
    popular: Boolean,
    style: PlanCardStyle,
    bullets: List<String>,
    button: String?,
) {
    val shape = RoundedCornerShape(16.dp)
    val scheme = MaterialTheme.colorScheme
    // Exact alpha pairings from FullSource-2 reference PlanCard.
    val borderColor = when (style) {
        PlanCardStyle.StrongHighlight -> scheme.primary.copy(alpha = 0.75f)
        PlanCardStyle.SoftHighlight -> scheme.primary
        PlanCardStyle.Neutral -> scheme.outlineVariant
    }
    val container = when (style) {
        PlanCardStyle.StrongHighlight -> scheme.primaryContainer.copy(alpha = 0.45f)
        PlanCardStyle.SoftHighlight -> scheme.primary.copy(alpha = 0.10f)
        PlanCardStyle.Neutral -> Color.Transparent
    }
    val borderWidth = when (style) {
        PlanCardStyle.Neutral -> 1.dp
        else -> 2.dp
    }
    val elevated = style != PlanCardStyle.Neutral
    Surface(
        shape = shape,
        color = container,
        tonalElevation = if (elevated) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(width = borderWidth, color = borderColor, shape = shape),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (popular) {
                val pill = RoundedCornerShape(50)
                Box(
                    modifier = Modifier
                        .clip(pill)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(1.dp, MaterialTheme.colorScheme.primary, pill)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "POPULAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            bullets.forEach { line ->
                Text(
                    text = if (line.endsWith(":")) line else "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (button != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(button)
                }
            }
        }
    }
}
