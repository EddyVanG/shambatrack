
package com.example.agriapp.domain.ai

import com.example.agriapp.core.util.RegionData
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.GrowingStepEntity
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.domain.model.WeatherSnapshot
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class AdviceSeverity {
    INFO,
    WARNING,
    CRITICAL
}

data class AdviceItem(
    val title: String,
    val message: String,
    val severity: AdviceSeverity,
    val source: String,
    val cropName: String? = null,
    val actionSteps: List<String> = emptyList()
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

        val daysSincePlanting =
            ((now - userCrop.startDate) / 86_400_000L).toInt()

        val currentWeek = (daysSincePlanting / 7) + 1
        val cropName = masterCrop.name

        // 1. Planting date
        if (daysSincePlanting < 0) {
            adviceList.add(
                AdviceItem(
                    title = "Prepare for planting",
                    message = "Your $cropName planting date is approaching. Use this time to prepare the field and organise the required inputs.",
                    severity = AdviceSeverity.INFO,
                    source = "Rule Engine",
                    cropName = cropName,
                    actionSteps = listOf(
                        "Prepare and clear the planting area.",
                        "Check that the field has suitable drainage.",
                        "Arrange healthy seeds or planting materials.",
                        "Organise the tools and inputs needed for planting."
                    )
                )
            )

            return adviceList
        }

        // 2. Farm location context
        adviceList.add(
            AdviceItem(
                title = "Farm location recorded",
                message = "Your $cropName farm is registered in ${location.name}. Keep your farm location accurate so that weather-based recommendations use the correct area.",
                severity = AdviceSeverity.INFO,
                source = "Rule Engine",
                cropName = cropName,
                actionSteps = listOf(
                    "Check that the registered farm location is correct.",
                    "Update your farm details if you have moved or changed the farm location."
                )
            )
        )

        // 3. Harvest readiness
        if (masterCrop.growingDays > 0 &&
            daysSincePlanting >= masterCrop.growingDays
        ) {
            adviceList.add(
                AdviceItem(
                    title = "Check whether your crop is ready for harvest",
                    message = "Your $cropName has reached its estimated growing period of ${masterCrop.growingDays} days. Actual maturity can vary depending on the variety and growing conditions.",
                    severity = AdviceSeverity.WARNING,
                    source = "Rule Engine",
                    cropName = cropName,
                    actionSteps = listOf(
                        "Inspect the crop for signs of maturity.",
                        "Check the crop's recommended harvest indicators.",
                        "Plan harvesting and storage arrangements if the crop is mature."
                    )
                )
            )
        } else if (masterCrop.growingDays > 0) {
            val daysRemaining = masterCrop.growingDays - daysSincePlanting

            if (daysRemaining in 1..14) {
                adviceList.add(
                    AdviceItem(
                        title = "Harvest period approaching",
                        message = "Your $cropName is approximately $daysRemaining days from its estimated growing period. Start preparing for harvest.",
                        severity = AdviceSeverity.INFO,
                        source = "Rule Engine",
                        cropName = cropName,
                        actionSteps = listOf(
                            "Inspect the crop regularly as it approaches maturity.",
                            "Prepare clean harvesting equipment.",
                            "Arrange suitable storage or transport."
                        )
                    )
                )
            }
        }

        // 4. Current growing-stage activity
        val currentStep = steps
            .filter { it.weekNumber == currentWeek }
            .maxByOrNull { it.weekNumber }

        if (currentStep != null) {
            val description = currentStep.description.trim()
            val input = currentStep.inputRequired?.trim()

            val message = buildString {
                append(description)

                if (!input.isNullOrBlank()) {
                    append("\n\nRequired input: ")
                    append(input)
                }
            }

            adviceList.add(
                AdviceItem(
                    title = currentStep.stepName,
                    message = message,
                    severity = AdviceSeverity.INFO,
                    source = "Crop Calendar",
                    cropName = cropName,
                    actionSteps = listOf(
                        "Review this activity against the current condition of your crop.",
                        "Prepare the listed inputs before carrying out the activity.",
                        "Record the activity after completing it."
                    )
                )
            )
        }

        // 5. Weather-based recommendations
        if (weather == null) {
            adviceList.add(
                AdviceItem(
                    title = "Weather information unavailable",
                    message = "Current weather information could not be retrieved. Continue monitoring conditions around your farm before making weather-dependent decisions.",
                    severity = AdviceSeverity.INFO,
                    source = "Weather Engine",
                    cropName = cropName,
                    actionSteps = listOf(
                        "Check local weather conditions.",
                        "Inspect the soil before deciding whether irrigation is necessary.",
                        "Avoid making weather-dependent decisions using outdated information."
                    )
                )
            )

            return adviceList
        }

        // Do not assume a missing temperature is zero.
        val currentTemp = weather.currentTemp

        if (currentTemp != null) {
            val temperature = currentTemp

            if (temperature < masterCrop.idealTempMin) {
                adviceList.add(
                    AdviceItem(
                        title = "Cool conditions expected",
                        message = "The reported temperature is ${formatNumber(temperature)}°C, below the preferred temperature range for $cropName. This alone does not confirm crop damage, but cooler conditions may affect growth.",
                        severity = AdviceSeverity.WARNING,
                        source = "Weather Engine",
                        cropName = cropName,
                        actionSteps = listOf(
                            "Inspect young plants for signs of cold damage.",
                            "Where practical, protect vulnerable seedlings from cold winds.",
                            "Continue monitoring temperatures over the coming days."
                        )
                    )
                )
            } else if (temperature > masterCrop.idealTempMax) {
                adviceList.add(
                    AdviceItem(
                        title = "Warmer conditions",
                        message = "The reported temperature is ${formatNumber(temperature)}°C, above the preferred temperature range for $cropName. Monitor the crop and check whether the soil is drying quickly.",
                        severity = AdviceSeverity.WARNING,
                        source = "Weather Engine",
                        cropName = cropName,
                        actionSteps = listOf(
                            "Inspect the soil moisture around the crop roots.",
                            "Irrigate when the soil needs water and water is available.",
                            "Where practical, reduce unnecessary disturbance around the plants.",
                            "Monitor the crop for signs of heat-related damage."
                        )
                    )
                )
            }
        }

        // 6. Rainfall over the next three forecast days
        val nextThreeDays = weather.days.take(3)
        val nextThreeDaysRain = nextThreeDays.sumOf {
            it.rainfallMm.coerceAtLeast(0.0)
        }

        if (nextThreeDays.isNotEmpty()) {
            if (nextThreeDaysRain < 5.0 && currentWeek <= 4) {
                adviceList.add(
                    AdviceItem(
                        title = "Little rainfall expected",
                        message = "The forecast shows approximately ${formatNumber(nextThreeDaysRain)} mm of rainfall over the next three days. Young $cropName plants may need additional water, depending on soil moisture.",
                        severity = AdviceSeverity.WARNING,
                        source = "Weather Engine",
                        cropName = cropName,
                        actionSteps = listOf(
                            "Check soil moisture near the root zone.",
                            "Water the crop if the soil is dry and irrigation is available.",
                            "Avoid unnecessary watering where the soil is already moist."
                        )
                    )
                )
            } else if (nextThreeDaysRain > 40.0) {
                adviceList.add(
                    AdviceItem(
                        title = "Heavy rainfall forecast",
                        message = "Approximately ${formatNumber(nextThreeDaysRain)} mm of rain is forecast over the next three days. Excess rainfall can cause waterlogging, erosion and nutrient loss, depending on field conditions.",
                        severity = AdviceSeverity.WARNING,
                        source = "Weather Engine",
                        cropName = cropName,
                        actionSteps = listOf(
                            "Check field drainage and clear blocked drainage channels.",
                            "Inspect low-lying areas where water may collect.",
                            "Avoid working on waterlogged soil.",
                            "Review the timing of fertiliser application against the expected rainfall and product instructions."
                        )
                    )
                )
            }
        }

        // 7. Provide a useful fallback if no specific alert was generated.
        if (adviceList.isEmpty()) {
            adviceList.add(
                AdviceItem(
                    title = "Continue monitoring your crop",
                    message = "No specific weather or crop-calendar alert was identified from the available information. Continue routine farm monitoring.",
                    severity = AdviceSeverity.INFO,
                    source = "Rule Engine",
                    cropName = cropName,
                    actionSteps = listOf(
                        "Inspect your crop for changes in growth and appearance.",
                        "Check soil moisture regularly.",
                        "Record completed farm activities and expenses."
                    )
                )
            )
        }

        return adviceList.distinctBy { it.title }
    }

    private fun formatNumber(value: Double): String {
        return String.format(Locale.US, "%.1f", value)
    }
}
