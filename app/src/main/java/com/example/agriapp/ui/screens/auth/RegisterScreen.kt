package com.example.agriapp.ui.screens.auth

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.core.util.KenyaLocationData
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.registerState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    var isLocating by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<String?>(null) }

    var countyExpanded by remember { mutableStateOf(false) }
    var constituencyExpanded by remember { mutableStateOf(false) }
    var wardExpanded by remember { mutableStateOf(false) }

    val selectedCounty = KenyaLocationData.counties.find { it.name == state.county }
    val availableConstituencies = selectedCounty?.constituencies ?: emptyList()
    val selectedConstituency = availableConstituencies.find { it.name == state.constituency }
    val availableWards = selectedConstituency?.wards ?: emptyList()

    @SuppressLint("MissingPermission")
    fun fetchLocation() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            gpsError = "Permission missing. Please select manually."
            return
        }

        isLocating = true
        gpsError = null
        val priority = if (fineGranted) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        try {
            fusedLocationClient.getCurrentLocation(priority, null)
                .addOnSuccessListener { location ->
                    if (location == null) {
                        gpsError = "GPS is off. Turn it on or select manually."
                        isLocating = false
                        return@addOnSuccessListener
                    }

                    scope.launch {
                        val address = reverseGeocodeAddress(context, location.latitude, location.longitude)
                        if (address != null) {
                            val detectedCounty = address.adminArea
                                ?.replace(" County", "", ignoreCase = true)
                                ?.trim()
                                .orEmpty()
                            val detectedConstituency = address.subAdminArea?.trim().orEmpty()
                            val detectedWard = (address.subLocality ?: address.thoroughfare)?.trim().orEmpty()

                            if (detectedCounty.isNotBlank()) {
                                viewModel.onRegisterLocationChanged(
                                    county = detectedCounty,
                                    constituency = detectedConstituency,
                                    ward = detectedWard,
                                    lat = location.latitude,
                                    lon = location.longitude
                                )
                            } else {
                                gpsError = "Could not detect county. Please select manually."
                            }
                        } else {
                            gpsError = "Could not resolve address. Please select manually."
                        }
                        isLocating = false
                    }
                }
                .addOnFailureListener {
                    gpsError = "Failed to get location. Select manually."
                    isLocating = false
                }
        } catch (e: SecurityException) {
            gpsError = "Permission missing."
            isLocating = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            fetchLocation()
        } else {
            gpsError = "Permission denied. Please select manually."
        }
    }

    // GPS is optional. Farmers can complete these dropdowns manually without granting location permission.

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Create Farmer Account", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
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
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Personal Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                    OutlinedTextField(
                        value = state.displayName,
                        onValueChange = viewModel::onRegisterNameChanged,
                        label = { Text("Your Full Name") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    )

                    OutlinedTextField(
                        value = state.email,
                        onValueChange = viewModel::onRegisterEmailChanged,
                        label = { Text("Email Address") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    )

                    OutlinedTextField(
                        value = state.password,
                        onValueChange = viewModel::onRegisterPasswordChanged,
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    )

                    OutlinedTextField(
                        value = state.confirmPassword,
                        onValueChange = viewModel::onRegisterConfirmChanged,
                        label = { Text("Confirm Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Your Farm Location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Choose your county, constituency and ward. GPS is optional. If you select manually, the saved coordinates are only an approximate county reference until you set your farm's exact GPS location.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        enabled = !isLocating && !state.isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Use GPS to detect my location")
                    }

                    if (isLocating) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Auto-detecting exact location...", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        gpsError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            TextButton(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retry GPS")
                            }
                        }
                    }

                    // 1. County Dropdown
                    ExposedDropdownMenuBox(expanded = countyExpanded, onExpandedChange = { countyExpanded = !countyExpanded }) {
                        OutlinedTextField(
                            value = state.county, onValueChange = {}, readOnly = true, label = { Text("County") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countyExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = MaterialTheme.shapes.small
                        )
                        ExposedDropdownMenu(expanded = countyExpanded, onDismissRequest = { countyExpanded = false }) {
                            KenyaLocationData.counties.forEach { c ->
                                DropdownMenuItem(text = { Text(c.name) }, onClick = {
                                    val coords = KenyaLocationData.getDefaultCoords(c.name) ?: (0.0 to 0.0)
                                    viewModel.onRegisterLocationChanged(c.name, "", "", coords.first, coords.second)
                                    countyExpanded = false
                                })
                            }
                        }
                    }

                    // 2. Constituency Dropdown
                    ExposedDropdownMenuBox(expanded = constituencyExpanded, onExpandedChange = { if (availableConstituencies.isNotEmpty()) constituencyExpanded = !constituencyExpanded }) {
                        OutlinedTextField(
                            value = state.constituency, onValueChange = {}, readOnly = true, label = { Text("Constituency") },
                            enabled = availableConstituencies.isNotEmpty(),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = constituencyExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = MaterialTheme.shapes.small
                        )
                        ExposedDropdownMenu(expanded = constituencyExpanded, onDismissRequest = { constituencyExpanded = false }) {
                            availableConstituencies.forEach { con ->
                                DropdownMenuItem(text = { Text(con.name) }, onClick = {
                                    viewModel.onRegisterLocationChanged(state.county, con.name, "", state.latitude, state.longitude)
                                    constituencyExpanded = false
                                })
                            }
                        }
                    }

                    // 3. Ward Dropdown
                    ExposedDropdownMenuBox(expanded = wardExpanded, onExpandedChange = { if (availableWards.isNotEmpty()) wardExpanded = !wardExpanded }) {
                        OutlinedTextField(
                            value = state.ward, onValueChange = {}, readOnly = true, label = { Text("Ward / Estate") },
                            enabled = availableWards.isNotEmpty(),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = wardExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = MaterialTheme.shapes.small
                        )
                        ExposedDropdownMenu(expanded = wardExpanded, onDismissRequest = { wardExpanded = false }) {
                            availableWards.forEach { w ->
                                DropdownMenuItem(text = { Text(w.name) }, onClick = {
                                    viewModel.onRegisterLocationChanged(state.county, state.constituency, w.name, state.latitude, state.longitude)
                                    wardExpanded = false
                                })
                            }
                        }
                    }
                }
            }

            if (state.error != null) {
                Text(state.error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = { viewModel.submitRegister(onRegisterSuccess) },
                enabled = !state.isSubmitting && state.county.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = MaterialTheme.shapes.small
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text("Create Account", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private suspend fun reverseGeocodeAddress(
    context: Context,
    latitude: Double,
    longitude: Double
): Address? = runCatching {
    val geocoder = Geocoder(context, Locale.getDefault())
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        suspendCancellableCoroutine { cont ->
            geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                }

                override fun onError(errorMessage: String?) {
                    if (cont.isActive) cont.resume(null)
                }
            })
        }
    } else {
        withContext(Dispatchers.IO) {
            @Suppress("DEPRECATION")
            geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
        }
    }
}.getOrNull()
