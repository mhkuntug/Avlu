package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu")
}

private val ColorPaletteSurfaceHighLight = androidx.compose.ui.graphics.Color(0xFFDFD7CA)
private val ColorPaletteSurfaceHighestLight = androidx.compose.ui.graphics.Color(0xFFD6CCBD)

private val LightColorScheme = lightColorScheme(
    primary = SagePrimary,
    onPrimary = SageOnPrimary,
    primaryContainer = SageContainer,
    onPrimaryContainer = SageOnContainer,
    secondary = TerracottaSecondary,
    onSecondary = TerracottaOnSecondary,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = TerracottaOnContainer,
    tertiary = OliveTertiary,
    tertiaryContainer = OliveContainer,
    onTertiaryContainer = OliveOnContainer,
    background = LinenBackground,
    onBackground = InkText,
    surface = LinenBackground,
    onSurface = InkText,
    surfaceVariant = SandSurface,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = CreamSurfaceHigh,
    surfaceContainerLow = SandSurface,
    surfaceContainer = StoneSurfaceContainer,
    surfaceContainerHigh = ColorPaletteSurfaceHighLight,
    surfaceContainerHighest = ColorPaletteSurfaceHighestLight,
    outline = ClayOutline,
    outlineVariant = ClayOutlineVariant,
    error = SoftErrorLight
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftSagePrimary,
    onPrimary = SoftSageOnPrimary,
    primaryContainer = SoftSageContainer,
    onPrimaryContainer = SoftSageOnContainer,
    secondary = WarmAmberSecondary,
    onSecondary = WarmAmberOnSecondary,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = WarmAmberOnContainer,
    tertiary = SoftOliveTertiary,
    tertiaryContainer = SoftOliveContainer,
    onTertiaryContainer = SoftOliveOnContainer,
    background = EspressoBackground,
    onBackground = CreamText,
    surface = EspressoBackground,
    onSurface = CreamText,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = CreamMuted,
    surfaceContainerLowest = EspressoBackground,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalSurfaceHigh,
    surfaceContainerHigh = CharcoalSurfaceHighest,
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF403B35),
    outline = WarmSlateOutline,
    outlineVariant = WarmSlateOutlineVariant,
    error = SoftErrorDark
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AvluTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

/**
 * Shared G11 translucent cottagecore surface tokens derived from the active Material 3 color scheme.
 * Keeps HUD chips, floating interaction bubbles, and dialogs visually cohesive across light/dark modes.
 */
object AvluSurfaceTokens {
    val hudSurfaceColor: androidx.compose.ui.graphics.Color
        @Composable get() = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)

    val floatingBubbleColor: androidx.compose.ui.graphics.Color
        @Composable get() = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)

    val cardBorderColor: androidx.compose.ui.graphics.Color
        @Composable get() = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
}

