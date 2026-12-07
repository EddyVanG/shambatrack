package com.example.agriapp.ui.navigation

sealed class Routes(val route: String) {
    data object Splash : Routes("splash")
    data object Login : Routes("login")
    data object Register : Routes("register")

    data object Home : Routes("home")
    data object Crops : Routes("crops")
    data object Tasks : Routes("tasks")
    data object Prices : Routes("prices")
    data object Reports : Routes("reports")
    data object Settings : Routes("settings")
    data object Weather : Routes("weather")
    data object Accessibility : Routes("accessibility")
    // Inside your Routes.kt:
    data object LocationSetup : Routes("location_setup")

    // --- NEW ADMIN ROUTE ---
    data object Admin : Routes("admin")

    data object AddEditCrop : Routes("crop_add_edit?cropId={cropId}") {
        fun createRoute(cropId: String? = null): String = if (cropId == null) "crop_add_edit?cropId=" else "crop_add_edit?cropId=$cropId"
    }
    data object CropDetail : Routes("crop_detail/{userCropId}") {
        fun createRoute(userCropId: String): String = "crop_detail/$userCropId"
    }
    data object AddEditTask : Routes("task_add_edit?userCropId={userCropId}") {
        fun createRoute(userCropId: String? = null): String = if (userCropId == null) "task_add_edit?userCropId=" else "task_add_edit?userCropId=$userCropId"
    }
    data object LogCost : Routes("log_cost/{userCropId}") {
        fun createRoute(userCropId: String): String = "log_cost/$userCropId"
    }
    data object LogSale : Routes("log_sale/{userCropId}") {
        fun createRoute(userCropId: String): String = "log_sale/$userCropId"
    }
    data object ReportDetail : Routes("report_detail/{userCropId}") {
        fun createRoute(userCropId: String): String = "report_detail/$userCropId"
    }
    data object AiAdvice : Routes("ai_advice/{userCropId}") {
        fun createRoute(userCropId: String): String = "ai_advice/$userCropId"
    }
}