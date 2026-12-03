package com.seeless.ai.speech.ui.read

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seeless.ai.speech.reader.SharePlatform
import com.seeless.ai.speech.reader.completionText
import com.seeless.ai.speech.reader.shareText
import com.seeless.ai.speech.reader.shareUrl
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Hand-drawn confetti burst (Canvas, no dependency): one 3 s upward
// burst, like a birthday party popper — gold stars, streamers,
// circles and rectangles, rotating, falling with gravity, fading out.
// (Mac recipe: stars ~15%, streamers ~18%.)
@Composable
fun CelebrationAnimation(modifier: Modifier = Modifier) {
    val particles = remember { generateConfetti() }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(BURST_MS, easing = LinearEasing))
    }
    Canvas(modifier = modifier) {
        val time = progress.value * BURST_MS / 1000f
        particles.forEach { drawConfetti(it, time, size) }
    }
}

// One burst lasts ~3 s; the Lite panel exits after 6 s, so the share
// row stays tappable after the burst ends.
private const val BURST_MS = 3000
private const val PARTICLE_COUNT = 110

// Gravity pulls the burst back down (fraction of height / s^2).
private const val GRAVITY = 0.9f

private enum class ConfettiShape { STAR, STREAMER, CIRCLE, RECT }

private data class ConfettiParticle(
    val x0: Float, // start x, fraction of width
    val y0: Float, // start y, fraction of height (1 = bottom edge)
    val vx: Float, // horizontal drift, fraction of width / second
    val vy: Float, // initial upward speed, fraction of height / second
    val size: Float, // size, fraction of min(width, height)
    val angle: Float, // initial rotation, degrees
    val spin: Float, // rotation speed, degrees / second
    val color: Color,
    val shape: ConfettiShape,
    val delay: Float, // stagger, seconds
    val life: Float, // visible lifetime, seconds
)

private val GOLD = Color(0xFFFFD54F)

// Turmeric fill for the congratulations line (both surfaces) + white
// text (Manh 2026-12-03): the dark pill + yellow text was hard to tell
// from the reader text behind the confetti; the share row needs the
// line to stand out while the user finds Share.
private val TURMERIC = Color(0xFFD97706)

private val CONFETTI_COLORS = listOf(
    Color(0xFFE53935),
    Color(0xFF1E88E5),
    Color(0xFF43A047),
    Color(0xFFEC407A),
    Color(0xFF8E24AA),
    Color(0xFFFB8C00),
    Color(0xFF00ACC1),
    GOLD,
)

// One fixed seed: the same designed burst every time.
private fun generateConfetti(): List<ConfettiParticle> {
    val random = Random(20261203)
    return List(PARTICLE_COUNT) {
        val roll = random.nextFloat()
        val shape = when {
            roll < 0.15f -> ConfettiShape.STAR
            roll < 0.33f -> ConfettiShape.STREAMER
            roll < 0.66f -> ConfettiShape.CIRCLE
            else -> ConfettiShape.RECT
        }
        ConfettiParticle(
            x0 = 0.08f + random.nextFloat() * 0.84f,
            y0 = 1.02f,
            vx = (random.nextFloat() - 0.5f) * 0.12f,
            vy = 0.9f + random.nextFloat() * 0.6f,
            size = 0.012f + random.nextFloat() * 0.016f,
            angle = random.nextFloat() * 360f,
            spin = (random.nextFloat() - 0.5f) * 540f,
            color = if (shape == ConfettiShape.STAR) GOLD else CONFETTI_COLORS.random(random),
            shape = shape,
            // delay + life never exceeds the 3 s burst, so nothing
            // is left frozen mid-air when the animation ends.
            delay = random.nextFloat() * 0.3f,
            life = 2.0f + random.nextFloat() * 0.7f,
        )
    }
}

// One particle at `time` seconds into the burst; skipped before its
// stagger delay, after its life, or once it has fallen off-screen.
private fun DrawScope.drawConfetti(p: ConfettiParticle, time: Float, canvasSize: Size) {
    val age = time - p.delay
    if (age < 0f || age >= p.life) return
    // Fade out over the last half-second of life.
    val alpha = ((p.life - age) / 0.5f).coerceIn(0f, 1f)
    val x = (p.x0 + p.vx * age) * canvasSize.width
    val y = (p.y0 - p.vy * age + 0.5f * GRAVITY * age * age) * canvasSize.height
    if (y > canvasSize.height + 40f) return
    val s = p.size * minOf(canvasSize.width, canvasSize.height)
    val color = p.color.copy(alpha = alpha)
    val angle = p.angle + p.spin * age
    when (p.shape) {
        ConfettiShape.CIRCLE -> drawCircle(color, radius = s / 2f, center = Offset(x, y))
        ConfettiShape.RECT -> rotate(angle, Offset(x, y)) {
            drawRect(color, topLeft = Offset(x - s / 2f, y - s * 0.35f), size = Size(s, s * 0.7f))
        }
        ConfettiShape.STREAMER -> {
            // Flutter: the ribbon wobbles as it falls.
            rotate(angle + sin(age * 10f) * 25f, Offset(x, y)) {
                drawRect(color, topLeft = Offset(x - s * 0.2f, y - s), size = Size(s * 0.4f, s * 2f))
            }
        }
        ConfettiShape.STAR -> drawPath(starPath(Offset(x, y), s / 2f, angle), color)
    }
}

// 5-point star centred on `center`, rotated by `angleDeg`.
private fun starPath(center: Offset, outer: Float, angleDeg: Float): Path {
    val path = Path()
    val inner = outer * 0.45f
    val base = Math.toRadians(angleDeg.toDouble()) - Math.PI / 2
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val a = base + i * Math.PI / 5
        val px = center.x + (r * cos(a)).toFloat()
        val py = center.y + (r * sin(a)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    return path
}

// Lite finished read: congratulations + confetti + share row, filling
// the panel (the panel exits ~6 s later, the bubble stays).
@Composable
fun CelebrationOverlay(
    wordCount: Int,
    elapsedSeconds: Long,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        CelebrationAnimation(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Turmeric pill + white text: the congratulations line
            // must stand out from the reader text behind the confetti.
            Box(
                modifier = Modifier
                    .background(TURMERIC, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = completionText(wordCount, elapsedSeconds),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
            ShareRow(text = shareText(wordCount, elapsedSeconds))
        }
    }
}

// Congratulations line + share row, directly above the controls
// (no progress bar on Android — the old Mac §14.5 phrase was wrong).
@Composable
fun CompletionBlock(
    wordCount: Int,
    elapsedSeconds: Long,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Turmeric highlight + white text, same pill as Lite (Manh
        // 2026-12-03, to try on device): the plain onSurface line
        // blended into the reader text.
        Box(
            modifier = Modifier
                .background(TURMERIC, RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = completionText(wordCount, elapsedSeconds),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
        ShareRow(text = shareText(wordCount, elapsedSeconds))
    }
}

// Six share icons (Mac share row): each opens its share URL; Mail
// opens the mail app. The link shared is always the SeeLess repo.
// The caller supplies the text: read stats on the celebration screen,
// the tagline in About/Home (no stats there).
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareRow(
    text: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        SharePlatform.entries.forEach { platform ->
            IconButton(
                onClick = { openUrl(context, shareUrl(platform, text)) },
                modifier = Modifier.semantics {
                    contentDescription = "Share on ${platform.displayName}"
                },
            ) {
                ShareIcon(platform)
            }
        }
    }
}

// One share icon's design (Mac ShareRowView.shareIcon, hand-drawn — SF
// Symbols has no brand icons): a bold letter in a 28dp colored circle.
// Pure (theme colors passed in) so the mapping is unit-testable; the
// adaptive Threads/X/Mail colors come from the theme at the call site.
internal data class ShareIconSpec(
    val letter: String?, // null = Mail envelope icon
    val letterSizeSp: Float, // letter font size (Mail: envelope size)
    val circleColor: Color,
    val letterColor: Color,
)

// Brand colors (Mac ShareRowView.shareIcon RGB floats → hex).
private val FACEBOOK_BLUE = Color(0xFF1778F2) // (0.09, 0.47, 0.95)
private val REDDIT_ORANGE = Color(0xFFFF4500) // (1.0, 0.27, 0.0)
private val LINKEDIN_BLUE = Color(0xFF0A66C2) // (0.04, 0.4, 0.76)

internal fun shareIconSpec(
    platform: SharePlatform,
    onSurface: Color,
    surface: Color,
    onSurfaceVariant: Color,
): ShareIconSpec = when (platform) {
    // Facebook: bold white "f" on blue.
    SharePlatform.Facebook -> ShareIconSpec("f", 15f, FACEBOOK_BLUE, Color.White)
    // Threads: bold "@" — adaptive (Mac: circle = text, letter = page).
    SharePlatform.Threads -> ShareIconSpec("@", 15f, onSurface, surface)
    // X: bold "X", smaller — adaptive like Threads.
    SharePlatform.X -> ShareIconSpec("X", 13f, onSurface, surface)
    // Reddit: bold white "R" on orange.
    SharePlatform.Reddit -> ShareIconSpec("R", 15f, REDDIT_ORANGE, Color.White)
    // LinkedIn: bold white "in", smaller, on blue.
    SharePlatform.LinkedIn -> ShareIconSpec("in", 11f, LINKEDIN_BLUE, Color.White)
    // Mail: no letter on Mac either — the envelope glyph on a faint circle.
    SharePlatform.Mail -> ShareIconSpec(
        null, 13f, onSurfaceVariant.copy(alpha = 0.2f), onSurface,
    )
}

// One share icon (Mac design): a bold letter in a 28dp circle, or the
// Mail envelope. Adaptive colors follow the theme (Threads/X invert with
// the scheme, like Mac).
@Composable
private fun ShareIcon(platform: SharePlatform) {
    val scheme = MaterialTheme.colorScheme
    val spec = shareIconSpec(
        platform, scheme.onSurface, scheme.surface, scheme.onSurfaceVariant,
    )
    Box(
        modifier = Modifier
            .size(28.dp)
            .background(spec.circleColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (spec.letter != null) {
            Text(
                text = spec.letter,
                color = spec.letterColor,
                fontSize = spec.letterSizeSp.sp,
                fontWeight = FontWeight.Bold,
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Email,
                contentDescription = null,
                tint = spec.letterColor,
                modifier = Modifier.size(spec.letterSizeSp.dp),
            )
        }
    }
}
