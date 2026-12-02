package com.seeless.ai.speech.ui.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.seeless.ai.speech.R
import com.seeless.ai.speech.reader.SharePlatform
import com.seeless.ai.speech.reader.completionText
import com.seeless.ai.speech.reader.shareText
import com.seeless.ai.speech.reader.shareUrl

// Birthday party-popper confetti (Lottie, 1 play) over the finished read.
// The file is "Free confetti on transparent background" (Sportbank
// Design, LottieFiles, Lottie Simple License) — see FAST_READ.md.
@Composable
fun CelebrationAnimation(modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.confetti),
    )
    // Defaults play once (iterations = 1) and stop on the last frame.
    LottieAnimation(composition, modifier = modifier)
}

// Lite finished read: congratulations + confetti filling the panel
// (no share row); the panel exits ~3 s later, the bubble stays.
@Composable
fun CelebrationOverlay(
    wordCount: Int,
    elapsedSeconds: Long,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        CelebrationAnimation(modifier = Modifier.fillMaxSize())
        Text(
            text = completionText(wordCount, elapsedSeconds),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.Center),
        )
    }
}

// Congratulations line + share row, above the progress bar (Mac §14.5).
@Composable
fun CompletionBlock(
    wordCount: Int,
    elapsedSeconds: Long,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = completionText(wordCount, elapsedSeconds),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        ShareRow(wordCount = wordCount, elapsedSeconds = elapsedSeconds)
    }
}

// Six share buttons (Mac share row): each opens its share URL; Mail
// opens the mail app. The link shared is always the SeeLess repo.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShareRow(
    wordCount: Int,
    elapsedSeconds: Long,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val text = shareText(wordCount, elapsedSeconds)
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        SharePlatform.entries.forEach { platform ->
            TextButton(onClick = { openUrl(context, shareUrl(platform, text)) }) {
                Text(platform.displayName)
            }
        }
    }
}
