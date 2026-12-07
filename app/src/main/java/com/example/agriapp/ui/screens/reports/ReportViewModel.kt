package com.example.agriapp.ui.screens.reports

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.constants.CategoryConstants
import com.example.agriapp.core.extensions.toDisplayDate
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.dao.CropProfit
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.data.repository.ActivityRepository
import com.example.agriapp.data.repository.CropRepository
import com.example.agriapp.data.repository.ReportRepository
import com.example.agriapp.data.repository.SaleRepository
import com.example.agriapp.data.repository.UserCropRepository
import com.example.agriapp.pdf.PdfLineItem
import com.example.agriapp.pdf.PdfReportData
import com.example.agriapp.pdf.PdfReportGenerator
import com.example.agriapp.pdf.PdfSection
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class ReportUiMessage(
    val text: String,
    val isError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val reportRepo: ReportRepository,
    private val userCropRepo: UserCropRepository,
    private val cropRepo: CropRepository,
    private val activityRepo: ActivityRepository,
    private val saleRepo: SaleRepository,
    private val pdfGenerator: PdfReportGenerator,
    private val userSession: UserSession
) : ViewModel() {

    val allCrops: StateFlow<List<UserCropEntity>> =
        userSession.userId
            .flatMapLatest { _ -> userCropRepo.getUserCrops() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val farmTotals: StateFlow<ReportRepository.FarmTotals> =
        userSession.userId
            .flatMapLatest { _ -> reportRepo.getFarmTotals() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                ReportRepository.FarmTotals(0.0, 0.0, 0.0)
            )

    val profitComparison: StateFlow<List<CropProfit>> =
        userSession.userId
            .flatMapLatest { _ -> reportRepo.compareAllCrops() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _pdfState = MutableStateFlow<ReportUiMessage?>(null)
    val pdfState: StateFlow<ReportUiMessage?> = _pdfState.asStateFlow()

    fun clearPdfState() {
        _pdfState.value = null
    }

    /**
     * Generate PDF for a single crop, then launch the share intent.
     */
    fun exportCropPdf(userCropId: String) {
        viewModelScope.launch {
            try {
                _pdfState.value = ReportUiMessage("Generating PDF...")

                val userCrop = userCropRepo.getUserCrop(userCropId)
                    ?: throw IllegalStateException("Crop not found")

                // Snapshot the current flows on IO dispatcher
                val activities = withContext(Dispatchers.IO) {
                    activityRepo.getActivities(userCropId).first()
                }
                val sales = withContext(Dispatchers.IO) {
                    saleRepo.getSales(userCropId).first()
                }

                val totalCost = activities.sumOf { it.cost }
                val totalRevenue = sales.sumOf { it.totalAmount }

                // Group activities by category
                val costSections = activities
                    .groupBy { it.category }
                    .map { (category, list) ->
                        PdfSection(
                            title = CategoryConstants.categoryDisplayName(category),
                            items = list.map { a ->
                                PdfLineItem(
                                    label = a.activityName,
                                    detail = a.date.toDisplayDate(),
                                    amount = a.cost
                                )
                            }
                        )
                    }

                val salesSections: List<PdfSection> =
                    if (sales.isEmpty()) emptyList()
                    else listOf(
                        PdfSection(
                            title = "All Sales",
                            items = sales.map { s ->
                                PdfLineItem(
                                    label = "${s.quantity} ${s.unit} @ ${s.pricePerUnit}",
                                    detail = s.date.toDisplayDate() +
                                            (s.buyer?.let { buyer -> " ($buyer)" } ?: ""),
                                    amount = s.totalAmount
                                )
                            }
                        )
                    )

                val data = PdfReportData(
                    reportTitle = "AgriApp Crop Report",
                    subtitle = "Farmer: ${userSession.email.value ?: "Local Farmer"}",
                    generatedAt = System.currentTimeMillis(),
                    cropName = userCrop.displayName,
                    plantedDate = userCrop.startDate,
                    harvestDate = userCrop.expectedHarvestDate,
                    totalCost = totalCost,
                    totalRevenue = totalRevenue,
                    netProfit = totalRevenue - totalCost,
                    costSections = costSections,
                    salesSections = salesSections
                )

                val file: File = withContext(Dispatchers.IO) {
                    pdfGenerator.generate(data)
                }

                _pdfState.value = ReportUiMessage("PDF ready: ${file.name}")
                sharePdf(file)
            } catch (t: Throwable) {
                _pdfState.value = ReportUiMessage(
                    text = "Failed: ${t.message ?: "unknown error"}",
                    isError = true
                )
            }
        }
    }

    private fun sharePdf(file: File) {
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "AgriApp Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Share report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(chooser)
    }
}