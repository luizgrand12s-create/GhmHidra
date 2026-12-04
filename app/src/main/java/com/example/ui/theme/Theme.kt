package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GeometryDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = OnCrimson,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = OnCrimsonContainer,
    secondary = TextSecondary,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = TextPrimary,
    tertiary = StatusEmerald,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
)

@Composable
fun GeometryInjectorTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = GeometryDarkColorScheme,
        typography = Typography,
        content = content,
    )
}
