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
                            onNavigateToHome = { navController.navigate(Routes.Home.route) { popUpTo(Routes.Home.route) { inclusive = true } } },
                            onNavigateToSettings = { navController.navigate(Routes.Settings.route) },
                            onNavigateToAdmin = { navController.navigate(Routes.Admin.route) },
                            onSignOut = {
                                navController.navigate(Routes.Login.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            closeDrawer = { scope.launch { drawerState.close() } }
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