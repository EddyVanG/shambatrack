package com.example.agriapp.ui.screens.weather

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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.domain.model.WeatherDay
import com.example.agriapp.ui.components.AppCard
import com.example.agriapp.ui.components.ErrorState
import com.example.agriapp.ui.components.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    onBack: () -> Unit,
    viewModel: WeatherViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var regionDropdownExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Weather") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadWeather(forceRefresh = true) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.isLoading && state.snapshot == null -> {
                LoadingState(Modifier.fillMaxSize().padding(padding), "Fetching weather...")
            }
            state.snapshot == null -> {
                ErrorState(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    message = state.error ?: "No weather data available",
                    onRetry = { viewModel.loadWeather(forceRefresh = true) }
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // ---- Region picker ----
                    item {
                        AppCard {
                            Column {
                                Text("Region", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                ExposedDropdownMenuBox(
                                    expanded = regionDropdownExpanded,
                                    onExpandedChange = {
                                        regionDropdownExpanded = !regionDropdownExpanded
                                    }
                                ) {
                                    OutlinedTextField(
                                        value = state.regionName,
                                        onValueChange = {},
                                        readOnly = true,
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(
                                                expanded = regionDropdownExpanded
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = regionDropdownExpanded,
                                        onDismissRequest = { regionDropdownExpanded = false }
                                    ) {
                                        WeatherViewModel.REGIONS.forEach { region ->
                                            DropdownMenuItem(
                                                text = { Text(region) },
                                                onClick = {
                                                    viewModel.onRegionSelected(region)
                                                    regionDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ---- Current ----
                    state.snapshot?.let { snap ->
                        item {
                            CurrentWeatherCard(snap.currentTemp, snap.currentHumidity, snap.currentWind)
                        }

                        // ---- Forecast days ----
                        item {
                            Text(
                                "7-day Forecast",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(snap.days) { day ->
                            DayCard(day)
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun CurrentWeatherCard(temp: Double?, humidity: Int?, wind: Double?) {
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Now", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = temp?.let { "${it.toInt()}°C" } ?: "—",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = buildString {
                        humidity?.let { append("Humidity $it%") }
                        wind?.let {
                            if (isNotEmpty()) append(" • ")
                            append("Wind ${it.toInt()} km/h")
                        }
                    }.ifBlank { "No current data" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Default.WbSunny,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.height(48.dp)
            )
        }
    }
}

@Composable
private fun DayCard(day: WeatherDay) {
    AppCard {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(day.dateIso, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${day.tempMin.toInt()}° / ${day.tempMax.toInt()}°",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.height(16.dp)
                )
                Spacer(Modifier.padding(start = 6.dp))
                Text(
                    "${day.rainfallMm.toInt()} mm • ${day.rainProbability}% chance",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text(
                "Wind ${day.windSpeedKmh.toInt()} km/h • UV ${day.uvIndex.toInt()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}