package com.example.agriapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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

@Composable
fun AgriAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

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
        typography = Typography,
        content = content
    )
}