package com.example.agriapp.data.repository

import com.example.agriapp.core.util.RegionData
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.domain.ai.AdviceItem
import com.example.agriapp.domain.ai.AdviceSeverity
import com.example.agriapp.domain.ai.LocalAdviceEngine
import com.example.agriapp.domain.model.WeatherSnapshot
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.ktor.client.call.body
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class AiEdgeResponse(
    val advice: String? = null,
    val error: String? = null
)

@Singleton
class AiRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val localAdviceEngine: LocalAdviceEngine,
    private val userCropRepo: UserCropRepository,
    private val cropRepo: CropRepository,
    private val userSession: UserSession,
    private val weatherRepo: WeatherRepository
) {
    suspend fun getCombinedAdvice(userCropId: String): List<AdviceItem> {
        val userCrop = userCropRepo.getUserCrop(userCropId) ?: return emptyList()
        val masterCrop = cropRepo.getCrop(userCrop.cropId) ?: return emptyList()
        val steps = cropRepo.getGrowingSteps(userCrop.cropId).first()
        val location = userSession.currentRegion()

        // Fetch for the farm's saved coordinates. Never substitute a default 0,0 location.
        val weather = if (location.hasValidCoordinates) {
            weatherRepo.fetchWeather(
                regionKey = weatherRegionKey(location),
                latitude = location.lat,
                longitude = location.lon
            )
        } else {
            null
        }

        val localAdvice = localAdviceEngine.generateAdvice(
            userCrop = userCrop,
            masterCrop = masterCrop,
            steps = steps,
            location = location,
            weather = weather
        ).toMutableList()

        if (!location.hasValidCoordinates) {
            localAdvice.add(
                AdviceItem(
                    title = "Farm location needs attention",
                    message = "A valid farm location has not been saved. Location-specific weather advice is unavailable until valid farm coordinates are recorded.",
                    severity = AdviceSeverity.WARNING,
                    source = "Farm profile"
                )
            )
            return localAdvice
        }

        try {
            val prompt = buildPrompt(userCrop, masterCrop, location, weather, localAdvice)
            val response = supabase.functions.invoke(
                function = "generate-ai-advice",
                body = mapOf("prompt" to prompt)
            )

            if (response.status.isSuccess()) {
                val edgeResponse = response.body<AiEdgeResponse>()
                val generatedAdvice = edgeResponse.advice?.trim()
                if (!generatedAdvice.isNullOrBlank()) {
                    localAdvice.add(
                        AdviceItem(
                            title = "AI farming insights",
                            message = generatedAdvice,
                            severity = AdviceSeverity.INFO,
                            source = "Gemini AI"
                        )
                    )
                } else {
                    Timber.w("Gemini returned an empty advisory.")
                }
            } else {
                Timber.e("AI Edge Function returned HTTP ${response.status.value}")
            }
        } catch (e: Exception) {
            Timber.e(e, "AI advisory generation failed; keeping local recommendations.")
        }

        return localAdvice
    }

    private fun buildPrompt(
        userCrop: UserCropEntity,
        crop: CropEntity,
        location: RegionData,
        weather: WeatherSnapshot?,
        existingRules: List<AdviceItem>
    ): String {
        val daysPlanted = ((System.currentTimeMillis() - userCrop.startDate) / DAY_MILLIS)
            .toInt().coerceAtLeast(0)
        val week = (daysPlanted / 7) + 1
        val forecast = weather?.days?.take(7).orEmpty()

        val weatherEvidence = if (weather != null && forecast.isNotEmpty()) {
            buildString {
                appendLine("Forecast source: Open-Meteo.")
                appendLine("Forecast coordinates: ${weather.latitude}, ${weather.longitude}.")
                appendLine("Forecast fetched at epoch milliseconds: ${weather.fetchedAt}.")
                appendLine("Current conditions: temperature=${weather.currentTemp ?: "unavailable"} C; relative humidity=${weather.currentHumidity ?: "unavailable"}%; wind=${weather.currentWind ?: "unavailable"} km/h.")
                appendLine("Daily forecast (date, minimum C, maximum C, rainfall mm, rain probability %, wind km/h, mean relative humidity %, ET0 mm/day):")
                forecast.forEach { day ->
                    appendLine("${day.dateIso}, ${day.tempMin}, ${day.tempMax}, ${day.rainfallMm}, ${day.rainProbability}, ${day.windSpeedKmh}, ${day.humidity}, ${day.et0Mm ?: "unavailable"}")
                }
            }
        } else {
            "Weather evidence: unavailable. Do not infer current or forecast weather."
        }

        val localRuleEvidence = existingRules.joinToString("\n") {
            "- ${it.title} [${it.severity}]: ${it.message}"
        }.ifBlank { "No local rule alert was triggered." }

        return """
            ROLE
            You are the agronomic advisory engine inside ShambaTrack, an offline-first farm-management application for smallholder farmers in Kenya. You are NOT a chatbot, virtual assistant, or conversational agent.

            OUTPUT CONTRACT — STRICT
            - Produce proactive farming insights only.
            - Never ask the farmer a question.
            - Never invite a reply, offer to chat, use greetings, or write conversational filler.
            - Do not create hypothetical scenarios that expect the farmer to answer.
            - Do not use phrases such as "Would you like", "Can you tell me", "Let me know", or "What do you think".
            - Give 2 to 4 concise recommendations only when the supplied evidence supports them.
            - Each recommendation must state an action and a short reason.
            - If evidence is insufficient, say that no reliable recommendation can be made from the available data. Do not fill gaps with guesses.
            - Do not repeat local rule alerts verbatim. Add useful context or a distinct recommendation.
            - Do not diagnose pests, diseases, nutrient deficiencies, or crop stress from weather data alone.
            - Never prescribe a pesticide, dosage, or fertilizer quantity. Refer to product labels and qualified local agricultural extension guidance where relevant.
            - Temperature preference ranges are not absolute damage thresholds. A single current temperature does not establish heat or cold stress.
            - Do not claim that rainfall guarantees field soil moisture. ET0 is reference atmospheric demand, not measured soil moisture.
            - Use Kenyan smallholder farming context, metric units, and plain English.
            - Return plain text with short titled bullet points. No questions and no closing invitation.
            - Maximum 130 words.

            FARM AND CROP CONTEXT
            Farm location label: ${location.name}
            Farm coordinates: ${location.lat}, ${location.lon}
            Country: Kenya
            Crop: ${crop.name}
            Crop category: ${crop.type}
            Farmer's plot name: ${userCrop.displayName}
            Planting date epoch milliseconds: ${userCrop.startDate}
            Days since planting: $daysPlanted
            Approximate crop week: $week
            Estimated crop duration in database: ${crop.growingDays} days
            Preferred temperature range in crop database: ${crop.idealTempMin} to ${crop.idealTempMax} C (preference only; NOT hard stress thresholds)
            Preferred seasonal rainfall in crop database: ${crop.idealRainfallMin} to ${crop.idealRainfallMax} mm

            WEATHER EVIDENCE
            $weatherEvidence

            LOCAL RULE ENGINE FINDINGS
            $localRuleEvidence

            TASK
            Generate only additional, evidence-grounded farming recommendations for this crop, growth period, farm location, and forecast. Prioritise practical actions the farmer can take now or within the forecast period. If no additional insight is justified, return exactly:
            No additional AI recommendation is justified by the available farm and weather data.
        """.trimIndent()
    }

    private fun weatherRegionKey(location: RegionData): String =
        String.format(Locale.US, "%s_%.4f_%.4f", location.name, location.lat, location.lon)

    companion object {
        private const val DAY_MILLIS = 86_400_000L
    }
}
