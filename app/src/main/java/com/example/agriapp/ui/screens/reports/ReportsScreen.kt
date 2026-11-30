package com.example.agriapp.ui.screens.reports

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
import androidx.compose.material.icons.filled.Menu // <-- REPLACED ArrowBack WITH Menu
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.core.constants.CropConstants
import com.example.agriapp.core.extensions.toKes
import com.example.agriapp.ui.components.AppCard
import com.example.agriapp.ui.components.BarChart
import com.example.agriapp.ui.components.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    onBack: () -> Unit,
    onOpenCropReport: (String) -> Unit,
    onOpenDrawer: () -> Unit, // <-- ADDED
    viewModel: ReportViewModel = hiltViewModel()
) {
    val totals by viewModel.farmTotals.collectAsStateWithLifecycle()
    val crops by viewModel.allCrops.collectAsStateWithLifecycle()
    val comparison by viewModel.profitComparison.collectAsStateWithLifecycle()
    val pdfState by viewModel.pdfState.collectAsStateWithLifecycle()

    LaunchedEffect(pdfState) {
        if (pdfState?.isError == true) {
            // error stays until next attempt; message shown on screen
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reports") },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                }
            )
        }
    ) { padding ->
        if (crops.isEmpty()) {
            EmptyState(
                modifier = Modifier.fillMaxSize().padding(padding),
                title = "No data yet",
                message = "Add a crop and log costs + sales to see reports."
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Farm totals ----
            item {
                AppCard {
                    Column {
                        Text(
                            "Farm Summary",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Totals("Total Costs", totals.totalCost, false)
                            Totals("Total Revenue", totals.totalRevenue, true)
                        }
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Net Profit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                totals.netProfit.toKes(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (totals.netProfit >= 0)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // ---- Profit comparison chart ----
            if (comparison.isNotEmpty()) {
                item {
                    AppCard {
                        Column {
                            Text(
                                "Profit by Crop (KES)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(12.dp))
                            BarChart(
                                data = comparison.map {
                                    val name = it.displayName.take(8)
                                    name to it.netProfit.coerceAtLeast(0.0)
                                }
                            )
                        }
                    }
                }
            }

            // ---- Per-crop list ----
            item {
                Text(
                    "Per-Crop Reports",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(crops) { crop ->
                val profit = comparison.find { it.userCropId == crop.id }
                AppCard(modifier = Modifier.clickable { onOpenCropReport(crop.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(crop.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                CropConstants.displayName(crop.cropId),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            profit?.let {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Net: ${it.netProfit.toKes()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (it.netProfit >= 0)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.exportCropPdf(crop.id) }) {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = "Export PDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // ---- PDF status ----
            pdfState?.let { msg ->
                item {
                    Text(
                        text = msg.text,
                        color = if (msg.isError) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun Totals(label: String, amount: Double, isRevenue: Boolean) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            amount.toKes(),
            style = MaterialTheme.typography.titleMedium,
            color = if (isRevenue) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
    }
}