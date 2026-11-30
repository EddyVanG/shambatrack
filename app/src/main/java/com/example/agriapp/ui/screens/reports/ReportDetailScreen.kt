package com.example.agriapp.ui.screens.reports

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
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
import com.example.agriapp.core.constants.CategoryConstants
import com.example.agriapp.core.constants.CropConstants
import com.example.agriapp.core.extensions.toDisplayDate
import com.example.agriapp.core.extensions.toKes
import com.example.agriapp.ui.components.AppCard
import com.example.agriapp.ui.components.BarChart

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
    userCropId: String,
    onBack: () -> Unit,
    viewModel: ReportViewModel = hiltViewModel(),
    cropDetailViewModel: com.example.agriapp.ui.screens.crops.CropDetailViewModel =
        androidx.hilt.navigation.compose.hiltViewModel()
) {
    val crop by cropDetailViewModel.userCrop.collectAsStateWithLifecycle()
    val activities by cropDetailViewModel.activities.collectAsStateWithLifecycle()
    val sales by cropDetailViewModel.sales.collectAsStateWithLifecycle()
    val totalCost by cropDetailViewModel.totalCost.collectAsStateWithLifecycle()
    val totalRevenue by cropDetailViewModel.totalRevenue.collectAsStateWithLifecycle()
    val pdfState by viewModel.pdfState.collectAsStateWithLifecycle()

    LaunchedEffect(userCropId) {
        cropDetailViewModel.load(userCropId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(crop?.displayName ?: "Report") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val c = crop ?: return@Scaffold

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Header ----
            item {
                AppCard {
                    Column {
                        Text(c.displayName, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            CropConstants.displayName(c.cropId),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("Planted: ${c.startDate.toDisplayDate()}",
                            style = MaterialTheme.typography.bodyMedium)
                        Text("Harvest: ${c.expectedHarvestDate.toDisplayDate()}",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // ---- Financial summary ----
            item {
                AppCard {
                    Column {
                        Text(
                            "Financial Summary",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(12.dp))
                        SummaryRow("Total Costs", totalCost, false)
                        Spacer(Modifier.height(6.dp))
                        SummaryRow("Total Revenue", totalRevenue, true)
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
                            val net = totalRevenue - totalCost
                            Text(
                                net.toKes(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (net >= 0)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // ---- Cost breakdown chart ----
            if (activities.isNotEmpty()) {
                item {
                    val byCategory = activities
                        .groupBy { it.category }
                        .map { (cat, list) ->
                            CategoryConstants.categoryDisplayName(cat).take(8) to
                                    list.sumOf { it.cost }
                        }
                    AppCard {
                        Column {
                            Text(
                                "Costs by Category (KES)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(12.dp))
                            BarChart(data = byCategory)
                        }
                    }
                }
            }

            // ---- Export button ----
            item {
                Button(
                    onClick = { viewModel.exportCropPdf(userCropId) },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.padding(start = 8.dp))
                    Text("Export PDF Report")
                }
            }

            // ---- Activity list ----
            if (activities.isNotEmpty()) {
                item {
                    Text(
                        "Costs (${activities.size})",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(activities) { a ->
                    AppCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(a.activityName, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "${CategoryConstants.categoryDisplayName(a.category)} • ${a.date.toDisplayDate()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                a.cost.toKes(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // ---- Sales list ----
            if (sales.isNotEmpty()) {
                item {
                    Text(
                        "Sales (${sales.size})",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(sales) { s ->
                    AppCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${s.quantity} ${s.unit} @ ${s.pricePerUnit.toKes()}",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    s.date.toDisplayDate() +
                                            (s.buyer?.let { " • $it" } ?: ""),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                s.totalAmount.toKes(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            pdfState?.let { msg ->
                item {
                    Text(
                        msg.text,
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
private fun SummaryRow(label: String, amount: Double, isRevenue: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            amount.toKes(),
            style = MaterialTheme.typography.titleMedium,
            color = if (isRevenue) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
    }
}