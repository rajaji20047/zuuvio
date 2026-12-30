package com.zuuvio.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.zuuvio.app.model.AppFont
import dev.chrisbanes.haze.HazeState

val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

val ReikaiShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NuvioTheme(
    accentColor: Color = ReikaiRed,
    appFont: AppFont = AppFont.JETBRAINS_SANS,
    amoledBlack: Boolean = true,
    content: @Composable () -> Unit
) {
    val bgColor = if (amoledBlack) Color.Black else Color(0xFF101116)
    val surfaceLow = if (amoledBlack) Color(0xFF0C0C0E) else Color(0xFF15171E)
    val surfaceContainer = if (amoledBlack) Color(0xFF131316) else Color(0xFF1B1D25)
    val surfaceHigh = if (amoledBlack) Color(0xFF1C1C21) else Color(0xFF232631)
    val surfaceHighest = if (amoledBlack) Color(0xFF25252C) else Color(0xFF2B2F3C)
    val onAccent = if (accentColor.luminance() > 0.48f) Color.Black else Color.White

    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = onAccent,
        primaryContainer = accentColor.copy(alpha = 0.22f),
        onPrimaryContainer = Color.White,
        secondary = accentColor,
        onSecondary = onAccent,
        background = bgColor,
        onBackground = NuvioTextPrimary,
        surface = bgColor,
        onSurface = NuvioTextPrimary,
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = NuvioTextSecondary,
        surfaceContainerLowest = bgColor,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        outline = Color(0xFF3E3E48),
        outlineVariant = Color(0xFF26262E),
        error = NuvioError
    )

    val typography = remember(appFont) { reikaiTypography(appFont) }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = ReikaiShapes,
        content = content
    )
}
