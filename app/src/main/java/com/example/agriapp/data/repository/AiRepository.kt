package com.example.agriapp.data.repository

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
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class AiEdgeResponse(val advice: String? = null, val error: String? = null)

@Singleton
class AiRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val localAdviceEngine: LocalAdviceEngine,
    private val userCropRepo: UserCropRepository,
    private val cropRepo: CropRepository,
    private val userSession: UserSession, // <-- INJECTED
    private val weatherRepo: WeatherRepository // <-- INJECTED
) {
    suspend fun getCombinedAdvice(userCropId: String): List<AdviceItem> {
        val userCrop = userCropRepo.getUserCrop(userCropId) ?: return emptyList()
        val masterCrop = cropRepo.getCrop(userCrop.cropId) ?: return emptyList()
        val steps = cropRepo.getGrowingSteps(userCrop.cropId).first()

        val location = userSession.currentRegion()
        val weather = weatherRepo.getLatestCachedWeather(location.name)

        // 1. Local Rule Engine
        val adviceList = localAdviceEngine.generateAdvice(
            userCrop = userCrop,
            masterCrop = masterCrop,
            steps = steps,
            location = location,
            weather = weather
        ).toMutableList()

        // 2. Gemini AI
        try {
            val prompt = buildPrompt(userCrop, masterCrop, location.name, weather)

            val response = supabase.functions.invoke(
                function = "generate-ai-advice",
                body = mapOf("prompt" to prompt)
            )

            if (response.status.isSuccess()) {
                val edgeResponse = response.body<AiEdgeResponse>()
                if (!edgeResponse.advice.isNullOrBlank()) {
                    adviceList.add(
                        AdviceItem(
                            title = "Gemini Agronomist",
                            message = edgeResponse.advice.trim(),
                            severity = AdviceSeverity.INFO,
                            source = "Gemini AI"
                        )
                    )
                }
            } else {
                Timber.e("Edge Function Failed (400). Check Supabase Logs.")
            }
        } catch (e: Exception) {
            Timber.e(e, "AI Network Request Failed")
        }

        return adviceList
    }

    private fun buildPrompt(
        userCrop: UserCropEntity,
        crop: CropEntity,
        locationName: String,
        weather: WeatherSnapshot?
    ): String {
        val daysSincePlanting = ((System.currentTimeMillis() - userCrop.startDate) / 86_400_000L).toInt()
        val currentWeek = (daysSincePlanting / 7) + 1

        val weatherContext = if (weather != null) {
            "Current Temp: ${weather.currentTemp}°C. " +
                    "Upcoming 3-day Rain: ${"%.1f".format(weather.days.take(3).sumOf { it.rainfallMm })}mm."
        } else "Weather data unavailable."

        return """
            You are an expert agronomist advising a smallholder farmer in $locationName, Kenya.
            Crop: ${crop.name} (${crop.type})
            Week: $currentWeek
            $weatherContext
            Ideal Temp: ${crop.idealTempMin}°C to ${crop.idealTempMax}°C
            
            Provide 2-3 short, highly actionable, bullet-point tips for this exact week of growth, 
            considering the weather context. Keep the response under 80 words.
        """.trimIndent()
    }
}