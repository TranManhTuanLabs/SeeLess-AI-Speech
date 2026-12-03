package com.seeless.ai.speech.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.ui.home.HomeScreen
import com.seeless.ai.speech.ui.plan.PlanScreen
import com.seeless.ai.speech.ui.read.ReadScreen
import com.seeless.ai.speech.ui.settings.SettingsScreen
import com.seeless.ai.speech.ui.speak.SpeakScreen
import com.seeless.ai.speech.ui.voice.VoiceScreen
import kotlinx.coroutines.launch

private data class Dest(
    val label: String,
    val title: String,
    val icon: ImageVector,
)

private val Tabs = listOf(
    Dest("Home", "SeeLess AI Speech", Icons.Filled.Home),
    Dest("Read", "Read", Icons.Filled.MenuBook),
    Dest("Speak", "Speak", Icons.Filled.VolumeUp),
    Dest("Voices", "Voices", Icons.Filled.RecordVoiceOver),
    Dest("Settings", "Settings", Icons.Filled.Settings),
)

/**
 * Root layout:
 * - Single semantic page background ([MaterialTheme.colorScheme.background]) edge-to-edge.
 * - Content fills the screen (continuous under the nav area).
 * - Bottom navigation is ONE floating capsule layer overlaid on content — no parent slab,
 *   no second background strip, no seam between content and nav.
 */
@Composable
fun SeeLessAppRoot() {
    val pagerState = rememberPagerState(pageCount = { Tabs.size })
    val scope = rememberCoroutineScope()
    // Tab request from the launch intent (Lite in-app button → Speak):
    // scroll the pager there once, then clear the request.
    val app = LocalContext.current.applicationContext as SeeLessApp
    val requestedTab by app.requestedTabIndex.collectAsState()
    LaunchedEffect(requestedTab) {
        requestedTab?.let {
            pagerState.animateScrollToPage(it)
            app.consumeOpenTabRequest()
        }
    }
    var showPlan by remember { mutableStateOf(false) }
    val page = pagerState.currentPage.coerceIn(0, Tabs.lastIndex)
    val rootBg = MaterialTheme.colorScheme.background
    // Space reserved so scrollable content is not permanently hidden under the floating capsule.
    val floatingNavContentInset = 96.dp

    BackHandler(enabled = showPlan) { showPlan = false }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBg),
    ) {
        // Content column: top bar + pager only. Page background continues under the nav overlay.
        Column(modifier = Modifier.fillMaxSize()) {
            // Same semantic background as page — no separate surface tone strip.
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                color = rootBg,
            ) {
                // Slim top bar (Manh 2026-12-04): less height above the
                // reading area — row vertical 4 -> 2dp, pill vertical 6 -> 4dp.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = Tabs[page].title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    val pillShape = RoundedCornerShape(50)
                    Box(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(1.dp, MaterialTheme.colorScheme.primary, pillShape)
                            .clickable { showPlan = true }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "FREE PLAN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }

            // Pager swipe is off on the Read tab: its own left/right swipes
            // move between sentences (bottom nav still switches tabs).
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = page != 1,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(rootBg),
                beyondViewportPageCount = 1,
            ) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(rootBg)
                        .padding(bottom = floatingNavContentInset),
                ) {
                    // Explicit mapping for all 5 tabs (no else trap).
                    when (index) {
                        0 -> HomeScreen(showTopTitle = false)
                        1 -> ReadScreen(showTopTitle = false)
                        2 -> SpeakScreen(showTopTitle = false)
                        3 -> VoiceScreen(showTopTitle = false)
                        else -> SettingsScreen(showTopTitle = false)
                    }
                }
            }
        }

        // Floating nav layer ONLY — transparent parent, capsule is the sole opaque surface.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 6.dp,
                shadowElevation = 14.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Tabs.forEachIndexed { index, dest ->
                        NavCapsuleItem(
                            dest = dest,
                            selected = page == index,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showPlan,
            enter = slideInHorizontally { full -> full },
            exit = slideOutHorizontally { full -> full },
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = rootBg,
            ) {
                PlanScreen(onBack = { showPlan = false })
            }
        }
    }
}

@Composable
private fun NavCapsuleItem(
    dest: Dest,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    // 0.9.6 NavigationBarItem direction: indicator = secondaryContainer,
    // selected icon/label = onSecondaryContainer, unselected = onSurfaceVariant.
    // Floating capsule maps the same roles (no reduced-alpha custom purple slab).
    val bg = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        Color.Transparent
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .heightIn(min = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = dest.icon,
            contentDescription = dest.label,
            modifier = Modifier.size(22.dp),
            tint = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Spacer(modifier = Modifier.size(2.dp))
        Text(
            text = dest.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 11.sp,
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
        )
    }
}
