package com.example.agriapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography as M3Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.core.view.WindowCompat

// --- LIGHT THEME ---
private val LightColorScheme = lightColorScheme(
    primary = FarmGreenPrimary,
    onPrimary = FarmGreenOnPrimary,
    primaryContainer = FarmGreenContainer,
    onPrimaryContainer = FarmGreenOnContainer,
    secondary = SoilSecondary,
    onSecondary = SoilOnSecondary,
    secondaryContainer = SoilContainer,
    onSecondaryContainer = SoilOnContainer,
    tertiary = HarvestTertiary,
    onTertiary = HarvestOnTertiary,
    tertiaryContainer = HarvestContainer,
    onTertiaryContainer = HarvestOnContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline
)

// --- DARK THEME ---
private val DarkColorScheme = darkColorScheme(
    primary = DarkFarmGreenPrimary,
    onPrimary = DarkFarmGreenOnPrimary,
    primaryContainer = DarkFarmGreenContainer,
    onPrimaryContainer = DarkFarmGreenOnContainer,
    secondary = DarkSoilSecondary,
    onSecondary = DarkSoilOnSecondary,
    secondaryContainer = DarkSoilContainer,
    onSecondaryContainer = DarkSoilOnContainer,
    tertiary = DarkHarvestTertiary,
    onTertiary = DarkHarvestOnTertiary,
    tertiaryContainer = DarkHarvestContainer,
    onTertiaryContainer = DarkHarvestOnContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline
)

private val HighContrastLightColorScheme = LightColorScheme.copy(
    primary = Color(0xFF1B5E20),
    onPrimary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFE0E0E0),
    onSurfaceVariant = Color(0xFF121212),
    outline = Color.Black
)

private val HighContrastDarkColorScheme = DarkColorScheme.copy(
    primary = Color(0xFFA5D6A7),
    onPrimary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1E1E1E),
    onSurfaceVariant = Color(0xFFF5F5F5),
    outline = Color.White
)

private fun TextStyle.scaledBy(factor: Float): TextStyle = copy(
    fontSize = if (fontSize.isSp) fontSize * factor else fontSize,
    lineHeight = if (lineHeight.isSp) lineHeight * factor else lineHeight
)

private fun M3Typography.scaledBy(factor: Float): M3Typography = copy(
    displayLarge = displayLarge.scaledBy(factor),
    displayMedium = displayMedium.scaledBy(factor),
    displaySmall = displaySmall.scaledBy(factor),
    headlineLarge = headlineLarge.scaledBy(factor),
    headlineMedium = headlineMedium.scaledBy(factor),
    headlineSmall = headlineSmall.scaledBy(factor),
    titleLarge = titleLarge.scaledBy(factor),
    titleMedium = titleMedium.scaledBy(factor),
    titleSmall = titleSmall.scaledBy(factor),
    bodyLarge = bodyLarge.scaledBy(factor),
    bodyMedium = bodyMedium.scaledBy(factor),
    bodySmall = bodySmall.scaledBy(factor),
    labelLarge = labelLarge.scaledBy(factor),
    labelMedium = labelMedium.scaledBy(factor),
    labelSmall = labelSmall.scaledBy(factor)
)

@Composable
fun AgriAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    largeText: Boolean = false,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme: ColorScheme = when {
        highContrast -> if (darkTheme) HighContrastDarkColorScheme else HighContrastLightColorScheme
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val typography = if (largeText) Typography.scaledBy(1.2f) else Typography

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Removed window.statusBarColor (deprecated in Android 15)
            // Just handle the status bar icon colors (light/dark icons)
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        content = content
    )
}