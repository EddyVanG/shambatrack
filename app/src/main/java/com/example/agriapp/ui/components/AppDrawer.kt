package com.example.agriapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Task
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.ui.navigation.Routes
import com.example.agriapp.ui.screens.settings.SettingsViewModel

@Composable
fun AppDrawer(
    onNavigateToHome: () -> Unit,
    onNavigateToCrops: () -> Unit = {},
    onNavigateToTasks: () -> Unit = {},
    onNavigateToWeather: () -> Unit = {},
    onNavigateToPrices: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToSettings: () -> Unit,
    onNavigateToAccessibility: () -> Unit = {},
    onNavigateToAdmin: () -> Unit,
    onSignOut: () -> Unit,
    closeDrawer: () -> Unit,
    currentRoute: String? = null,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val email by viewModel.email.collectAsStateWithLifecycle()

    ModalDrawerSheet(
        modifier = Modifier.width(310.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(20.dp))

            // --- Header (User Profile) ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "ShambaTrack",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = email ?: "Local Farmer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isAdmin) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "Admin",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(8.dp))

            // --- Section 1: Main Navigation ---
            DrawerSectionTitle("OVERVIEW")

            DrawerItem(
                label = "Home",
                icon = Icons.Default.Home,
                isSelected = currentRoute == Routes.Home.route,
                onClick = { closeDrawer(); onNavigateToHome() }
            )

            DrawerItem(
                label = "My Crops",
                icon = Icons.Default.Eco,
                isSelected = currentRoute == Routes.Crops.route,
                onClick = { closeDrawer(); onNavigateToCrops() }
            )

            DrawerItem(
                label = "Scheduled Tasks",
                icon = Icons.Default.Task,
                isSelected = currentRoute == Routes.Tasks.route,
                onClick = { closeDrawer(); onNavigateToTasks() }
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(8.dp))

            // --- Section 2: Farm Tools & Insights ---
            DrawerSectionTitle("TOOLS & MARKET")

            DrawerItem(
                label = "Weather Forecast",
                icon = Icons.Default.WbSunny,
                isSelected = currentRoute == Routes.Weather.route,
                onClick = { closeDrawer(); onNavigateToWeather() }
            )

            DrawerItem(
                label = "Market Prices",
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                isSelected = currentRoute == Routes.Prices.route,
                onClick = { closeDrawer(); onNavigateToPrices() }
            )

            DrawerItem(
                label = "Financial Reports",
                icon = Icons.Default.Assessment,
                isSelected = currentRoute == Routes.Reports.route,
                onClick = { closeDrawer(); onNavigateToReports() }
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(8.dp))

            // --- Section 3: App & Accessibility ---
            DrawerSectionTitle("PREFERENCES")

            DrawerItem(
                label = "Settings",
                icon = Icons.Default.Settings,
                isSelected = currentRoute == Routes.Settings.route,
                onClick = { closeDrawer(); onNavigateToSettings() }
            )

            DrawerItem(
                label = "Accessibility",
                icon = Icons.Default.Accessibility,
                isSelected = currentRoute == Routes.Accessibility.route,
                onClick = { closeDrawer(); onNavigateToAccessibility() }
            )

            // --- Section 4: Admin Dashboard (Conditional) ---
            if (isAdmin) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(8.dp))

                DrawerSectionTitle("ADMINISTRATION")

                DrawerItem(
                    label = "Admin Dashboard",
                    icon = Icons.Default.AdminPanelSettings,
                    isSelected = currentRoute == Routes.Admin.route,
                    onClick = { closeDrawer(); onNavigateToAdmin() },
                    tintColor = MaterialTheme.colorScheme.tertiary
                )
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // --- Section 5: Account Actions ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { closeDrawer(); viewModel.signOut(onSignOut) }
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign Out",
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    text = "Sign Out",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DrawerSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    tintColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else tintColor
            )
        },
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        shape = MaterialTheme.shapes.small,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}
