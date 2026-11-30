package com.example.agriapp.core.constants

object CategoryConstants {

    const val SEEDS = "seeds"
    const val FERTILIZER = "fertilizer"
    const val PESTICIDE = "pesticide"
    const val LABOR = "labor"
    const val IRRIGATION = "irrigation"
    const val TRANSPORT = "transport"
    const val EQUIPMENT = "equipment"
    const val OTHER = "other"

    val COST_CATEGORIES = listOf(
        SEEDS, FERTILIZER, PESTICIDE, LABOR,
        IRRIGATION, TRANSPORT, EQUIPMENT, OTHER
    )

    val DISPLAY_NAMES = mapOf(
        SEEDS to "Seeds",
        FERTILIZER to "Fertilizer",
        PESTICIDE to "Pesticide",
        LABOR to "Labor",
        IRRIGATION to "Irrigation",
        TRANSPORT to "Transport",
        EQUIPMENT to "Equipment",
        OTHER to "Other"
    )

    // Activity types (used in activity logs)
    const val ACTIVITY_PLANTING = "planting"
    const val ACTIVITY_FERTILIZING = "fertilizing"
    const val ACTIVITY_SPRAYING = "spraying"
    const val ACTIVITY_WEEDING = "weeding"
    const val ACTIVITY_HARVESTING = "harvesting"
    const val ACTIVITY_OTHER = "other_activity"

    val ACTIVITY_TYPES = listOf(
        ACTIVITY_PLANTING,
        ACTIVITY_FERTILIZING,
        ACTIVITY_SPRAYING,
        ACTIVITY_WEEDING,
        ACTIVITY_HARVESTING,
        ACTIVITY_OTHER
    )

    val ACTIVITY_DISPLAY_NAMES = mapOf(
        ACTIVITY_PLANTING to "Planting",
        ACTIVITY_FERTILIZING to "Fertilizing",
        ACTIVITY_SPRAYING to "Spraying",
        ACTIVITY_WEEDING to "Weeding",
        ACTIVITY_HARVESTING to "Harvesting",
        ACTIVITY_OTHER to "Other"
    )

    fun categoryDisplayName(key: String): String =
        DISPLAY_NAMES[key] ?: key.replaceFirstChar { it.uppercase() }

    fun activityDisplayName(key: String): String =
        ACTIVITY_DISPLAY_NAMES[key] ?: key.replaceFirstChar { it.uppercase() }
}