
package com.example.agriapp.ui.screens.weather

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.domain.model.WeatherDay
import com.example.agriapp.domain.model.WeatherSnapshot
import com.example.agriapp.ui.components.AppCard
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherScreen(
    onBack: () -> Unit,
    viewModel: WeatherViewModel = hiltViewModel()
) {

    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Farm Weather")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.refreshWeather()
                        },
                        enabled = !state.isLoading
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refresh"
                        )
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

            // Farmer's registered location.
            Text(
                text = state.locationName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            when {

                state.isLoading -> {

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                state.error != null -> {

                    OfflineCard(
                        message = state.error!!,
                        onRetry = {
                            viewModel.refreshWeather()
                        }
                    )
                }

                state.snapshot != null -> {

                    val snapshot = state.snapshot!!

                    // Current weather.
                    CurrentWeatherHero(snapshot)

                    // Additional current weather information.
                    CurrentWeatherDetails(snapshot)

                    // Farming recommendations.
                    FarmingAdviceBanner(snapshot.days)

                    Text(
                        text = "7-Day Outlook",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(snapshot.days) { day ->
                            DailyForecastCard(day)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CurrentWeatherHero(snapshot: WeatherSnapshot) {

    val temp = snapshot.currentTemp?.toInt() ?: 0
    val code = snapshot.currentCode ?: 0

    val (icon, conditionText, bgColor) =
        mapWeatherCodeToUi(code, temp)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = bgColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Icon(
                imageVector = icon,
                contentDescription = conditionText,
                modifier = Modifier.size(80.dp),
                tint = Color.White
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "$temp°C",
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Text(
                text = conditionText,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
fun CurrentWeatherDetails(snapshot: WeatherSnapshot) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {

            Column(horizontalAlignment = Alignment.CenterHorizontally) {

                Icon(
                    Icons.Default.WaterDrop,
                    contentDescription = "Humidity"
                )

                Text(
                    text = "${snapshot.currentHumidity ?: 0}%",
                    fontWeight = FontWeight.Bold
                )

                Text("Humidity", style = MaterialTheme.typography.labelSmall)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {

                Icon(
                    Icons.Default.Air,
                    contentDescription = "Wind"
                )

                Text(
                    text = "${snapshot.currentWind?.toInt() ?: 0} km/h",
                    fontWeight = FontWeight.Bold
                )

                Text("Wind", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun FarmingAdviceBanner(days: List<WeatherDay>) {

    val next3DaysRain = days
        .take(3)
        .sumOf { it.rainfallMm }

    if (next3DaysRain > 40.0) {

        AdviceCard(
            icon = Icons.Default.WaterDrop,
            title = "Heavy Rain Expected",
            message = "Delay applying fertilizer or pesticides. Heavy rainfall may wash them away.",
            color = MaterialTheme.colorScheme.errorContainer
        )

    } else if (next3DaysRain < 5.0) {

        AdviceCard(
            icon = Icons.Default.WbSunny,
            title = "Dry Spell Warning",
            message = "Low rainfall expected. Ensure your crops receive adequate water.",
            color = MaterialTheme.colorScheme.tertiaryContainer
        )

    } else {

        AdviceCard(
            icon = Icons.Default.CheckCircle,
            title = "Good Conditions",
            message = "Weather looks favorable for normal farming activities.",
            color = MaterialTheme.colorScheme.primaryContainer
        )
    }
}

@Composable
fun AdviceCard(
    icon: ImageVector,
    title: String,
    message: String,
    color: Color
) {

    Card(
        colors = CardDefaults.cardColors(
            containerColor = color
        ),
        modifier = Modifier.fillMaxWidth()
    ) {

        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp)
            )

            Spacer(Modifier.width(16.dp))

            Column {

                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun DailyForecastCard(day: WeatherDay) {

    val date = try {

        val parser = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        )

        val formatter = SimpleDateFormat(
            "EEE",
            Locale.getDefault()
        )

        formatter.format(parser.parse(day.dateIso)!!)

    } catch (e: Exception) {

        day.dateIso.takeLast(5)
    }

    // Use the actual daily weather code.
    val (icon, condition, _) = mapWeatherCodeToUi(
        code = day.weatherCode,
        temp = day.tempMax.toInt()
    )

    Card(
        modifier = Modifier.width(110.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {

        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                date,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Icon(
                icon,
                contentDescription = condition,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "${day.tempMax.toInt()}°",
                fontWeight = FontWeight.Bold
            )

            Text(
                "${day.tempMin.toInt()}°",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {

                Icon(
                    Icons.Default.WaterDrop,
                    contentDescription = "Rain probability",
                    modifier = Modifier.size(12.dp),
                    tint = Color.Blue
                )

                Text(
                    "${day.rainProbability}%",
                    fontSize = 10.sp
                )
            }

            Spacer(Modifier.height(4.dp))

            Text(
                "RH ${day.humidity}%",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun OfflineCard(
    message: String,
    onRetry: () -> Unit
) {

    AppCard {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Icon(
                Icons.Default.CloudOff,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.error
            )

            Spacer(Modifier.height(16.dp))

            Text(
                "Weather Unavailable",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                message,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))

            Button(onClick = onRetry) {

                Icon(
                    Icons.Default.Refresh,
                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text("Try Again")
            }
        }
    }
}

// Maps Open-Meteo weather codes to UI icons and colors.
fun mapWeatherCodeToUi(
    code: Int,
    temp: Int
): Triple<ImageVector, String, Color> {

    return when (code) {

        0 -> Triple(
            Icons.Default.WbSunny,
            "Clear Sky",
            Color(0xFFFFA000)
        )

        1 -> Triple(
            Icons.Default.WbSunny,
            "Mainly Clear",
            Color(0xFFFFB74D)
        )

        2, 3 -> Triple(
            Icons.Default.Cloud,
            "Partly Cloudy",
            Color(0xFF78909C)
        )

        45, 48 -> Triple(
            Icons.Default.Cloud,
            "Foggy",
            Color(0xFF90A4AE)
        )

        51, 53, 55, 56, 57 -> Triple(
            Icons.Default.WaterDrop,
            "Drizzle",
            Color(0xFF64B5F6)
        )

        61, 63, 65, 66, 67, 80, 81, 82 -> Triple(
            Icons.Default.WaterDrop,
            "Rainy",
            Color(0xFF1976D2)
        )

        71, 73, 75, 77, 85, 86 -> Triple(
            Icons.Default.AcUnit,
            "Snow",
            Color(0xFF81D4FA)
        )

        95, 96, 99 -> Triple(
            Icons.Default.Thunderstorm,
            "Thunderstorm",
            Color(0xFF424242)
        )

        else -> {

            if (temp > 30) {

                Triple(
                    Icons.Default.WbSunny,
                    "Hot",
                    Color(0xFFFFA000)
                )

            } else if (temp < 15) {

                Triple(
                    Icons.Default.AcUnit,
                    "Cold",
                    Color(0xFF81D4FA)
                )

            } else {

                Triple(
                    Icons.Default.Cloud,
                    "Cloudy",
                    Color(0xFF78909C)
                )
            }
        }
    }
}
