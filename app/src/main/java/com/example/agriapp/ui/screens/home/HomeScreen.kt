package com.example.agriapp.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Menu // <-- ADDED
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton // <-- ADDED
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.core.constants.CropConstants
import com.example.agriapp.core.extensions.toDisplayDate
import com.example.agriapp.core.extensions.toKes
import com.example.agriapp.ui.components.AppCard
import com.example.agriapp.ui.components.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToCropDetail: (String) -> Unit,
    onAddCrop: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenDrawer: () -> Unit, // <-- ADDED
    viewModel: HomeViewModel = hiltViewModel()
) {
    val crops by viewModel.activeCrops.collectAsStateWithLifecycle()
    val tasks by viewModel.upcomingTasks.collectAsStateWithLifecycle()
    val totals by viewModel.farmTotals.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AgriApp") },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddCrop,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Crop") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                WeatherQuickCard(onClick = onOpenWeather)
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
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (crops.isEmpty()) {
                item {
                    EmptyState(
                        modifier = Modifier.height(200.dp),
                        icon = Icons.Default.Eco,
                        title = "No crops yet",
                        message = "Tap 'Add Crop' to start tracking."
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
                        text = "Upcoming Tasks",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 16.dp)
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

@Composable
private fun WeatherQuickCard(onClick: () -> Unit) {
    AppCard(modifier = Modifier.clickable { onClick() }) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Weather",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Tap to view 7-day forecast",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Default.WbSunny,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

@Composable
private fun FarmSummaryCard(totalCost: Double, totalRevenue: Double, netProfit: Double) {
    AppCard {
        Column {
            Text("Farm Overview", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LabeledAmount("Costs", totalCost, isProfit = false)
                LabeledAmount("Revenue", totalRevenue, isProfit = true)
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (netProfit >= 0) Icons.AutoMirrored.Filled.TrendingUp
                    else Icons.AutoMirrored.Filled.TrendingDown,
                    contentDescription = null,
                    tint = if (netProfit >= 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.padding(start = 8.dp))
                Text(
                    text = "Net Profit: ${netProfit.toKes()}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (netProfit >= 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun LabeledAmount(label: String, amount: Double, isProfit: Boolean) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(
            amount.toKes(),
            style = MaterialTheme.typography.titleMedium,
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
    AppCard {
        Column(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(displayName, style = MaterialTheme.typography.titleMedium)
                    Text(cropType, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.TextButton(onClick = onClick) { Text("View") }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Planted: ${startDate.toDisplayDate()} • Harvest: ${harvestDate.toDisplayDate()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TaskSummaryCard(taskName: String, dueDate: Long) {
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Event, contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.padding(start = 12.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(taskName, style = MaterialTheme.typography.bodyLarge)
                Text("Due ${dueDate.toDisplayDate()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}