package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FootballClubManagerTheme(
    darkTheme: Boolean = true,
    accentPreset: AccentPreset = AccentPreset.EMERALD,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentPreset.color,
            onPrimary = accentPreset.onAccent,
            primaryContainer = accentPreset.containerDark,
            onPrimaryContainer = accentPreset.color,
            secondary = PureWhite,
            onSecondary = ObsidianBlack,
            secondaryContainer = HighestSurface,
            onSecondaryContainer = PureWhite,
            tertiary = PitchInfo,
            onTertiary = ObsidianBlack,
            background = ObsidianBlack,
            onBackground = PureWhite,
            surface = CarbonSurface,
            onSurface = PureWhite,
            surfaceVariant = ElevatedCard,
            onSurfaceVariant = SteelGray,
            surfaceContainerLowest = ObsidianBlack,
            surfaceContainerLow = CarbonSurface,
            surfaceContainer = ElevatedCard,
            surfaceContainerHigh = HighestSurface,
            surfaceContainerHighest = Color(0xFF2B303B),
            outline = BorderHairline,
            outlineVariant = Color(0xFF1E222B),
            error = PitchDanger,
            onError = Color.White,
            errorContainer = Color(0xFF3A161A),
            onErrorContainer = Color(0xFFFCA5A5)
        )
    } else {
        lightColorScheme(
            primary = accentPreset.color,
            onPrimary = Color.White,
            primaryContainer = accentPreset.color.copy(alpha = 0.14f),
            onPrimaryContainer = accentPreset.color,
            secondary = LightInk,
            onSecondary = Color.White,
            secondaryContainer = LightElevated,
            onSecondaryContainer = LightInk,
            tertiary = PitchInfo,
            onTertiary = Color.White,
            background = LightBackground,
            onBackground = LightInk,
            surface = LightSurface,
            onSurface = LightInk,
            surfaceVariant = LightElevated,
            onSurfaceVariant = LightMutedInk,
            surfaceContainerLowest = LightSurface,
            surfaceContainerLow = LightBackground,
            surfaceContainer = LightSurface,
            surfaceContainerHigh = LightElevated,
            surfaceContainerHighest = Color(0xFFE5E9F0),
            outline = LightBorder,
            outlineVariant = Color(0xFFEDF0F5),
            error = PitchDanger,
            onError = Color.White,
            errorContainer = Color(0xFFFEE2E2),
            onErrorContainer = Color(0xFF991B1B)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
