package com.example.agriapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Standardized Material 3 shapes for ShambaTrack:
 * - 22-24dp rounded corners for hero cards & summary cards (extraLarge / large)
 * - 16-18dp rounded corners for standard dashboard tiles, directory items (medium)
 * - 12-14dp rounded corners for input fields, buttons, and dialogs (small)
 * - 8-10dp rounded corners for chips, badges, and tag indicators (extraSmall)
 */
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(24.dp)
)
