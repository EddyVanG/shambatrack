package com.example.agriapp.domain.ai

import com.example.agriapp.core.util.RegionData
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.GrowingStepEntity
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.domain.model.WeatherSnapshot
import javax.inject.Inject
import javax.inject.Singleton

enum class AdviceSeverity { INFO, WARNING, CRITICAL }

data class AdviceItem(
    val title: String,
    val message: String,
    val severity: AdviceSeverity,
    val source: String
)

@Singleton
class LocalAdviceEngine @Inject constructor() {

    fun generateAdvice(
        userCrop: UserCropEntity,
        masterCrop: CropEntity,
        steps: List<GrowingStepEntity>,
        location: RegionData,
        weather: WeatherSnapshot?
    ): List<AdviceItem> {
        val adviceList = mutableListOf<AdviceItem>()
        val now = System.currentTimeMillis()

        val daysSincePlanting = ((now - userCrop.startDate) / 86_400_000L).toInt()
        val currentWeek = (daysSincePlanting / 7) + 1

        // --- 1. Location Context ---
        adviceList.add(AdviceItem(
            title = "Location Advice",
            message = "Advice tailored for ${location.name}. Ensure your plot's soil matches the ideal pH for ${masterCrop.name}.",
            severity = AdviceSeverity.INFO,
            source = "Rule Engine"
        ))

        if (daysSincePlanting < 0) {
            adviceList.add(AdviceItem(
                title = "Upcoming Planting",
                message = "Your planting date is in the future. Prepare your land and source seeds.",
                severity = AdviceSeverity.INFO,
                source = "Rule Engine"
            ))
            return adviceList
        }

        // --- 2. Harvest Readiness ---
        if (daysSincePlanting >= masterCrop.growingDays) {
            adviceList.add(AdviceItem(
                title = "Ready for Harvest!",
                message = "Your ${masterCrop.name} has reached maturity (${masterCrop.growingDays} days). Consider harvesting soon.",
                severity = AdviceSeverity.CRITICAL,
                source = "Rule Engine"
            ))
        }

        // --- 3. Week-by-Week Steps ---
        val currentStep = steps.find { it.weekNumber == currentWeek }
        if (currentStep != null) {
            adviceList.add(AdviceItem(
                title = "Week $currentWeek: ${currentStep.stepName}",
                message = "${currentStep.description} ${currentStep.inputRequired?.let { "Needs: $it" } ?: ""}".trim(),
                severity = AdviceSeverity.INFO,
                source = "Rule Engine"
            ))
        }

        // --- 4. Weather-Based Advice ---
        if (weather != null) {
            val currentTemp = weather.currentTemp ?: 0.0
            if (currentTemp < masterCrop.idealTempMin) {
                adviceList.add(AdviceItem(
                    title = "Too Cold",
                    message = "Current temp is ${currentTemp}°C, below ideal (${masterCrop.idealTempMin}°C). Protect seedlings.",
                    severity = AdviceSeverity.WARNING,
                    source = "Weather Engine"
                ))
            } else if (currentTemp > masterCrop.idealTempMax) {
                adviceList.add(AdviceItem(
                    title = "Heat Stress",
                    message = "Current temp is ${currentTemp}°C, above ideal (${masterCrop.idealTempMax}°C). Irrigate well.",
                    severity = AdviceSeverity.WARNING,
                    source = "Weather Engine"
                ))
            }

            val next3DaysRain = weather.days.take(3).sumOf { it.rainfallMm }
            if (next3DaysRain < 5.0 && currentWeek <= 4) {
                adviceList.add(AdviceItem(
                    title = "Low Rainfall",
                    message = "Low rain (${"%.1f".format(next3DaysRain)}mm) expected. Young crops need water to establish roots.",
                    severity = AdviceSeverity.WARNING,
                    source = "Weather Engine"
                ))
            } else if (next3DaysRain > 40.0) {
                adviceList.add(AdviceItem(
                    title = "Heavy Rain Expected",
                    message = "Heavy rain (${"%.1f".format(next3DaysRain)}mm) is coming. Do not apply fertilizer now; it will wash away.",
                    severity = AdviceSeverity.CRITICAL,
                    source = "Weather Engine"
                ))
            }
        }

        return adviceList
    }
}