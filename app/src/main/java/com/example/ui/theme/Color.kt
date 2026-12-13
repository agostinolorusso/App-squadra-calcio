package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Primary Luxury Obsidian Dark Palette
val ObsidianBlack = Color(0xFF0A0B0D)
val CarbonSurface = Color(0xFF121418)
val ElevatedCard = Color(0xFF191C22)
val HighestSurface = Color(0xFF22262E)
val BorderHairline = Color(0xFF2A2F3A)

val PureWhite = Color(0xFFF9FAFB)
val SteelGray = Color(0xFF9CA3AF)
val MutedSlate = Color(0xFF6B7280)

// Light Mode Companion Palette
val LightBackground = Color(0xFFF7F8FA)
val LightSurface = Color(0xFFFFFFFF)
val LightElevated = Color(0xFFF1F3F6)
val LightBorder = Color(0xFFE2E6ED)
val LightInk = Color(0xFF111318)
val LightMutedInk = Color(0xFF5B6270)

// Semantic Status Colors
val PitchSuccess = Color(0xFF10B981)
val PitchWarning = Color(0xFFF59E0B)
val PitchDanger = Color(0xFFEF4444)
val PitchInfo = Color(0xFF38BDF8)

enum class AccentPreset(
    val id: String,
    val label: String,
    val color: Color,
    val containerDark: Color,
    val onAccent: Color = Color(0xFF06110D)
) {
    EMERALD("emerald", "Smeraldo", Color(0xFF10B981), Color(0xFF0E2B22), Color(0xFF04140E)),
    GOLD("gold", "Oro", Color(0xFFF59E0B), Color(0xFF2E220D), Color(0xFF1A1102)),
    COBALT("cobalt", "Cobalto", Color(0xFF3B82F6), Color(0xFF11223E), Color(0xFFFFFFFF)),
    CRIMSON("crimson", "Cremisi", Color(0xFFEF4444), Color(0xFF331417), Color(0xFFFFFFFF)),
    CYAN("cyan", "Ciano", Color(0xFF06B6D4), Color(0xFF0D2930), Color(0xFF031418)),
    VIOLET("violet", "Viola", Color(0xFF8B5CF6), Color(0xFF22183B), Color(0xFFFFFFFF));

    companion object {
        fun fromId(id: String?): AccentPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: EMERALD
    }
}
