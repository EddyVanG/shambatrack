package com.example.agriapp.ui.screens.crops

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.core.constants.CropConstants
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.SyncStatus
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.data.repository.UserCropRepository
import com.example.agriapp.ui.components.LoadingState
import com.example.agriapp.ui.components.OfflineBanner
import com.example.agriapp.ui.theme.AgriAppTheme

@Suppress("UNUSED_PARAMETER")
@Composable
fun CropListScreen(
    onBack: () -> Unit,
    onAddCrop: () -> Unit,
    onCropClick: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    onEditCrop: (String) -> Unit = onCropClick,
    viewModel: CropViewModel = hiltViewModel()
) {
    val crops by viewModel.allUserCrops.collectAsStateWithLifecycle()
    val masterCropsById by viewModel.masterCropsById.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val listError by viewModel.listError.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(CropFilter.ALL) }
    var cropPendingDelete by remember { mutableStateOf<UserCropEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(listError) {
        val message = listError
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearListError()
        }
    }

    CropListContent(
        crops = crops,
        masterCropsById = masterCropsById,
        syncState = syncState,
        isLoading = isLoading,
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        selectedFilter = selectedFilter,
        onFilterSelected = { selectedFilter = it },
        snackbarHostState = snackbarHostState,
        onOpenDrawer = onOpenDrawer,
        onAddCrop = onAddCrop,
        onCropClick = onCropClick,
        onEditCrop = onEditCrop,
        onRequestDelete = { cropPendingDelete = it }
    )

    val pendingDelete = cropPendingDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { cropPendingDelete = null },
            title = { Text("Delete crop?") },
            text = {
                Text("Remove \"${pendingDelete.displayName}\" and its associated crop logs? This cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteUserCrop(pendingDelete.id)
                        cropPendingDelete = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { cropPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CropListContent(
    crops: List<UserCropEntity>,
    masterCropsById: Map<String, CropEntity>,
    syncState: UserSession.SyncStatus,
    isLoading: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: CropFilter,
    onFilterSelected: (CropFilter) -> Unit,
    snackbarHostState: SnackbarHostState,
    onOpenDrawer: () -> Unit,
    onAddCrop: () -> Unit,
    onCropClick: (String) -> Unit,
    onEditCrop: (String) -> Unit,
    onRequestDelete: (UserCropEntity) -> Unit
) {
    val nowMillis = System.currentTimeMillis()

    val growingCount = remember(crops, nowMillis) {
        crops.count { resolveCropLifecycleStage(it, nowMillis) == CropLifecycleStage.GROWING }
    }
    val readyCount = remember(crops, nowMillis) {
        crops.count { resolveCropLifecycleStage(it, nowMillis) == CropLifecycleStage.READY_FOR_HARVEST }
    }
    val harvestedCount = remember(crops, nowMillis) {
        crops.count { resolveCropLifecycleStage(it, nowMillis) == CropLifecycleStage.HARVESTED }
    }
    val activeCount = remember(crops) {
        crops.count { it.status.equals(UserCropRepository.STATUS_ACTIVE, ignoreCase = true) }
    }

    val filterCounts = remember(crops.size, growingCount, readyCount, harvestedCount) {
        mapOf(
            CropFilter.ALL to crops.size,
            CropFilter.GROWING to growingCount,
            CropFilter.READY to readyCount,
            CropFilter.HARVESTED to harvestedCount
        )
    }

    val filteredCrops = remember(crops, masterCropsById, searchQuery, selectedFilter, nowMillis) {
        val query = searchQuery.trim()
        crops.filter { crop ->
            val stage = resolveCropLifecycleStage(crop, nowMillis)
            val matchesFilter = when (selectedFilter) {
                CropFilter.ALL -> true
                CropFilter.GROWING -> stage == CropLifecycleStage.GROWING
                CropFilter.READY -> stage == CropLifecycleStage.READY_FOR_HARVEST
                CropFilter.HARVESTED -> stage == CropLifecycleStage.HARVESTED
            }
            if (!matchesFilter) return@filter false

            if (query.isEmpty()) return@filter true
            val masterName = masterCropsById[crop.cropId]?.name ?: CropConstants.displayName(crop.cropId)
            val masterType = masterCropsById[crop.cropId]?.type.orEmpty()
            crop.displayName.contains(query, ignoreCase = true) ||
                masterName.contains(query, ignoreCase = true) ||
                masterType.contains(query, ignoreCase = true) ||
                (crop.notes?.contains(query, ignoreCase = true) == true)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.statusBars
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (syncState == UserSession.SyncStatus.OFFLINE) {
                item(key = "offline_banner") {
                    OfflineBanner()
                }
            }

            // A. Screen header
            item(key = "crops_header") {
                CropScreenHeader(
                    syncState = syncState,
                    onOpenDrawer = onOpenDrawer,
                    onAddCrop = onAddCrop
                )
            }

            // B. Crop overview stats
            item(key = "crops_overview") {
                CropOverviewStatsRow(
                    totalCount = crops.size,
                    activeCount = activeCount,
                    readyCount = readyCount
                )
            }

            // C. Search & filtering
            if (crops.isNotEmpty()) {
                item(key = "crops_search_filters") {
                    CropSearchAndFiltersSection(
                        searchQuery = searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        selectedFilter = selectedFilter,
                        onFilterSelected = onFilterSelected,
                        filterCounts = filterCounts
                    )
                }
            }

            // D & E. Crop list / Loading / Empty state
            when {
                isLoading && crops.isEmpty() -> {
                    item(key = "crops_loading") {
                        LoadingState(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp),
                            message = "Loading your crops..."
                        )
                    }
                }

                crops.isEmpty() -> {
                    item(key = "crops_empty") {
                        CropsEmptyStateCard(onAddCrop = onAddCrop)
                    }
                }

                filteredCrops.isEmpty() -> {
                    item(key = "crops_no_matches") {
                        NoMatchingCropsCard(
                            onClearFilters = {
                                onSearchQueryChange("")
                                onFilterSelected(CropFilter.ALL)
                            }
                        )
                    }
                }

                else -> {
                    items(
                        items = filteredCrops,
                        key = { crop -> crop.id }
                    ) { crop ->
                        CropDirectoryCard(
                            crop = crop,
                            masterCrop = masterCropsById[crop.cropId],
                            onClick = { onCropClick(crop.id) },
                            onEdit = { onEditCrop(crop.id) },
                            onDelete = { onRequestDelete(crop) }
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "ShambaTrack Crops - Light")
@Composable
private fun CropListLightPreview() {
    AgriAppTheme(darkTheme = false) {
        CropListPreviewContent()
    }
}

@Preview(showBackground = true, name = "ShambaTrack Crops - Dark")
@Composable
private fun CropListDarkPreview() {
    AgriAppTheme(darkTheme = true) {
        CropListPreviewContent()
    }
}

@Preview(showBackground = true, name = "ShambaTrack Crops Empty - Light")
@Composable
private fun CropListEmptyPreview() {
    AgriAppTheme(darkTheme = false) {
        CropListContent(
            crops = emptyList(),
            masterCropsById = emptyMap(),
            syncState = UserSession.SyncStatus.SUCCESS,
            isLoading = false,
            searchQuery = "",
            onSearchQueryChange = {},
            selectedFilter = CropFilter.ALL,
            onFilterSelected = {},
            snackbarHostState = remember { SnackbarHostState() },
            onOpenDrawer = {},
            onAddCrop = {},
            onCropClick = {},
            onEditCrop = {},
            onRequestDelete = {}
        )
    }
}

@Composable
private fun CropListPreviewContent() {
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L
    val sampleMaster = mapOf(
        CropConstants.CROP_TOMATOES to CropEntity(
            id = CropConstants.CROP_TOMATOES,
            name = "Tomatoes",
            type = "fruit",
            growingDays = 75,
            idealTempMin = 18.0,
            idealTempMax = 28.0,
            idealRainfallMin = 400.0,
            idealRainfallMax = 650.0,
            soilPhMin = 6.0,
            soilPhMax = 6.8,
            spacing = "60cm x 45cm",
            seedRate = "300 g/ha"
        ),
        CropConstants.CROP_POTATOES to CropEntity(
            id = CropConstants.CROP_POTATOES,
            name = "Potatoes",
            type = "tuber",
            growingDays = 90,
            idealTempMin = 15.0,
            idealTempMax = 22.0,
            idealRainfallMin = 500.0,
            idealRainfallMax = 750.0,
            soilPhMin = 5.2,
            soilPhMax = 6.4,
            spacing = "30cm x 60cm",
            seedRate = "20 kg/acre"
        ),
        CropConstants.CROP_ONIONS to CropEntity(
            id = CropConstants.CROP_ONIONS,
            name = "Onions",
            type = "bulb",
            growingDays = 100,
            idealTempMin = 13.0,
            idealTempMax = 24.0,
            idealRainfallMin = 350.0,
            idealRainfallMax = 550.0,
            soilPhMin = 6.0,
            soilPhMax = 7.0,
            spacing = "10cm x 30cm",
            seedRate = "2 kg/acre"
        )
    )
    val sampleCrops = listOf(
        UserCropEntity(
            id = "1",
            cropId = CropConstants.CROP_TOMATOES,
            userId = "u1",
            displayName = "Greenhouse Block A",
            startDate = now - 40L * dayMs,
            expectedHarvestDate = now + 35L * dayMs,
            status = UserCropRepository.STATUS_ACTIVE,
            notes = "Drip irrigation checked twice weekly",
            syncStatus = SyncStatus.SYNCED.name
        ),
        UserCropEntity(
            id = "2",
            cropId = CropConstants.CROP_POTATOES,
            userId = "u1",
            displayName = "Highland Potatoes",
            startDate = now - 94L * dayMs,
            expectedHarvestDate = now - 4L * dayMs,
            status = UserCropRepository.STATUS_ACTIVE,
            notes = "Ready for harvesting crew",
            syncStatus = SyncStatus.PENDING.name
        ),
        UserCropEntity(
            id = "3",
            cropId = CropConstants.CROP_ONIONS,
            userId = "u1",
            displayName = "Riverbank Onions",
            startDate = now - 110L * dayMs,
            expectedHarvestDate = now - 10L * dayMs,
            status = UserCropRepository.STATUS_HARVESTED,
            syncStatus = SyncStatus.SYNCED.name
        )
    )

    CropListContent(
        crops = sampleCrops,
        masterCropsById = sampleMaster,
        syncState = UserSession.SyncStatus.SUCCESS,
        isLoading = false,
        searchQuery = "",
        onSearchQueryChange = {},
        selectedFilter = CropFilter.ALL,
        onFilterSelected = {},
        snackbarHostState = remember { SnackbarHostState() },
        onOpenDrawer = {},
        onAddCrop = {},
        onCropClick = {},
        onEditCrop = {},
        onRequestDelete = {}
    )
}
