package com.example.agriapp.ui.screens.auth

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BigDataCloudResponse(
    val city: String? = null,
    val locality: String? = null,
    val principalSubdivision: String? = null,
    val countryName: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationSetupScreen(
    onLocationSaved: (isAuthenticatedUser: Boolean) -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    val httpClient = remember {
        HttpClient(Android) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
    }

    DisposableEffect(httpClient) {
        onDispose { httpClient.close() }
    }

    var isLocating by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isLocationReady by remember { mutableStateOf(false) }
    var resolvedAddress by remember { mutableStateOf("") }
    var exactLat by remember { mutableDoubleStateOf(0.0) }
    var exactLon by remember { mutableDoubleStateOf(0.0) }
    var apiError by remember { mutableStateOf<String?>(null) }

    @SuppressLint("MissingPermission")
    fun fetchLocation() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            apiError = "Location permission has not been granted."
            return
        }

        isLocating = true
        isLocationReady = false
        apiError = null

        val priority = if (fineGranted) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        fusedLocationClient.getCurrentLocation(priority, null)
            .addOnSuccessListener { location ->
                if (location == null) {
                    isLocating = false
                    apiError = "Your device could not determine your location. Enable GPS and try again."
                    return@addOnSuccessListener
                }

                exactLat = location.latitude
                exactLon = location.longitude

                scope.launch {
                    try {
                        val url =
                            "https://api.bigdatacloud.net/data/reverse-geocode-client" +
                                    "?latitude=${location.latitude}" +
                                    "&longitude=${location.longitude}" +
                                    "&localityLanguage=en"

                        val response = withContext(Dispatchers.IO) {
                            httpClient.get(url).body<BigDataCloudResponse>()
                        }

                        val city = response.city ?: response.locality ?: ""
                        val county = response.principalSubdivision ?: ""
                        resolvedAddress = listOf(city, county)
                            .filter { it.isNotBlank() }
                            .distinct()
                            .joinToString(", ")
                            .ifBlank { "Farm location" }

                        isLocationReady = true
                        isLocating = false
                    } catch (exception: Exception) {
                        Log.e("LOCATION_DEBUG", "Reverse geocoding failed", exception)
                        resolvedAddress = "Farm location"
                        isLocationReady = true
                        isLocating = false
                        apiError = "Address lookup failed. You can edit the location name and save."
                    }
                }
            }
            .addOnFailureListener { exception ->
                Log.e("LOCATION_DEBUG", "Could not retrieve device location", exception)
                isLocating = false
                apiError = "Unable to retrieve your location. Check GPS and app permissions."
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            fetchLocation()
        } else {
            isLocating = false
            apiError = "Location permission denied. Please allow location access to continue."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))

        Text("Where is your farm?", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            enabled = !isLocating && !isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.LocationOn, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Use GPS")
        }

        if (isLocating) {
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator()
            Spacer(Modifier.height(8.dp))
            Text("Retrieving your location...")
        }

        apiError?.let { message ->
            Spacer(Modifier.height(12.dp))
            Text(
                message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.height(24.dp))
        Text("Confirm your location", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = resolvedAddress,
            onValueChange = { resolvedAddress = it },
            label = { Text("Farm Location") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            enabled = !isLocating && !isSaving
        )

        if (isLocationReady) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Latitude: $exactLat\nLongitude: $exactLon",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                isSaving = true
                apiError = null
                viewModel.saveFarmLocation(
                    address = resolvedAddress.trim(),
                    lat = exactLat,
                    lon = exactLon,
                    onSuccess = { isAuthenticated ->
                        isSaving = false
                        onLocationSaved(isAuthenticated)
                    },
                    onError = { message ->
                        isSaving = false
                        apiError = message
                    }
                )
            },
            enabled = resolvedAddress.isNotBlank() &&
                    isLocationReady &&
                    !isLocating &&
                    !isSaving &&
                    exactLat in -90.0..90.0 &&
                    exactLon in -180.0..180.0 &&
                    (exactLat != 0.0 || exactLon != 0.0),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("Save Location")
            }
        }
    }
}
