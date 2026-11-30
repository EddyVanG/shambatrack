package com.example.agriapp.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.ui.components.AppCard
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    onBack: () -> Unit,
    viewModel: AdminViewModel = hiltViewModel()
) {
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()
    val masterCrops by viewModel.masterCrops.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    // State for the form
    var selectedCropId by remember { mutableStateOf("") }
    var selectedYear by remember { mutableStateOf(2026) }
    var selectedMonth by remember { mutableStateOf(1) }
    var price by remember { mutableStateOf("") }
    var priceType by remember { mutableStateOf("HISTORICAL") }

    // Dropdown expansion states
    var cropExpanded by remember { mutableStateOf(false) }
    var yearExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }

    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val years = listOf(2024, 2025, 2026, 2027, 2028, 2029, 2030)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Analytics Section
            Text("App Analytics", style = MaterialTheme.typography.titleLarge)
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Users:")
                        Text("${analytics.totalUsers}", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Crops Planted:")
                        Text("${analytics.totalCrops}", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Active Crops:")
                        Text("${analytics.activeCrops}", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Button(onClick = { viewModel.fetchAnalytics() }, modifier = Modifier.fillMaxWidth()) {
                Text("Refresh Analytics")
            }

            HorizontalDivider()

            // Upload Price Section
            Text("Upload Market Price", style = MaterialTheme.typography.titleLarge)
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                    // --- Crop Dropdown ---
                    ExposedDropdownMenuBox(
                        expanded = cropExpanded,
                        onExpandedChange = { cropExpanded = !cropExpanded }
                    ) {
                        val selectedCropName = masterCrops.find { it.id == selectedCropId }?.name ?: "Select Crop"
                        OutlinedTextField(
                            value = selectedCropName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Crop") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cropExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = cropExpanded,
                            onDismissRequest = { cropExpanded = false }
                        ) {
                            masterCrops.forEach { crop ->
                                DropdownMenuItem(
                                    text = { Text(crop.name) },
                                    onClick = {
                                        selectedCropId = crop.id
                                        cropExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // --- Year & Month Dropdowns ---
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Year Dropdown
                        ExposedDropdownMenuBox(
                            expanded = yearExpanded,
                            onExpandedChange = { yearExpanded = !yearExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedYear.toString(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Year") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = yearExpanded,
                                onDismissRequest = { yearExpanded = false }
                            ) {
                                years.forEach { year ->
                                    DropdownMenuItem(
                                        text = { Text(year.toString()) },
                                        onClick = {
                                            selectedYear = year
                                            yearExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Month Dropdown
                        ExposedDropdownMenuBox(
                            expanded = monthExpanded,
                            onExpandedChange = { monthExpanded = !monthExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = months[selectedMonth - 1],
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Month") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = monthExpanded,
                                onDismissRequest = { monthExpanded = false }
                            ) {
                                months.forEachIndexed { index, monthName ->
                                    DropdownMenuItem(
                                        text = { Text(monthName) },
                                        onClick = {
                                            selectedMonth = index + 1
                                            monthExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // --- Price Input ---
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Price (KES/kg)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )

                    // --- Price Type ---
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = priceType == "HISTORICAL", onClick = { priceType = "HISTORICAL" })
                        Text("Historical")
                        Spacer(Modifier.width(16.dp))
                        RadioButton(selected = priceType == "PREDICTED", onClick = { priceType = "PREDICTED" })
                        Text("Predicted")
                    }

                    // --- Submit Button ---
                    Button(
                        onClick = {
                            val p = price.toDoubleOrNull()
                            if (p != null && selectedCropId.isNotBlank()) {
                                viewModel.uploadPrice(selectedCropId, selectedYear, selectedMonth, p, priceType) {
                                    price = ""
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading && selectedCropId.isNotBlank() && price.isNotBlank()
                    ) {
                        if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                        else Text("Upload Price")
                    }
                }
            }

            // --- Message Display (Fixed Syntax) ---
            message?.let { msg ->
                Text(
                    text = msg,
                    color = if (msg.startsWith("Failed")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                LaunchedEffect(msg) {
                    delay(3000)
                    viewModel.clearMessage()
                }
            }
        }
    }
}