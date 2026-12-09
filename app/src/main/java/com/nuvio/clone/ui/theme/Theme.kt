package com.nuvio.clone.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun NuvioTheme(
    accentColor: Color = NuvioPrimary,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = NuvioTextPrimary,
        secondary = NuvioSecondary,
        onSecondary = NuvioBg,
        background = NuvioBg,
        onBackground = NuvioTextPrimary,
        surface = NuvioSurface,
        onSurface = NuvioTextPrimary,
        surfaceVariant = NuvioSurfaceElevated,
        onSurfaceVariant = NuvioTextSecondary,
        outline = NuvioBorder,
        error = NuvioError
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NuvioTypography,
        content = content
    )
}
