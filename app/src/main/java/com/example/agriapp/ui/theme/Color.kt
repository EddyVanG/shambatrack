package com.example.agriapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// --- PRIMARY BRAND & NATURE PALETTE ---
val FarmGreenPrimary = Color(0xFF1E5631)      // Rich Forest Green
val FarmGreenOnPrimary = Color(0xFFFFFFFF)
val FarmGreenContainer = Color(0xFFD8EEDD)     // Fresh Leaf Tint
val FarmGreenOnContainer = Color(0xFF07210F)

val LeafGreenSecondary = Color(0xFF388E3C)     // Vibrant Leaf Green
val LeafGreenOnSecondary = Color(0xFFFFFFFF)
val LeafGreenContainer = Color(0xFFE8F5E9)
val LeafGreenOnContainer = Color(0xFF1B5E20)

val SoilSecondary = Color(0xFF6D4C41)          // Warm Soil Brown
val SoilOnSecondary = Color(0xFFFFFFFF)
val SoilContainer = Color(0xFFEFEBE9)
val SoilOnContainer = Color(0xFF3E2723)

val HarvestTertiary = Color(0xFFE65100)        // Golden Amber / Harvest
val HarvestOnTertiary = Color(0xFFFFFFFF)
val HarvestContainer = Color(0xFFFFF3E0)
val HarvestOnContainer = Color(0xFF4E2600)

// --- LIGHT BACKGROUNDS & SURFACES ---
val LightBackground = Color(0xFFF7F9F5)        // Warm nature off-white
val LightOnBackground = Color(0xFF191C19)
val LightSurface = Color(0xFFFFFFFF)           // Pure white card surfaces
val LightOnSurface = Color(0xFF191C19)
val LightSurfaceVariant = Color(0xFFE8EDE4)
val LightOnSurfaceVariant = Color(0xFF424940)
val LightOutline = Color(0xFFC2C9BD)

// --- DARK COLORS ---
val DarkFarmGreenPrimary = Color(0xFF81C784)   // Softer green for dark theme
val DarkFarmGreenOnPrimary = Color(0xFF003810)
val DarkFarmGreenContainer = Color(0xFF173E23)
val DarkFarmGreenOnContainer = Color(0xFFC8E6C9)

val DarkLeafGreenSecondary = Color(0xFFA5D6A7)
val DarkLeafGreenOnSecondary = Color(0xFF0D3813)
val DarkLeafGreenContainer = Color(0xFF2E4C32)
val DarkLeafGreenOnContainer = Color(0xFFE8F5E9)

val DarkSoilSecondary = Color(0xFFBCAAA4)
val DarkSoilOnSecondary = Color(0xFF3E2723)
val DarkSoilContainer = Color(0xFF4E342E)
val DarkSoilOnContainer = Color(0xFFEFEBE9)

val DarkHarvestTertiary = Color(0xFFFFB74D)
val DarkHarvestOnTertiary = Color(0xFF4E2600)
val DarkHarvestContainer = Color(0xFF5C3600)
val DarkHarvestOnContainer = Color(0xFFFFE0B2)

val DarkBackground = Color(0xFF121915)         // Deep Charcoal Forest Green
val DarkOnBackground = Color(0xFFE1E4DF)
val DarkSurface = Color(0xFF1D2621)            // Elevated Dark Card Surface
val DarkOnSurface = Color(0xFFE1E4DF)
val DarkSurfaceVariant = Color(0xFF2C3630)
val DarkOnSurfaceVariant = Color(0xFFC2C9BD)
val DarkOutline = Color(0xFF445048)

// --- DOMAIN-SPECIFIC SEMANTIC COLORS ---
val WeatherSkyBlue = Color(0xFF0288D1)
val WeatherSkyBlueContainer = Color(0xFFE1F5FE)
val WeatherSkyBlueOnContainer = Color(0xFF01466A)

val AiPurple = Color(0xFF7B1FA2)
val AiPurpleContainer = Color(0xFFF3E5F5)
val AiPurpleOnContainer = Color(0xFF4A0072)

val ExpenseCoral = Color(0xFFE64A19)
val ExpenseCoralContainer = Color(0xFFFBE9E7)
val ExpenseCoralOnContainer = Color(0xFF5D1000)

val ProfitGold = Color(0xFFF57C00)
val ProfitGoldContainer = Color(0xFFFFF8E1)
val ProfitGoldOnContainer = Color(0xFF5A3000)

val AlertRed = Color(0xFFD32F2F)
val AlertRedContainer = Color(0xFFFFEEEB)
val AlertRedOnContainer = Color(0xFF5F0909)

// --- DARK DOMAIN-SPECIFIC SEMANTIC COLORS ---
val DarkWeatherSkyBlue = Color(0xFF81D4FA)
val DarkWeatherSkyBlueContainer = Color(0xFF01466A)
val DarkWeatherSkyBlueOnContainer = Color(0xFFE1F5FE)

val DarkAiPurple = Color(0xFFCE93D8)
val DarkAiPurpleContainer = Color(0xFF4A0072)
val DarkAiPurpleOnContainer = Color(0xFFF3E5F5)

val DarkExpenseCoral = Color(0xFFFF8A65)
val DarkExpenseCoralContainer = Color(0xFF5D1000)
val DarkExpenseCoralOnContainer = Color(0xFFFBE9E7)

val DarkProfitGold = Color(0xFFFFD54F)
val DarkProfitGoldContainer = Color(0xFF5A3000)
val DarkProfitGoldOnContainer = Color(0xFFFFF8E1)

val DarkAlertRed = Color(0xFFEF5350)
val DarkAlertRedContainer = Color(0xFF5F0909)
val DarkAlertRedOnContainer = Color(0xFFFFEEEB)

@Immutable
data class ExtendedColors(
    val weather: Color,
    val weatherContainer: Color,
    val onWeatherContainer: Color,
    val ai: Color,
    val aiContainer: Color,
    val onAiContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val onExpenseContainer: Color,
    val profit: Color,
    val profitContainer: Color,
    val onProfitContainer: Color,
    val alert: Color,
    val alertContainer: Color,
    val onAlertContainer: Color
)

val LightExtendedColors = ExtendedColors(
    weather = WeatherSkyBlue,
    weatherContainer = WeatherSkyBlueContainer,
    onWeatherContainer = WeatherSkyBlueOnContainer,
    ai = AiPurple,
    aiContainer = AiPurpleContainer,
    onAiContainer = AiPurpleOnContainer,
    expense = ExpenseCoral,
    expenseContainer = ExpenseCoralContainer,
    onExpenseContainer = ExpenseCoralOnContainer,
    profit = ProfitGold,
    profitContainer = ProfitGoldContainer,
    onProfitContainer = ProfitGoldOnContainer,
    alert = AlertRed,
    alertContainer = AlertRedContainer,
    onAlertContainer = AlertRedOnContainer
)

val DarkExtendedColors = ExtendedColors(
    weather = DarkWeatherSkyBlue,
    weatherContainer = DarkWeatherSkyBlueContainer,
    onWeatherContainer = DarkWeatherSkyBlueOnContainer,
    ai = DarkAiPurple,
    aiContainer = DarkAiPurpleContainer,
    onAiContainer = DarkAiPurpleOnContainer,
    expense = DarkExpenseCoral,
    expenseContainer = DarkExpenseCoralContainer,
    onExpenseContainer = DarkExpenseCoralOnContainer,
    profit = DarkProfitGold,
    profitContainer = DarkProfitGoldContainer,
    onProfitContainer = DarkProfitGoldOnContainer,
    alert = DarkAlertRed,
    alertContainer = DarkAlertRedContainer,
    onAlertContainer = DarkAlertRedOnContainer
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
