package com.example.agriapp.core.constants

object CropConstants {

    // Fixed crop IDs (must match seed JSON on Android and Supabase)
    const val CROP_POTATOES = "crop_potatoes"
    const val CROP_TOMATOES = "crop_tomatoes"
    const val CROP_CARROTS = "crop_carrots"
    const val CROP_ONIONS = "crop_onions"

    val ALL_CROP_IDS = listOf(
        CROP_POTATOES,
        CROP_TOMATOES,
        CROP_CARROTS,
        CROP_ONIONS
    )

    val DISPLAY_NAMES = mapOf(
        CROP_POTATOES to "Potatoes",
        CROP_TOMATOES to "Tomatoes",
        CROP_CARROTS to "Carrots",
        CROP_ONIONS to "Onions"
    )

    fun displayName(cropId: String): String =
        DISPLAY_NAMES[cropId] ?: "Unknown Crop"
}