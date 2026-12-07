package com.victorenache.habito.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val HabitoColorScheme = darkColorScheme(
    background = Canvas,
    onBackground = Ink,
    surface = SurfaceLow,
    onSurface = Ink,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = InkMuted,
    outline = Hairline,
    outlineVariant = Hairline,
    error = Danger,
    // Neutral by default; habit colours are applied per component.
    primary = Ink,
    onPrimary = Canvas
)

@Composable
fun HabitoTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalHabitoNumberStyle provides habitoNumberStyle()) {
        MaterialTheme(
            colorScheme = HabitoColorScheme,
            typography = habitoTypography(),
            content = content
        )
    }
}