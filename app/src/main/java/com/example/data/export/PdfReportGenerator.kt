package com.example.data.export

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.domain.AnalysisMethodId
import com.example.domain.ResearchSnapshot
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    fun generateReport(snapshot: ResearchSnapshot, outputStream: OutputStream) {
        val doc = PdfDocument()
        val pageWidth = 595 // A4 width in points
        val pageHeight = 842

        val titlePaint = Paint().apply {
            color = Color.rgb(11, 19, 43)
            textSize = 18f
            isFakeBoldText = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(15, 118, 110)
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9f
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 48f

        fun newPageIfNeeded(requiredSpace: Float = 24f) {
            if (y + requiredSpace > pageHeight - 48f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
        }

        fun drawLine(text: String, paint: Paint = bodyPaint, step: Float = 15f) {
            newPageIfNeeded(step)
            canvas.drawText(text, 40f, y, paint)
            y += step
        }

        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val updatedStr = snapshot.lastUpdatedTimestamp?.let { sdf.format(Date(it)) } ?: "N/A"

        drawLine("RESEARCH FLASH AI — STATISTICAL REPORT (v3.0)", titlePaint, 22f)
        drawLine("European Roulette (0–36) Historical Research & Probability Calculator", mutedPaint, 16f)
        drawLine("Independence Notice: Spins are independent random trials (1/37 = 2.7027%). No winning guarantee.", mutedPaint, 22f)

        drawLine("1. DATASET SUMMARY", sectionPaint, 18f)
        drawLine("Total Spins: ${snapshot.totalSpins} | Unique Pockets: ${snapshot.uniqueNumbersCount}/37 | Dataset v${snapshot.datasetVersion}")
        drawLine("Last Updated: $updatedStr | Overall Chi-Square (df=36): ${String.format(Locale.US, "%.2f", snapshot.chiSquareOverall)}")
        y += 8f

        drawLine("2. HISTORICAL RESEARCH FLASH WINDOW (9 CELLS)", sectionPaint, 18f)
        snapshot.flashCells.forEach { cell ->
            drawLine("• ${cell.title}: ${cell.primaryMetric} (${cell.distributionSummary}) [N=${cell.sampleSize}]")
        }
        y += 8f

        drawLine("3. NINE-CELL PROBABILITY & SIMULATION COMPARISON", sectionPaint, 18f)
        snapshot.probabilityCells.forEach { cell ->
            val simText = cell.simulationPct?.let { " | Sim=${String.format(Locale.US, "%.2f", it)}%" } ?: ""
            drawLine("• ${cell.title}: Theo=${String.format(Locale.US, "%.2f", cell.theoreticalPct)}% | Obs=${String.format(Locale.US, "%.2f", cell.observedPct)}% (Δ=${String.format(Locale.US, "%+.2f", cell.deltaPct)}%)$simText")
        }
        y += 8f

        drawLine("4. FIFTEEN HISTORICAL ANALYSIS METHODS", sectionPaint, 18f)
        AnalysisMethodId.entries.forEach { id ->
            val detail = snapshot.methodDetails[id]
            if (detail != null) {
                val topRow = detail.categories.firstOrNull()
                val summary = topRow?.let { "${it.label}: ${String.format(Locale.US, "%.2f", it.observedPct)}%" } ?: "N/A"
                drawLine("• ${detail.title} (N=${detail.sampleSize}) — $summary")
            }
        }
        y += 8f

        drawLine("5. ACCURACY TEST LAB SUMMARY", sectionPaint, 18f)
        val acc = snapshot.accuracySummary
        val accStr = acc.accuracyPct?.let { String.format(Locale.US, "%.2f%%", it) } ?: "Not Evaluated"
        drawLine("Completed Tests: ${acc.totalCompletedTests} | Correct: ${acc.correctCount} | Accuracy: $accStr")
        drawLine("95% Wilson CI: [${String.format(Locale.US, "%.2f", acc.ciLowerPct)}%, ${String.format(Locale.US, "%.2f", acc.ciUpperPct)}%] | Baseline: ${String.format(Locale.US, "%.2f", acc.baselinePct)}%")
        y += 8f

        drawLine("6. 9 HISTORICAL CANDIDATE NUMBERS (RESEARCH SUMMARY ONLY)", sectionPaint, 18f)
        drawLine("Numbers: ${snapshot.nextProbableNine.joinToString(", ") { "#${it.number} (${it.primarySignal})" }}")

        doc.finishPage(page)
        doc.writeTo(outputStream)
        doc.close()
    }
}
