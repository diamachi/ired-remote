package com.ired.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

@Composable
fun IredTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = AccentBlue,
            secondary = AccentPurple,
            tertiary = AccentGreen,
            background = DarkPalette.background,
            surface = DarkPalette.surface,
            surfaceVariant = DarkPalette.surfaceVariant,
            outline = DarkPalette.border,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = DarkPalette.textPrimary,
            onSurface = DarkPalette.textPrimary,
            onSurfaceVariant = DarkPalette.textSecondary
        )
    } else {
        lightColorScheme(
            primary = AccentBlue,
            secondary = AccentPurple,
            tertiary = AccentGreen,
            background = LightPalette.background,
            surface = LightPalette.surface,
            surfaceVariant = LightPalette.surfaceVariant,
            outline = LightPalette.border,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = LightPalette.textPrimary,
            onSurface = LightPalette.textPrimary,
            onSurfaceVariant = LightPalette.textSecondary
        )
    }

    CompositionLocalProvider(LocalIredPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            content = content
        )
    }
}
