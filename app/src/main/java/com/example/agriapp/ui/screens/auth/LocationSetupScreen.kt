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
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.agriapp.core.util.KenyaLocationData
import com.example.agriapp.core.util.CountyData
import com.example.agriapp.core.util.ConstituencyData
import com.example.agriapp.core.util.WardData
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
    var selectedCounty by remember { mutableStateOf<CountyData?>(null) }
    var selectedConstituency by remember { mutableStateOf<ConstituencyData?>(null) }
    var selectedWard by remember { mutableStateOf<WardData?>(null) }
    var countyExpanded by remember { mutableStateOf(false) }
    var constituencyExpanded by remember { mutableStateOf(false) }
    var wardExpanded by remember { mutableStateOf(false) }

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
                        val county = response.principalSubdivision
                            ?.replace(" County", "", ignoreCase = true)?.trim().orEmpty()
                        selectedCounty = KenyaLocationData.findCounty(county)
                        selectedConstituency = null
                        selectedWard = null
                        resolvedAddress = listOf(city, selectedCounty?.name ?: county)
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Farm Location",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Where is your farm?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Set your location to receive accurate local weather and localized market insights.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Detect GPS Location", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }

                    if (isLocating) {
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Retrieving your GPS location...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    apiError?.let { message ->
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Or select your farm area manually",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Manual selection works offline. County reference coordinates are approximate; use GPS when you need coordinates for the actual farm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ExposedDropdownMenuBox(
                        expanded = countyExpanded,
                        onExpandedChange = { countyExpanded = !countyExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCounty?.name.orEmpty(), onValueChange = {}, readOnly = true,
                            label = { Text("County") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(countyExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = countyExpanded, onDismissRequest = { countyExpanded = false }) {
                            KenyaLocationData.counties.forEach { county ->
                                DropdownMenuItem(text = { Text(county.name) }, onClick = {
                                    selectedCounty = county
                                    selectedConstituency = null
                                    selectedWard = null
                                    val coords = KenyaLocationData.getDefaultCoords(county.name)
                                    if (coords != null) {
                                        exactLat = coords.first
                                        exactLon = coords.second
                                        isLocationReady = true
                                    }
                                    resolvedAddress = county.name
                                    countyExpanded = false
                                })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = constituencyExpanded,
                        onExpandedChange = { if (selectedCounty != null) constituencyExpanded = !constituencyExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedConstituency?.name.orEmpty(), onValueChange = {}, readOnly = true,
                            enabled = selectedCounty != null, label = { Text("Constituency") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(constituencyExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = constituencyExpanded, onDismissRequest = { constituencyExpanded = false }) {
                            selectedCounty?.constituencies.orEmpty().forEach { constituency ->
                                DropdownMenuItem(text = { Text(constituency.name) }, onClick = {
                                    selectedConstituency = constituency
                                    selectedWard = null
                                    resolvedAddress = listOfNotNull(constituency.name, selectedCounty?.name).joinToString(", ")
                                    constituencyExpanded = false
                                })
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = wardExpanded,
                        onExpandedChange = { if (selectedConstituency != null) wardExpanded = !wardExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedWard?.name.orEmpty(), onValueChange = {}, readOnly = true,
                            enabled = selectedConstituency != null, label = { Text("Ward") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(wardExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = wardExpanded, onDismissRequest = { wardExpanded = false }) {
                            selectedConstituency?.wards.orEmpty().forEach { ward ->
                                DropdownMenuItem(text = { Text(ward.name) }, onClick = {
                                    selectedWard = ward
                                    resolvedAddress = listOfNotNull(ward.name, selectedConstituency?.name, selectedCounty?.name).joinToString(", ")
                                    wardExpanded = false
                                })
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Confirm Farm Location Name",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = resolvedAddress,
                        onValueChange = { resolvedAddress = it },
                        label = { Text("Farm Location Name") },
                        placeholder = { Text("e.g. Nakuru, Kenya") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        enabled = !isLocating && !isSaving,
                        shape = MaterialTheme.shapes.small,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    if (isLocationReady) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Coordinates: ${"%.4f".format(exactLat)}, ${"%.4f".format(exactLon)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = MaterialTheme.shapes.small
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Save Location", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
