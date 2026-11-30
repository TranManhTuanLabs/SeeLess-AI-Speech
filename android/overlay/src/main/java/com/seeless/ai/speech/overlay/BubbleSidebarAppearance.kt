package com.seeless.ai.speech.overlay

/**
 * Shared visual appearance for Smart Bubble and Smart Sidebar.
 * One preset + one opacity — both surfaces resolve from the same source.
 *
 * User auto-rotation is distinct from any historical DEV A/B trial constant.
 */
enum class BubbleSidebarPreset {
    /** Display name: Dark — was historically "Milk". */
    DARK,
    PEARL,
    BLUE,
    PURPLE,
}

data class BubbleSidebarAppearance(
    val preset: BubbleSidebarPreset = BubbleSidebarPreset.BLUE,
    val opacity: Float = 0.88f,
    val autoRotate: Boolean = false,
    val rotateIntervalMs: Long = 2L * 60L * 1000L,
)

object BubbleSidebarAppearanceResolver {
    /** Base RGB for each preset (no alpha). */
    fun baseRgb(preset: BubbleSidebarPreset): Int = when (preset) {
        BubbleSidebarPreset.DARK -> 0x272727
        BubbleSidebarPreset.PEARL -> 0xEDEAE6
        BubbleSidebarPreset.BLUE -> 0x1A73E8
        BubbleSidebarPreset.PURPLE -> 0x6750A4 // Material primary-like purple
    }

    fun needsDarkGlyph(preset: BubbleSidebarPreset): Boolean =
        preset == BubbleSidebarPreset.PEARL

    /**
     * Effective preset after optional auto-rotation.
     * Display order / cycle: Blue → Purple → Pearl → Dark → …
     */
    fun effectivePreset(appearance: BubbleSidebarAppearance, nowMs: Long = System.currentTimeMillis()): BubbleSidebarPreset {
        if (!appearance.autoRotate) return appearance.preset
        val interval = appearance.rotateIntervalMs.coerceAtLeast(60_000L)
        val order = listOf(
            BubbleSidebarPreset.BLUE,
            BubbleSidebarPreset.PURPLE,
            BubbleSidebarPreset.PEARL,
            BubbleSidebarPreset.DARK,
        )
        val idx = ((nowMs / interval) % order.size).toInt()
        return order[idx]
    }

    /** ARGB color for overlay drawables. */
    fun colorArgb(appearance: BubbleSidebarAppearance, nowMs: Long = System.currentTimeMillis()): Int {
        val preset = effectivePreset(appearance, nowMs)
        val rgb = baseRgb(preset)
        val alpha = (appearance.opacity.coerceIn(0.2f, 1.0f) * 255f).toInt().coerceIn(0, 255)
        return (alpha shl 24) or (rgb and 0x00FFFFFF)
    }

    fun glyphColorArgb(appearance: BubbleSidebarAppearance, nowMs: Long = System.currentTimeMillis()): Int {
        val preset = effectivePreset(appearance, nowMs)
        return if (needsDarkGlyph(preset)) 0xFF333333.toInt() else 0xFFFFFFFF.toInt()
    }
}
