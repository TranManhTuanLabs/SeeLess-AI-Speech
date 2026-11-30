package com.seeless.ai.speech.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.seeless.ai.speech.AppFeaturePreferences

/**
 * Semantic palette — official UX/UI color baseline (Homecolors → HomeUX-PureDark).
 *
 * User-facing themes (locked — not a fifth palette):
 * - System (follows OS Light/Dark)
 * - Light
 * - Dark
 * - Pure Dark  (= Dark + page background #000000 only)
 *
 * Developer/Testing only (not a user theme):
 * - Custom Background = Dark theme + optional page background HEX override.
 *   Surfaces/cards/borders/text/primary/chips/nav stay Dark; only `background` changes.
 *   Applied when effective theme is Dark; does NOT override Light or Pure Dark (#000000).
 *
 * Page backgrounds:
 * - Light: #F0F0F0
 * - Dark: #252628 (or dev custom HEX when set)
 * - Pure Dark: #000000
 *
 * Permission attention panel: tertiaryContainer #3E2F61 (Light + Dark same treatment).
 * Screens consume colorScheme.* only — no per-screen HEX.
 */

// Material3 baseline primary/purple (0.9.6 visual direction)
private val M3LightPrimary = Color(0xFF6750A4)
private val M3LightOnPrimary = Color(0xFFFFFFFF)
private val M3LightPrimaryContainer = Color(0xFFEADDFF)
private val M3LightOnPrimaryContainer = Color(0xFF21005D)
private val M3LightSecondary = Color(0xFF625B71)
private val M3LightOnSecondary = Color(0xFFFFFFFF)
private val M3LightSecondaryContainer = Color(0xFFE8DEF8)
private val M3LightOnSecondaryContainer = Color(0xFF1D192B)

private val M3DarkPrimary = Color(0xFFD0BCFF)
private val M3DarkOnPrimary = Color(0xFF381E72)
private val M3DarkPrimaryContainer = Color(0xFF4F378B)
private val M3DarkOnPrimaryContainer = Color(0xFFEADDFF)
private val M3DarkSecondary = Color(0xFFCCC2DC)
private val M3DarkOnSecondary = Color(0xFF332D41)
private val M3DarkSecondaryContainer = Color(0xFF4A4458)
private val M3DarkOnSecondaryContainer = Color(0xFFE8DEF8)

// Page backgrounds (EXCEPTIONS)
private val LightPageBackground = Color(0xFFF0F0F0)
private val DarkPageBackground = Color(0xFF252628)
private val PureDarkPageBackground = Color(0xFF000000)

// Surfaces / text (Material3 baseline)
private val LightSurface = Color(0xFFFFFBFE)
private val LightSurfaceVariant = Color(0xFFE7E0EC)
private val LightOnSurface = Color(0xFF1C1B1F)
private val LightOnSurfaceVariant = Color(0xFF49454F)
private val LightOutline = Color(0xFF79747E)

private val DarkSurface = Color(0xFF1C1B1F)
private val DarkSurfaceVariant = Color(0xFF49454F)
private val DarkOnSurface = Color(0xFFE6E1E5)
private val DarkOnSurfaceVariant = Color(0xFFCAC4D0)
private val DarkOutline = Color(0xFF938F99)

/** Permission panel — intentional exception, not 0.9.6 regression. */
private val PermissionAttentionContainer = Color(0xFF3E2F61)
private val PermissionAttentionOnContainer = Color(0xFFEDE0FF)

private fun seeLessDarkColors(pageBackground: Color) = darkColorScheme(
    background = pageBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onBackground = DarkOnSurface,
    onSurface = DarkOnSurface,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF49454F),
    primary = M3DarkPrimary,
    onPrimary = M3DarkOnPrimary,
    primaryContainer = M3DarkPrimaryContainer,
    onPrimaryContainer = M3DarkOnPrimaryContainer,
    secondary = M3DarkSecondary,
    onSecondary = M3DarkOnSecondary,
    secondaryContainer = M3DarkSecondaryContainer,
    onSecondaryContainer = M3DarkOnSecondaryContainer,
    tertiaryContainer = PermissionAttentionContainer,
    onTertiaryContainer = PermissionAttentionOnContainer,
)

private val SeeLessDarkColors = seeLessDarkColors(DarkPageBackground)
private val SeeLessPureDarkColors = seeLessDarkColors(PureDarkPageBackground)

private val SeeLessLightColors = lightColorScheme(
    background = LightPageBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    onBackground = LightOnSurface,
    onSurface = LightOnSurface,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFCAC4D0),
    primary = M3LightPrimary,
    onPrimary = M3LightOnPrimary,
    primaryContainer = M3LightPrimaryContainer,
    onPrimaryContainer = M3LightOnPrimaryContainer,
    secondary = M3LightSecondary,
    onSecondary = M3LightOnSecondary,
    secondaryContainer = M3LightSecondaryContainer,
    onSecondaryContainer = M3LightOnSecondaryContainer,
    tertiaryContainer = PermissionAttentionContainer,
    onTertiaryContainer = PermissionAttentionOnContainer,
)

/**
 * Parse #RRGGBB (optional leading #). Returns null if invalid.
 * Does not support #AARRGGBB in this path (keeps override simple).
 */
fun parseRgbHex(hex: String): Color? {
    val s = hex.trim().removePrefix("#")
    if (s.length != 6) return null
    val v = s.toLongOrNull(16) ?: return null
    val r = ((v shr 16) and 0xFF).toInt()
    val g = ((v shr 8) and 0xFF).toInt()
    val b = (v and 0xFF).toInt()
    return Color(r, g, b)
}

@Composable
fun SeeLessTheme(
    themeMode: String = AppFeaturePreferences.THEME_SYSTEM,
    /** Dev-only Dark background override (#RRGGBB); ignored for Light / Pure Dark. */
    customDarkBackgroundHex: String = "",
    content: @Composable () -> Unit,
) {
    val customBg = parseRgbHex(customDarkBackgroundHex)
    val colors = when (themeMode) {
        AppFeaturePreferences.THEME_LIGHT -> SeeLessLightColors
        AppFeaturePreferences.THEME_PURE_DARK -> SeeLessPureDarkColors
        AppFeaturePreferences.THEME_DARK -> {
            if (customBg != null) seeLessDarkColors(customBg) else SeeLessDarkColors
        }
        else -> {
            // System: follow OS; custom override only when effective Dark
            if (isSystemInDarkTheme()) {
                if (customBg != null) seeLessDarkColors(customBg) else SeeLessDarkColors
            } else {
                SeeLessLightColors
            }
        }
    }
    MaterialTheme(
        colorScheme = colors,
        content = content,
    )
}
