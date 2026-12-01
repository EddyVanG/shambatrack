package com.example.agriapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.agriapp.ui.components.AppDrawer
import com.example.agriapp.ui.navigation.AgriNavHost
import com.example.agriapp.ui.navigation.BottomNavBar
import com.example.agriapp.ui.navigation.Routes
import com.example.agriapp.ui.navigation.bottomNavItems
import com.example.agriapp.ui.theme.AgriAppTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        requestNotificationPermissionIfNeeded()

        setContent {
            AgriAppTheme {
                val navController = rememberNavController()
                val backStack by navController.currentBackStackEntryAsState()
                val currentRoute = backStack?.destination?.route
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()

                val hiddenRoutes = setOf(
                    Routes.Splash.route,
                    Routes.Login.route,
                    Routes.Register.route
                )
                val showBottomBar = currentRoute != null &&
                        currentRoute !in hiddenRoutes &&
                        bottomNavItems.any { it.route == currentRoute }

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = currentRoute !in hiddenRoutes,
                    drawerContent = {
                        AppDrawer(
                            onNavigateToHome = {
                                if (currentRoute != Routes.Home.route) {
                                    navController.navigate(Routes.Home.route) {
                                        popUpTo(Routes.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onNavigateToCrops = {
                                if (currentRoute != Routes.Crops.route) {
                                    navController.navigate(Routes.Crops.route) {
                                        popUpTo(Routes.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onNavigateToTasks = {
                                if (currentRoute != Routes.Tasks.route) {
                                    navController.navigate(Routes.Tasks.route) {
                                        popUpTo(Routes.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onNavigateToWeather = {
                                if (currentRoute != Routes.Weather.route) {
                                    navController.navigate(Routes.Weather.route) {
                                        popUpTo(Routes.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onNavigateToPrices = {
                                if (currentRoute != Routes.Prices.route) {
                                    navController.navigate(Routes.Prices.route) {
                                        popUpTo(Routes.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onNavigateToReports = {
                                if (currentRoute != Routes.Reports.route) {
                                    navController.navigate(Routes.Reports.route) {
                                        popUpTo(Routes.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onNavigateToSettings = {
                                if (currentRoute != Routes.Settings.route) {
                                    navController.navigate(Routes.Settings.route) {
                                        popUpTo(Routes.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onNavigateToAccessibility = {
                                if (currentRoute != Routes.Accessibility.route) {
                                    navController.navigate(Routes.Accessibility.route) {
                                        popUpTo(Routes.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onNavigateToAdmin = {
                                if (currentRoute != Routes.Admin.route) {
                                    navController.navigate(Routes.Admin.route) {
                                        popUpTo(Routes.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onSignOut = {
                                navController.navigate(Routes.Login.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            closeDrawer = { scope.launch { drawerState.close() } },
                            currentRoute = currentRoute
                        )
                    }
                ) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        bottomBar = {
                            if (showBottomBar) {
                                BottomNavBar(navController = navController)
                            }
                        }
                    ) { innerPadding ->
                        AgriNavHost(
                            navController = navController,
                            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                            // Pass the drawer opener down to the nav host
                            onOpenDrawer = { scope.launch { drawerState.open() } }
                        )
                    }
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
