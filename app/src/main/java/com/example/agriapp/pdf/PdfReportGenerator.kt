package com.example.agriapp.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.agriapp.core.extensions.toDisplayDate
import com.example.agriapp.core.extensions.toKes
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class PdfLineItem(
    val label: String,
    val detail: String,
    val amount: Double
)

data class PdfSection(
    val title: String,
    val items: List<PdfLineItem>
)

data class PdfReportData(
    val reportTitle: String,
    val subtitle: String,
    val generatedAt: Long,
    val cropName: String,
    val plantedDate: Long?,
    val harvestDate: Long?,
    val totalCost: Double,
    val totalRevenue: Double,
    val netProfit: Double,
    val costSections: List<PdfSection>,
    val salesSections: List<PdfSection>
)

@Singleton
class PdfReportGenerator @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val pageWidth = 595   // A4 at 72 dpi
    private val pageHeight = 842
    private val margin = 40f
    private val lineHeight = 18f

    // ---- Paints ----
    private val titlePaint = Paint().apply {
        color = Color.BLACK
        textSize = 20f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }
    private val subtitlePaint = Paint().apply {
        color = Color.DKGRAY
        textSize = 11f
        isAntiAlias = true
    }
    private val headingPaint = Paint().apply {
        color = Color.rgb(46, 125, 50)   // green
        textSize = 14f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }
    private val bodyPaint = Paint().apply {
        color = Color.BLACK
        textSize = 11f
        isAntiAlias = true
    }
    private val amountPaint = Paint().apply {
        color = Color.BLACK
        textSize = 11f
        textAlign = Paint.Align.RIGHT
        isAntiAlias = true
    }
    private val dividerPaint = Paint().apply {
        color = Color.LTGRAY
        strokeWidth = 1f
    }
    private val profitGreenPaint = Paint().apply {
        color = Color.rgb(46, 125, 50)
        textSize = 16f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
        isAntiAlias = true
    }
    private val profitRedPaint = Paint().apply {
        color = Color.rgb(186, 26, 26)
        textSize = 16f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
        isAntiAlias = true
    }

    /**
     * Generates the PDF and returns the File.
     * Saved to: app-external-files/reports/<filename>.pdf
     */
    fun generate(data: PdfReportData): File {
        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        var canvas = page.canvas
        var y = margin

        fun newPageIfNeeded(needed: Float) {
            if (y + needed > pageHeight - margin) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                )
                canvas = page.canvas
                y = margin
                // Small header on continuation pages
                canvas.drawText(data.reportTitle, margin, y, subtitlePaint)
                y += lineHeight
            }
        }

        // ---- Header ----
        canvas.drawText(data.reportTitle, margin, y, titlePaint)
        y += 26f
        canvas.drawText(data.subtitle, margin, y, subtitlePaint)
        y += 14f
        canvas.drawText(
            "Generated: ${data.generatedAt.toDisplayDate()}",
            margin, y, subtitlePaint
        )
        y += 24f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 20f

        // ---- Crop info block ----
        canvas.drawText("Crop: ${data.cropName}", margin, y, bodyPaint)
        y += lineHeight
        data.plantedDate?.let {
            canvas.drawText("Planted: ${it.toDisplayDate()}", margin, y, bodyPaint)
            y += lineHeight
        }
        data.harvestDate?.let {
            canvas.drawText("Expected harvest: ${it.toDisplayDate()}", margin, y, bodyPaint)
            y += lineHeight
        }
        y += 8f

        // ---- Summary box ----
        canvas.drawText("Financial Summary", margin, y, headingPaint)
        y += 20f

        drawSummaryLine(canvas, "Total Costs", data.totalCost, y, false)
        y += lineHeight
        drawSummaryLine(canvas, "Total Revenue", data.totalRevenue, y, false)
        y += lineHeight
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f
        drawSummaryLine(canvas, "Net Profit", data.netProfit, y, true)
        y += 28f

        // ---- Cost breakdown ----
        canvas.drawText("Cost Breakdown", margin, y, headingPaint)
        y += 20f
        if (data.costSections.isEmpty()) {
            canvas.drawText("No costs logged.", margin, y, bodyPaint)
            y += lineHeight
        } else {
            data.costSections.forEach { section ->
                newPageIfNeeded(lineHeight * 2)
                canvas.drawText(section.title, margin, y, bodyPaint)
                y += lineHeight
                section.items.forEach { item ->
                    newPageIfNeeded(lineHeight)
                    val leftText = "  • ${item.label} (${item.detail})"
                    canvas.drawText(leftText, margin, y, bodyPaint)
                    canvas.drawText(item.amount.toKes(), pageWidth - margin, y, amountPaint)
                    y += lineHeight
                }
                y += 6f
            }
        }

        y += 12f
        newPageIfNeeded(lineHeight * 2)
        canvas.drawText("Sales Log", margin, y, headingPaint)
        y += 20f
        if (data.salesSections.isEmpty()) {
            canvas.drawText("No sales logged.", margin, y, bodyPaint)
            y += lineHeight
        } else {
            data.salesSections.forEach { section ->
                newPageIfNeeded(lineHeight * 2)
                canvas.drawText(section.title, margin, y, bodyPaint)
                y += lineHeight
                section.items.forEach { item ->
                    newPageIfNeeded(lineHeight)
                    val leftText = "  • ${item.label} — ${item.detail}"
                    canvas.drawText(leftText, margin, y, bodyPaint)
                    canvas.drawText(item.amount.toKes(), pageWidth - margin, y, amountPaint)
                    y += lineHeight
                }
                y += 6f
            }
        }

        // ---- Footer ----
        y += 20f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f
        canvas.drawText(
            "Generated by AgriApp — offline farm record keeping for smallholder farmers",
            margin, y, subtitlePaint
        )

        document.finishPage(page)

        // ---- Write file ----
        val reportsDir = File(context.getExternalFilesDir(null), "reports").apply {
            if (!exists()) mkdirs()
        }
        val timestamp = System.currentTimeMillis()
        val filename = "AgriApp_${data.cropName.replace(" ", "_")}_$timestamp.pdf"
        val outFile = File(reportsDir, filename)

        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()

        return outFile
    }

    private fun drawSummaryLine(
        canvas: Canvas,
        label: String,
        amount: Double,
        y: Float,
        highlight: Boolean
    ) {
        canvas.drawText(label, margin, y, bodyPaint)
        val paint = when {
            !highlight -> amountPaint
            amount >= 0 -> profitGreenPaint
            else -> profitRedPaint
        }
        canvas.drawText(amount.toKes(), pageWidth - margin, y, paint)
    }
}