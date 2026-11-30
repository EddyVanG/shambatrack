package com.example.agriapp.ui.screens.crops

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width // <-- ADDED
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome // <-- ADDED
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults // <-- ADDED
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.core.constants.CategoryConstants
import com.example.agriapp.core.constants.CropConstants
import com.example.agriapp.core.extensions.daysBetween
import com.example.agriapp.core.extensions.toDisplayDate
import com.example.agriapp.core.extensions.toKes
import com.example.agriapp.ui.components.AppCard
import com.example.agriapp.ui.components.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropDetailScreen(
    userCropId: String,
    onBack: () -> Unit,
    onLogCost: () -> Unit,
    onLogSale: () -> Unit,
    onScheduleTask: () -> Unit,
    onGetAdvice: () -> Unit, // <-- ADDED
    viewModel: CropDetailViewModel = hiltViewModel()
) {
    val crop by viewModel.userCrop.collectAsStateWithLifecycle()
    val master by viewModel.masterCrop.collectAsStateWithLifecycle()
    val activities by viewModel.activities.collectAsStateWithLifecycle()
    val sales by viewModel.sales.collectAsStateWithLifecycle()
    val totalCost by viewModel.totalCost.collectAsStateWithLifecycle()
    val totalRevenue by viewModel.totalRevenue.collectAsStateWithLifecycle()

    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(userCropId) {
        viewModel.load(userCropId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(crop?.displayName ?: "Crop") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            )
        }
    ) { padding ->
        val current = crop
        if (current == null) {
            LoadingState(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // ---- Crop info ----
            AppCard {
                Column {
                    Text(current.displayName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        CropConstants.displayName(current.cropId),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    InfoRow("Planted", current.startDate.toDisplayDate())
                    InfoRow("Expected harvest", current.expectedHarvestDate.toDisplayDate())
                    InfoRow("Days since planting", daysBetween(current.startDate).toString())
                    master?.let { m ->
                        InfoRow("Growing days", "${m.growingDays} days")
                        InfoRow("Spacing", m.spacing)
                    }
                }
            }

            // ---- Profit card ----
            ProfitCard(totalCost = totalCost, totalRevenue = totalRevenue)

            // ---- AI Advice Button ----
            Button(
                onClick = onGetAdvice,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary
                )
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Get AI Farm Advice")
            }

            // ---- Actions ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onLogCost,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("Log Cost") }
                Button(
                    onClick = onLogSale,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("Log Sale") }
            }

            OutlinedButton(
                onClick = onScheduleTask,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Schedule Task") }

            // ---- Activities timeline ----
            SectionTitle("Costs (${activities.size})")
            if (activities.isEmpty()) {
                SmallEmpty("No costs logged yet")
            } else {
                activities.forEach { a ->
                    AppCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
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
                                text = a.cost.toKes(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // ---- Sales ----
            SectionTitle("Sales (${sales.size})")
            if (sales.isEmpty()) {
                SmallEmpty("No sales logged yet")
            } else {
                sales.forEach { s ->
                    AppCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${s.quantity} ${s.unit} @ ${s.pricePerUnit.toKes()}/${s.unit}",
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
                                text = s.totalAmount.toKes(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete crop?") },
            text = { Text("This removes the crop and all its logs. Cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(onDeleted = {
                        showDeleteDialog = false
                        onBack()
                    })
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfitCard(totalCost: Double, totalRevenue: Double) {
    val netProfit = totalRevenue - totalCost
    val isProfit = netProfit >= 0
    val color = if (isProfit) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.error

    AppCard {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "Costs",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(totalCost.toKes(), style = MaterialTheme.typography.titleMedium)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "Revenue",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(totalRevenue.toKes(), style = MaterialTheme.typography.titleMedium)
                }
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
                    netProfit.toKes(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun SmallEmpty(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}