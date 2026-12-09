package com.example.agriapp.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.agriapp.core.constants.CropConstants
import com.example.agriapp.core.util.RegionData
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.ScheduledTaskEntity
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.data.repository.ReportRepository
import com.example.agriapp.domain.model.WeatherDay
import com.example.agriapp.domain.model.WeatherSnapshot
import com.example.agriapp.ui.screens.weather.WeatherUiState
import com.example.agriapp.ui.screens.weather.WeatherViewModel
import com.example.agriapp.ui.theme.AgriAppTheme
import kotlinx.coroutines.launch
import java.util.Locale

private enum class QuickLogAction {
    COST,
    SALE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToCropDetail: (String) -> Unit,
    onAddCrop: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenCrops: () -> Unit,
    onOpenTasks: () -> Unit,
    onAddTask: () -> Unit,
    onOpenPrices: () -> Unit,
    onOpenReports: () -> Unit,
    onLogCost: (String) -> Unit,
    onLogSale: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    weatherViewModel: WeatherViewModel = hiltViewModel()
) {
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val region by viewModel.region.collectAsStateWithLifecycle()
    val isCropsLoading by viewModel.isCropsLoading.collectAsStateWithLifecycle()
    val activeCrops by viewModel.activeCrops.collectAsStateWithLifecycle()
    val allUserCrops by viewModel.allUserCrops.collectAsStateWithLifecycle()
    val cropNamesById by viewModel.cropNamesById.collectAsStateWithLifecycle()
    val masterCropsById by viewModel.masterCropsById.collectAsStateWithLifecycle()
    val upcomingTasks by viewModel.upcomingTasks.collectAsStateWithLifecycle()
    val farmTotals by viewModel.farmTotals.collectAsStateWithLifecycle()
    val marketPriceItems by viewModel.marketPriceItems.collectAsStateWithLifecycle()
    val weatherState by weatherViewModel.state.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingQuickAction by remember { mutableStateOf<QuickLogAction?>(null) }

    val selectableCrops = remember(activeCrops, allUserCrops) {
        activeCrops.ifEmpty { allUserCrops }
    }

    fun triggerQuickLog(action: QuickLogAction) {
        when {
            selectableCrops.isEmpty() -> {
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = "Add a crop first to record expenses or sales.",
                        actionLabel = "Add Crop",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onAddCrop()
                    }
                }
            }
            selectableCrops.size == 1 -> {
                val cropId = selectableCrops.first().id
                when (action) {
                    QuickLogAction.COST -> onLogCost(cropId)
                    QuickLogAction.SALE -> onLogSale(cropId)
                }
            }
            else -> {
                pendingQuickAction = action
            }
        }
    }

    HomeDashboardContent(
        userEmail = userEmail,
        region = region,
        syncState = syncState,
        farmTotals = farmTotals,
        weatherState = weatherState,
        activeCrops = activeCrops,
        isCropsLoading = isCropsLoading,
        masterCropsById = masterCropsById,
        upcomingTasks = upcomingTasks,
        cropNamesById = cropNamesById,
        marketPriceItems = marketPriceItems,
        snackbarHostState = snackbarHostState,
        onOpenDrawer = onOpenDrawer,
        onAddCrop = onAddCrop,
        onRecordExpense = { triggerQuickLog(QuickLogAction.COST) },
        onRecordSale = { triggerQuickLog(QuickLogAction.SALE) },
        onOpenReports = onOpenReports,
        onOpenWeather = onOpenWeather,
        onRetryWeather = weatherViewModel::refreshWeather,
        onOpenCrops = onOpenCrops,
        onNavigateToCropDetail = onNavigateToCropDetail,
        onOpenTasks = onOpenTasks,
        onAddTask = onAddTask,
        onOpenPrices = onOpenPrices
    )

    val activeAction = pendingQuickAction
    if (activeAction != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { pendingQuickAction = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            QuickActionCropPickerSheet(
                action = activeAction,
                crops = selectableCrops,
                masterCropsById = masterCropsById,
                onSelectCrop = { selectedCropId ->
                    pendingQuickAction = null
                    when (activeAction) {
                        QuickLogAction.COST -> onLogCost(selectedCropId)
                        QuickLogAction.SALE -> onLogSale(selectedCropId)
                    }
                }
            )
        }
    }
}

@Composable
private fun HomeDashboardContent(
    userEmail: String?,
    region: RegionData,
    syncState: UserSession.SyncStatus,
    farmTotals: ReportRepository.FarmTotals,
    weatherState: WeatherUiState,
    activeCrops: List<UserCropEntity>,
    isCropsLoading: Boolean,
    masterCropsById: Map<String, CropEntity>,
    upcomingTasks: List<ScheduledTaskEntity>,
    cropNamesById: Map<String, String>,
    marketPriceItems: List<HomeMarketPriceItem>,
    snackbarHostState: SnackbarHostState,
    onOpenDrawer: () -> Unit,
    onAddCrop: () -> Unit,
    onRecordExpense: () -> Unit,
    onRecordSale: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenWeather: () -> Unit,
    onRetryWeather: () -> Unit,
    onOpenCrops: () -> Unit,
    onNavigateToCropDetail: (String) -> Unit,
    onOpenTasks: () -> Unit,
    onAddTask: () -> Unit,
    onOpenPrices: () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // A. Header & greeting
            item(key = "header") {
                ShambaTrackHeader(
                    userEmail = userEmail,
                    region = region,
                    syncState = syncState,
                    onOpenDrawer = onOpenDrawer
                )
            }

            // B. Farm overview / financial summary
            item(key = "financial_hero") {
                FarmFinancialHeroCard(
                    totals = farmTotals,
                    onOpenReports = onOpenReports
                )
            }

            // C. Quick actions
            item(key = "quick_actions") {
                QuickActionsRow(
                    onAddCrop = onAddCrop,
                    onRecordExpense = onRecordExpense,
                    onRecordSale = onRecordSale,
                    onViewReports = onOpenReports
                )
            }

            // D. Weather overview
            item(key = "weather") {
                HomeWeatherCard(
                    weatherState = weatherState,
                    onViewForecast = onOpenWeather,
                    onRetry = onRetryWeather
                )
            }

            // E. My crops
            item(key = "crops_header") {
                SectionTitleRow(
                    title = "My Crops",
                    actionLabel = "View all",
                    onActionClick = onOpenCrops,
                    badgeCount = activeCrops.size
                )
            }

            item(key = "crops_carousel") {
                MyCropsCarousel(
                    crops = activeCrops,
                    masterCropsById = masterCropsById,
                    isLoading = isCropsLoading,
                    onCropClick = onNavigateToCropDetail,
                    onAddCrop = onAddCrop
                )
            }

            // F. Upcoming activities
            item(key = "tasks_header") {
                SectionTitleRow(
                    title = "Upcoming Activities",
                    actionLabel = "View all tasks",
                    onActionClick = onOpenTasks
                )
            }

            if (upcomingTasks.isEmpty()) {
                item(key = "tasks_empty") {
                    EmptyTasksCard(onAddTask = onAddTask)
                }
            } else {
                items(
                    items = upcomingTasks.take(4),
                    key = { task -> "task_${task.id}" }
                ) { task ->
                    ActivityTaskCard(
                        task = task,
                        cropName = cropNamesById[task.userCropId],
                        onClick = onOpenTasks
                    )
                }
            }

            // G. Market prices
            item(key = "prices_header") {
                SectionTitleRow(
                    title = "Market Prices",
                    actionLabel = "View market prices",
                    onActionClick = onOpenPrices
                )
            }

            item(key = "prices_card") {
                MarketPricesCard(
                    items = marketPriceItems.take(4),
                    onViewPrices = onOpenPrices
                )
            }
        }
    }
}

@Composable
private fun QuickActionCropPickerSheet(
    action: QuickLogAction,
    crops: List<UserCropEntity>,
    masterCropsById: Map<String, CropEntity>,
    onSelectCrop: (String) -> Unit
) {
    val title = when (action) {
        QuickLogAction.COST -> "Record expense"
        QuickLogAction.SALE -> "Record sale"
    }
    val subtitle = when (action) {
        QuickLogAction.COST -> "Select which crop to log this expense against."
        QuickLogAction.SALE -> "Select which crop to log this sale against."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(items = crops, key = { crop -> crop.id }) { crop ->
                val cropType = masterCropsById[crop.cropId]?.name
                    ?: CropConstants.displayName(crop.cropId)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCrop(crop.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Grass,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = crop.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$cropType • ${crop.status.lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "ShambaTrack Home - Light")
@Composable
private fun HomeScreenLightPreview() {
    AgriAppTheme(darkTheme = false) {
        HomeDashboardPreviewContent()
    }
}

@Preview(showBackground = true, name = "ShambaTrack Home - Dark")
@Composable
private fun HomeScreenDarkPreview() {
    AgriAppTheme(darkTheme = true) {
        HomeDashboardPreviewContent()
    }
}

@Composable
private fun HomeDashboardPreviewContent() {
    val now = System.currentTimeMillis()
    val sampleCrops = listOf(
        UserCropEntity(
            id = "uc1",
            cropId = "maize",
            userId = "preview-user",
            displayName = "Maize Block A",
            startDate = now - 35L * 86_400_000L,
            expectedHarvestDate = now + 85L * 86_400_000L,
            status = "ACTIVE"
        ),
        UserCropEntity(
            id = "uc2",
            cropId = "tomatoes",
            userId = "preview-user",
            displayName = "Greenhouse Tomatoes",
            startDate = now - 22L * 86_400_000L,
            expectedHarvestDate = now + 53L * 86_400_000L,
            status = "ACTIVE"
        )
    )
    val sampleMasterCrops = mapOf(
        "maize" to CropEntity(
            id = "maize",
            name = "Maize",
            type = "cereal",
            growingDays = 120,
            idealTempMin = 18.0,
            idealTempMax = 30.0,
            idealRainfallMin = 500.0,
            idealRainfallMax = 900.0,
            soilPhMin = 5.5,
            soilPhMax = 7.0,
            spacing = "75cm x 30cm",
            seedRate = "25 kg/ha"
        ),
        "tomatoes" to CropEntity(
            id = "tomatoes",
            name = "Tomatoes",
            type = "vegetable",
            growingDays = 75,
            idealTempMin = 18.0,
            idealTempMax = 28.0,
            idealRainfallMin = 400.0,
            idealRainfallMax = 650.0,
            soilPhMin = 6.0,
            soilPhMax = 6.8,
            spacing = "60cm x 45cm",
            seedRate = "300 g/ha"
        )
    )
    val sampleTasks = listOf(
        ScheduledTaskEntity(
            id = "t1",
            userCropId = "uc1",
            taskName = "Top-dress fertilizer application",
            description = "Apply CAN",
            dueDate = now + 86_400_000L,
            isCompleted = false
        ),
        ScheduledTaskEntity(
            id = "t2",
            userCropId = "uc2",
            taskName = "Inspect drip lines",
            description = "Check pressure",
            dueDate = now - 86_400_000L,
            isCompleted = false
        )
    )
    val samplePrices = listOf(
        HomeMarketPriceItem(
            cropId = "maize",
            cropName = "Maize",
            averagePrice = 54.0,
            unit = "kg",
            priceType = "ACTUAL",
            percentChange = 4.2,
            isTrendUp = true
        ),
        HomeMarketPriceItem(
            cropId = "tomatoes",
            cropName = "Tomatoes",
            averagePrice = 85.0,
            unit = "kg",
            priceType = "PREDICTED",
            percentChange = -2.1,
            isTrendUp = false
        )
    )

    HomeDashboardContent(
        userEmail = "farmer@shambatrack.ke",
        region = RegionData(name = "Nakuru, Kenya", lat = -0.3031, lon = 36.0800),
        syncState = UserSession.SyncStatus.SUCCESS,
        farmTotals = ReportRepository.FarmTotals(
            totalCost = 42_500.0,
            totalRevenue = 128_000.0,
            netProfit = 85_500.0
        ),
        weatherState = WeatherUiState(
            isLoading = false,
            locationName = "Nakuru, Kenya",
            snapshot = WeatherSnapshot(
                regionKey = "Nakuru, Kenya",
                latitude = -0.3031,
                longitude = 36.0800,
                currentTemp = 24.0,
                currentWind = 14.0,
                currentHumidity = 62,
                currentCode = 2,
                days = listOf(
                    WeatherDay(
                        dateIso = "2026-12-07",
                        tempMin = 14.0,
                        tempMax = 26.0,
                        rainfallMm = 2.0,
                        rainProbability = 35,
                        windSpeedKmh = 14.0,
                        uvIndex = 6.0,
                        humidity = 62,
                        weatherCode = 2
                    )
                ),
                fetchedAt = now,
                expiresAt = now + 3_600_000L
            )
        ),
        activeCrops = sampleCrops,
        isCropsLoading = false,
        masterCropsById = sampleMasterCrops,
        upcomingTasks = sampleTasks,
        cropNamesById = mapOf("uc1" to "Maize Block A", "uc2" to "Greenhouse Tomatoes"),
        marketPriceItems = samplePrices,
        snackbarHostState = remember { SnackbarHostState() },
        onOpenDrawer = {},
        onAddCrop = {},
        onRecordExpense = {},
        onRecordSale = {},
        onOpenReports = {},
        onOpenWeather = {},
        onRetryWeather = {},
        onOpenCrops = {},
        onNavigateToCropDetail = {},
        onOpenTasks = {},
        onAddTask = {},
        onOpenPrices = {}
    )
}
