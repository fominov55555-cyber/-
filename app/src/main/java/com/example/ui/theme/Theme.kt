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

private val DarkColorScheme = darkColorScheme(
    primary = CobaltLight,
    onPrimary = Color(0xFF0A1447),
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = Color(0xFFDCE2FF),
    secondary = CoralAccent,
    onSecondary = Color(0xFF2B1104),
    secondaryContainer = CoralContainerDark,
    onSecondaryContainer = Color(0xFFFFDBD0),
    tertiary = EmeraldLiveBright,
    onTertiary = Color(0xFF032E22),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFAEF6DE),
    background = ObsidianBackground,
    onBackground = InkOnDark,
    surface = ObsidianSurface,
    onSurface = InkOnDark,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = SlateOnDark,
    outline = HairlineDark,
    outlineVariant = HairlineDark.copy(alpha = 0.6f),
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = Color(0xFF102070),
    secondary = CoralAccent,
    onSecondary = Color.White,
    secondaryContainer = CoralContainerLight,
    onSecondaryContainer = Color(0xFF5A2107),
    tertiary = EmeraldLive,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = Color(0xFF00402C),
    background = PorcelainBackground,
    onBackground = InkOnLight,
    surface = PorcelainSurface,
    onSurface = InkOnLight,
    surfaceVariant = PorcelainSurfaceVariant,
    onSurfaceVariant = SlateOnLight,
    outline = HairlineLight,
    outlineVariant = HairlineLight.copy(alpha = 0.7f),
)

val ZvonokShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun ZvonokTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Используем выверенную фирменную палитру для целостного премиального вида
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ZvonokShapes,
        content = content,
    )
}
