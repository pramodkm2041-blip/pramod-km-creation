package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    DARK, LIGHT, SYSTEM
}

private val DarkResearchColorScheme = darkColorScheme(
    primary = TealPrimary,
    onPrimary = DeepNavy,
    primaryContainer = TealMuted,
    onPrimaryContainer = TealBright,
    secondary = GoldAccent,
    onSecondary = DeepNavy,
    secondaryContainer = GoldMuted,
    onSecondaryContainer = GoldBright,
    tertiary = StatusInfo,
    onTertiary = DeepNavy,
    background = DeepNavy,
    onBackground = CrispWhite,
    surface = NavySurface,
    onSurface = CrispWhite,
    surfaceVariant = NavyCard,
    onSurfaceVariant = SlateTextSecondary,
    surfaceContainerLowest = DeepNavy,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavyCard,
    surfaceContainerHigh = NavyElevated,
    outline = NavyBorder,
    outlineVariant = Color(0xFF1F2D54),
    error = StatusError,
    onError = CrispWhite
)

private val LightResearchColorScheme = lightColorScheme(
    primary = LightTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = TealDark,
    secondary = LightGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = DeepNavy,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = DeepNavy,
    surface = LightSurface,
    onSurface = DeepNavy,
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightCard,
    surfaceContainer = LightCardElevated,
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = SlateBorderLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = StatusError,
    onError = Color.White
)

val ResearchShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ResearchFlashTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) DarkResearchColorScheme else LightResearchColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ResearchTypography,
        shapes = ResearchShapes,
        content = content
    )
}
