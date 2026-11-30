package com.example.agriapp.ui.screens.prices

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh // <-- ADDED
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.core.extensions.toKes
import com.example.agriapp.ui.components.AppCard
import com.example.agriapp.ui.components.EmptyState
import com.example.agriapp.ui.components.LineChart

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MarketPriceScreen(
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    viewModel: PriceViewModel = hiltViewModel()
) {
    val crops by viewModel.crops.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedCropId.collectAsStateWithLifecycle()
    val prices by viewModel.prices.collectAsStateWithLifecycle()

    val trend = viewModel.trendFor(prices)
    val chartData = viewModel.chartDataFor(prices)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Market Prices") },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                },
                actions = {
                    // --- ADDED REFRESH BUTTON ---
                    IconButton(onClick = { viewModel.refreshPrices() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sync Prices")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AppCard {
                    Column {
                        Text("Crop", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            crops.forEach { crop ->
                                FilterChip(
                                    selected = crop.id == selectedId,
                                    onClick = { viewModel.onCropSelected(crop.id) },
                                    label = { Text(crop.name) }
                                )
                            }
                        }
                    }
                }
            }

            if (prices.isEmpty()) {
                item {
                    EmptyState(
                        modifier = Modifier.height(240.dp),
                        title = "No price data",
                        message = "Prices for this crop will appear here."
                    )
                }
            } else {
                trend?.let {
                    item { TrendCard(trend = it) }
                }

                item {
                    AppCard {
                        Column {
                            Text("Last 18 Months (KES/kg)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(12.dp))
                            LineChart(data = chartData)
                        }
                    }
                }

                item {
                    Text("Monthly Prices", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                }

                items(
                    prices.sortedWith(
                        compareByDescending<com.example.agriapp.data.local.entity.MarketPriceEntity>
                        { it.year }.thenByDescending { it.month }
                    ).take(12)
                ) { p ->
                    AppCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${monthName(p.month)} ${p.year}", style = MaterialTheme.typography.bodyLarge)
                                if (p.priceType == "PREDICTED") {
                                    Text("AI Predicted", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Text(
                                p.averagePrice.toKes() + "/kg",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (p.priceType == "PREDICTED") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun TrendCard(trend: PriceTrend) {
    val color = if (trend.isUp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Average (last 3 months)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(trend.current.toKes() + "/kg", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (trend.isUp) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                        contentDescription = null,
                        tint = color
                    )
                    Spacer(modifier = Modifier.padding(start = 4.dp))
                    Text(
                        text = "${if (trend.isUp) "+" else ""}${"%.1f".format(trend.percentChange)}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = color,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text("vs previous 3 mo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun monthName(month: Int): String = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)[(month - 1).coerceIn(0, 11)]