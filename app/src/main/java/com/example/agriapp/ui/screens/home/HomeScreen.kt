package com.example.agriapp.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.core.constants.CropConstants
import com.example.agriapp.core.extensions.toDisplayDate
import com.example.agriapp.core.extensions.toKes
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.ui.components.AppCard
import com.example.agriapp.ui.components.EmptyState
import com.example.agriapp.ui.components.FarmTile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToCropDetail: (String) -> Unit,
    onAddCrop: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenDrawer: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val crops by viewModel.activeCrops.collectAsStateWithLifecycle()
    val tasks by viewModel.upcomingTasks.collectAsStateWithLifecycle()
    val totals by viewModel.farmTotals.collectAsStateWithLifecycle()

    // OBSERVE SYNC STATE (Pass UserSession into your ViewModel if not already done)
    // For this example, we assume viewModel exposes syncState
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "AgriApp",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Default.Menu, contentDescription = "Open Drawer")
                    }
                },
                actions = {
                    // --- SYNC STATUS INDICATOR ---
                    SyncStatusIndicator(syncState)
                    Spacer(Modifier.width(8.dp))
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddCrop,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Crop", fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FarmTile(
                    title = "Agri Weather Forecast",
                    value = "7-Day Climate Outlook",
                    subtitle = "Tap to view rainfall & temperature trends",
                    icon = Icons.Default.WbSunny,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenWeather
                )
            }

            item {
                FarmSummaryCard(
                    totalCost = totals.totalCost,
                    totalRevenue = totals.totalRevenue,
                    netProfit = totals.netProfit
                )
            }

            item {
                Text(
                    text = "Active Crops (${crops.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (crops.isEmpty()) {
                item {
                    EmptyState(
                        modifier = Modifier.height(200.dp),
                        icon = Icons.Default.Eco,
                        title = "No active crops",
                        message = "Tap 'Add Crop' to begin tracking your farm yield."
                    )
                }
            } else {
                items(crops) { crop ->
                    CropSummaryCard(
                        displayName = crop.displayName,
                        cropType = CropConstants.displayName(crop.cropId),
                        startDate = crop.startDate,
                        harvestDate = crop.expectedHarvestDate,
                        onClick = { onNavigateToCropDetail(crop.id) }
                    )
                }
            }

            if (tasks.isNotEmpty()) {
                item {
                    Text(
                        text = "Upcoming Scheduled Tasks",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                items(tasks.take(5)) { task ->
                    TaskSummaryCard(taskName = task.taskName, dueDate = task.dueDate)
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

// --- SYNC STATUS COMPOSABLE ---
@Composable
fun SyncStatusIndicator(syncState: UserSession.SyncStatus) {
    when (syncState) {
        UserSession.SyncStatus.SYNCING -> {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
        }
        UserSession.SyncStatus.SUCCESS -> {
            Icon(
                imageVector = Icons.Default.CloudDone,
                contentDescription = "All data synced",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        UserSession.SyncStatus.OFFLINE -> {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = "Offline Mode",
                tint = MaterialTheme.colorScheme.error
            )
        }
        else -> {
            // IDLE or ERROR - show nothing or a dimmed icon
        }
    }
}

@Composable
private fun FarmSummaryCard(totalCost: Double, totalRevenue: Double, netProfit: Double) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
        elevation = 3.dp
    ) {
        Column {
            Text(
                text = "Farm Financial Summary",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LabeledAmount("Total Costs", totalCost, isProfit = false)
                LabeledAmount("Total Revenue", totalRevenue, isProfit = true)
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (netProfit >= 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (netProfit >= 0) Icons.AutoMirrored.Filled.TrendingUp
                        else Icons.AutoMirrored.Filled.TrendingDown,
                        contentDescription = null,
                        tint = if (netProfit >= 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Net Profit: ${netProfit.toKes()}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (netProfit >= 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledAmount(label: String, amount: Double, isProfit: Boolean) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = amount.toKes(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isProfit) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CropSummaryCard(
    displayName: String,
    cropType: String,
    startDate: Long,
    harvestDate: Long,
    onClick: () -> Unit
) {
    AppCard(
        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
        elevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Eco,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Column {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = cropType,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = onClick) {
                    Text("View", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Planted: ${startDate.toDisplayDate()} • Expected Harvest: ${harvestDate.toDisplayDate()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TaskSummaryCard(taskName: String, dueDate: Long) {
    AppCard(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
        elevation = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Event,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = taskName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Due: ${dueDate.toDisplayDate()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}