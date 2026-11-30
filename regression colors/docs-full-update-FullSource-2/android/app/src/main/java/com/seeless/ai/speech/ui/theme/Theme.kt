package com.seeless.ai.speech.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.seeless.ai.speech.AppFeaturePreferences

/**
 * Semantic palette — single source of truth.
 *
 * Dark design references (mapped only in this file, not per-screen HEX):
 * - Page background: #252628 → background (Home / Plan / root)
 * - Selected / FilterChip active: #3E2F61 → primaryContainer / secondaryContainer
 * - Enabled action surface: #D0B6FF → primary
 * - Enable permission action text: #381D72 → onPrimary (dark only)
 * - Permission attention panel fill (Light + Dark): #3E2F61 → tertiaryContainer
 * - Permission panel header/body on purple: onTertiaryContainer (light readable)
 *
 * Light: softer off-white hierarchy. Screens consume colorScheme.* only.
 */

private val DarkPageBackground = Color(0xFF252628)
private val DarkSurface = Color(0xFF34333A)
private val DarkSurfaceVariant = Color(0xFF3E3D45)
private val DarkOnSurface = Color(0xFFF5F5F5)
private val DarkOnSurfaceVariant = Color(0xFFC9C9CE)
private val DarkOutline = Color(0xFF5C5B63)

/** Enabled action surface — reference #D0B6FF. */
private val DarkPrimary = Color(0xFFD0B6FF)
/** Enable-permission action text on primary — reference #381D72. */
private val DarkOnPrimary = Color(0xFF381D72)

/** Selected / active surface — reference #3E2F61. */
private val DarkSelectedContainer = Color(0xFF3E2F61)
private val DarkOnPrimaryContainer = Color(0xFFEDE0FF)
private val DarkOnSecondaryContainer = Color(0xFFEDE0FF)

/**
 * Permission attention panel — same #3E2F61 fill in Light and Dark
 * so the panel stays prominent (not a normal Home card).
 */
private val PermissionAttentionContainer = Color(0xFF3E2F61)
private val PermissionAttentionOnContainer = Color(0xFFEDE0FF)

private val SeeLessDarkColors = darkColorScheme(
    background = DarkPageBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onBackground = DarkOnSurface,
    onSurface = DarkOnSurface,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF4A4950),
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkSelectedContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkPrimary,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSelectedContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiaryContainer = PermissionAttentionContainer,
    onTertiaryContainer = PermissionAttentionOnContainer,
)

/** Light page background — reference #F9F9F9 (Home / Plan / root). */
private val LightPageBackground = Color(0xFFF9F9F9)
private val LightSurface = Color(0xFFFBFBFD)
private val LightSurfaceVariant = Color(0xFFECEAF0)
private val LightOnSurface = Color(0xFF1C1B1F)
private val LightOnSurfaceVariant = Color(0xFF49454F)
private val LightPrimary = Color(0xFF6750A4)
private val LightOnPrimary = Color(0xFFFFFFFF)
private val LightPrimaryContainer = Color(0xFFE9DDFF)
private val LightOnPrimaryContainer = Color(0xFF22005D)

private val SeeLessLightColors = lightColorScheme(
    background = LightPageBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    onBackground = LightOnSurface,
    onSurface = LightOnSurface,
    onSurfaceVariant = LightOnSurfaceVariant,
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightPrimary,
    onSecondary = LightOnPrimary,
    secondaryContainer = LightPrimaryContainer,
    onSecondaryContainer = LightOnPrimaryContainer,
    tertiaryContainer = PermissionAttentionContainer,
    onTertiaryContainer = PermissionAttentionOnContainer,
    outline = Color(0xFF79747E),
)

@Composable
fun SeeLessTheme(
    themeMode: String = AppFeaturePreferences.THEME_SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppFeaturePreferences.THEME_DARK -> true
        AppFeaturePreferences.THEME_LIGHT -> false
        else -> isSystemInDarkTheme()
    }
    val colors = if (darkTheme) SeeLessDarkColors else SeeLessLightColors
    MaterialTheme(
        colorScheme = colors,
        content = content,
    )
}
