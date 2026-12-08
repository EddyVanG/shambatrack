package com.example.agriapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.agriapp.ui.screens.admin.AdminDashboardScreen
import com.example.agriapp.ui.screens.ai.AiAdviceScreen
import com.example.agriapp.ui.screens.auth.LocationSetupScreen
import com.example.agriapp.ui.screens.auth.LoginScreen
import com.example.agriapp.ui.screens.auth.RegisterScreen
import com.example.agriapp.ui.screens.auth.SplashScreen
import com.example.agriapp.ui.screens.costs.LogCostScreen
import com.example.agriapp.ui.screens.crops.AddEditCropScreen
import com.example.agriapp.ui.screens.crops.CropDetailScreen
import com.example.agriapp.ui.screens.crops.CropListScreen
import com.example.agriapp.ui.screens.home.HomeScreen
import com.example.agriapp.ui.screens.prices.MarketPriceScreen
import com.example.agriapp.ui.screens.reports.ReportDetailScreen
import com.example.agriapp.ui.screens.reports.ReportsScreen
import com.example.agriapp.ui.screens.sales.LogSaleScreen
import com.example.agriapp.ui.screens.settings.SettingsScreen
import com.example.agriapp.ui.screens.tasks.AddTaskScreen
import com.example.agriapp.ui.screens.tasks.TaskListScreen
import com.example.agriapp.ui.screens.weather.WeatherScreen

@Composable
fun AgriNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = Routes.Splash.route,
        modifier = modifier
    ) {
        composable(Routes.Splash.route) {
            SplashScreen(
                onNavigateToLocationSetup = {
                    navController.navigate(Routes.LocationSetup.route) {
                        popUpTo(Routes.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.navigate(Routes.Login.route) {
                        popUpTo(Routes.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Routes.Home.route) {
                        popUpTo(Routes.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.LocationSetup.route) {
            LocationSetupScreen(
                onLocationSaved = { isAuthenticatedUser ->
                    val destination = if (isAuthenticatedUser) {
                        Routes.Home.route
                    } else {
                        Routes.Login.route
                    }
                    navController.navigate(destination) {
                        popUpTo(Routes.LocationSetup.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.Home.route) {
                        popUpTo(Routes.Login.route) { inclusive = true }
                    }
                },
                onLocationRequired = {
                    navController.navigate(Routes.LocationSetup.route) {
                        popUpTo(Routes.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Routes.Register.route)
                },
                onContinueAsGuest = {
                    navController.navigate(Routes.Home.route) {
                        popUpTo(Routes.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.Register.route) {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(Routes.Home.route) {
                        popUpTo(Routes.Splash.route) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.Home.route) {
            HomeScreen(
                onNavigateToCropDetail = { id ->
                    navController.navigate(Routes.CropDetail.createRoute(id))
                },
                onAddCrop = { navController.navigate(Routes.AddEditCrop.createRoute()) },
                onOpenWeather = { navController.navigate(Routes.Weather.route) },
                onOpenCrops = { navController.navigate(Routes.Crops.route) },
                onOpenTasks = { navController.navigate(Routes.Tasks.route) },
                onAddTask = { navController.navigate(Routes.AddEditTask.createRoute()) },
                onOpenPrices = { navController.navigate(Routes.Prices.route) },
                onOpenReports = { navController.navigate(Routes.Reports.route) },
                onLogCost = { userCropId ->
                    navController.navigate(Routes.LogCost.createRoute(userCropId))
                },
                onLogSale = { userCropId ->
                    navController.navigate(Routes.LogSale.createRoute(userCropId))
                },
                onOpenDrawer = onOpenDrawer
            )
        }

        composable(Routes.Weather.route) {
            WeatherScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.Crops.route) {
            CropListScreen(
                onBack = { navController.popBackStack() },
                onAddCrop = { navController.navigate(Routes.AddEditCrop.createRoute()) },
                onCropClick = { id ->
                    navController.navigate(Routes.CropDetail.createRoute(id))
                },
                onOpenDrawer = onOpenDrawer
            )
        }

        composable(
            Routes.AddEditCrop.route,
            arguments = listOf(
                navArgument("cropId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStack ->
            val cropId = backStack.arguments?.getString("cropId")?.takeIf { it.isNotBlank() }
            AddEditCropScreen(userCropId = cropId, onDone = { navController.popBackStack() })
        }

        composable(
            Routes.CropDetail.route,
            arguments = listOf(navArgument("userCropId") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("userCropId").orEmpty()
            CropDetailScreen(
                userCropId = id,
                onBack = { navController.popBackStack() },
                onLogCost = { navController.navigate(Routes.LogCost.createRoute(id)) },
                onLogSale = { navController.navigate(Routes.LogSale.createRoute(id)) },
                onScheduleTask = { navController.navigate(Routes.AddEditTask.createRoute(id)) },
                onGetAdvice = { navController.navigate(Routes.AiAdvice.createRoute(id)) }
            )
        }

        composable(
            Routes.AiAdvice.route,
            arguments = listOf(navArgument("userCropId") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("userCropId").orEmpty()
            AiAdviceScreen(userCropId = id, onBack = { navController.popBackStack() })
        }

        composable(
            Routes.LogCost.route,
            arguments = listOf(navArgument("userCropId") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("userCropId").orEmpty()
            LogCostScreen(userCropId = id, onDone = { navController.popBackStack() })
        }

        composable(
            Routes.LogSale.route,
            arguments = listOf(navArgument("userCropId") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("userCropId").orEmpty()
            LogSaleScreen(userCropId = id, onDone = { navController.popBackStack() })
        }

        composable(Routes.Tasks.route) {
            TaskListScreen(
                onBack = { navController.popBackStack() },
                onAddTask = { navController.navigate(Routes.AddEditTask.createRoute()) },
                onOpenDrawer = onOpenDrawer
            )
        }

        composable(Routes.Admin.route) {
            AdminDashboardScreen(onBack = { navController.popBackStack() })
        }

        composable(
            Routes.AddEditTask.route,
            arguments = listOf(
                navArgument("userCropId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStack ->
            val id = backStack.arguments?.getString("userCropId")?.takeIf { it.isNotBlank() }
            AddTaskScreen(prefilledUserCropId = id, onDone = { navController.popBackStack() })
        }

        composable(Routes.Prices.route) {
            MarketPriceScreen(
                onBack = { navController.popBackStack() },
                onOpenDrawer = onOpenDrawer
            )
        }

        composable(Routes.Reports.route) {
            ReportsScreen(
                onBack = { navController.popBackStack() },
                onOpenCropReport = { id ->
                    navController.navigate(Routes.ReportDetail.createRoute(id))
                },
                onOpenDrawer = onOpenDrawer
            )
        }

        composable(
            Routes.ReportDetail.route,
            arguments = listOf(navArgument("userCropId") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("userCropId").orEmpty()
            ReportDetailScreen(userCropId = id, onBack = { navController.popBackStack() })
        }

        composable(Routes.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onAdminClick = { navController.navigate(Routes.Admin.route) },
                onAccessibilityClick = { navController.navigate(Routes.Accessibility.route) },
                onSignOutSuccess = {
                    navController.navigate(Routes.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.Accessibility.route) {
            com.example.agriapp.ui.screens.accessibility.AccessibilityScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
