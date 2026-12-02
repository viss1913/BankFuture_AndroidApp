package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Shared Private Banking design tokens for the approved
 * "Обсидиан и Шампанское" (Obsidian & Champagne Gold) visual system.
 */
object ObsidianPalette {
    val CanvasTop = Color(0xFF0A0D12)
    val CanvasMid = Color(0xFF0E131B)
    val CanvasBottom = Color(0xFF080A0F)

    val CardSurface = Color(0xFF141A24)
    val CardSurfaceElevated = Color(0xFF1A2230)
    val InsetSurface = Color(0xFF0D121A)
    val BarSurface = Color(0xF50B0F16)

    val BorderSubtle = Color(0xFF263042)
    val BorderGold = Color(0x5CE5C478)
    val BorderGoldStrong = Color(0x99E5C478)
    val BorderEmerald = Color(0x5234C78E)
    val BorderCoral = Color(0x59F0786B)

    val TextPrimary = Color(0xFFF6F1E6)
    val TextSecondary = Color(0xFFA7B1C0)
    val TextMuted = Color(0xFF7D8899)

    val Gold = Color(0xFFE5C478)
    val GoldDeep = Color(0xFFC59B49)
    val GoldSoft = Color(0x26E5C478)
    val GoldInk = Color(0xFF14110A)

    val Emerald = Color(0xFF34C78E)
    val EmeraldSoft = Color(0x2234C78E)

    val Coral = Color(0xFFF0786B)
    val CoralSoft = Color(0x22F0786B)

    val Sapphire = Color(0xFF5CA9FF)
    val SapphireSoft = Color(0x225CA9FF)

    /** Luminous, high-contrast chart palette tailored for dark obsidian surfaces. */
    val ChartPalette = listOf(
        Color(0xFFE5C478), // Champagne Gold
        Color(0xFF34C78E), // Jade Emerald
        Color(0xFF5CA9FF), // Sky Sapphire
        Color(0xFFB088F9), // Amethyst Violet
        Color(0xFFF0786B), // Warm Coral
        Color(0xFF4FD1C5), // Luminous Teal
        Color(0xFFF3A953)  // Amber Sand
    )
}
