package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AccuracyTrendPoint
import com.example.domain.AnalysisMethodId
import com.example.domain.PocketStat
import com.example.domain.ResearchSnapshot
import com.example.domain.RouletteConstants
import com.example.ui.components.AccuracyTrendLineChart
import com.example.ui.components.DualComparisonBarChart
import com.example.ui.components.EuropeanWheelChart
import com.example.ui.components.FrequencyBarChart
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.TealPrimary
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimulationAndChartsScreen(
    snapshot: ResearchSnapshot,
    strings: AppStrings,
    initialTab: Int = 0, // 0 = Simulation Lab, 1 = 10 Charts & Reports
    onBack: () -> Unit,
    onRunSimulation: (Int) -> Unit,
    onResetSimulation: () -> Unit,
    onBuildSimulationCsv: () -> String,
    onWritePdf: suspend (OutputStream) -> Boolean,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var selectedSampleSize by remember { mutableIntStateOf(1_000) }
    val sampleOptions = listOf(100, 500, 1_000, 5_000, 10_000, 25_000)

    val simExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(onBuildSimulationCsv().toByteArray(Charsets.UTF_8))
            }
            onNotify("Exported Simulation CSV Report")
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val ok = context.contentResolver.openOutputStream(uri)?.use { out ->
                    onWritePdf(out)
                } ?: false
                onNotify(if (ok) "PDF Report exported" else "Failed to export PDF")
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("sim_charts_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (selectedTab == 0) "SIMULATION LAB" else "10 CHARTS & VISUAL REPORTS",
                style = MaterialTheme.typography.titleLarge,
                color = TealPrimary
            )
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Simulation Lab") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("10 Visual Charts") }
            )
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Educational Monte Carlo Simulator", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                                Text(
                                    text = "Generates independent uniform European Roulette outcomes (0–36). Simulation never produces betting recommendations or next-spin predictions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    sampleOptions.forEach { n ->
                                        FilterChip(
                                            selected = selectedSampleSize == n,
                                            onClick = { selectedSampleSize = n },
                                            label = { Text("$n") }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onRunSimulation(selectedSampleSize) },
                                        modifier = Modifier.weight(1.4f).testTag("sim_run_button")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.runSimulationButton)
                                    }
                                    OutlinedButton(
                                        onClick = onResetSimulation,
                                        modifier = Modifier.weight(0.8f).testTag("sim_reset_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.resetSimulationButton)
                                    }
                                }
                            }
                        }
                    }

                    val sim = snapshot.latestSimulation
                    if (sim == null) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Text(
                                    text = "Select a sample size and tap Run Independent Simulation to examine random convergence toward 1/37 (2.7027%).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Simulation Summary (N = ${sim.sampleSize})", style = MaterialTheme.typography.titleMedium, color = TealPrimary)
                                    Text(
                                        text = "Chi-Square (df=36): ${String.format(Locale.US, "%.2f", sim.chiSquare)} • Max Pocket Deviation: ±${String.format(Locale.US, "%.2f%%", sim.maxDeviationPct)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldAccent
                                    )
                                    val redPct = sim.redCount * 100.0 / sim.sampleSize
                                    val blackPct = sim.blackCount * 100.0 / sim.sampleSize
                                    val zeroPct = sim.zeroCount * 100.0 / sim.sampleSize
                                    Text(
                                        text = "Red: ${String.format(Locale.US, "%.2f%%", redPct)} (Theo 48.65%) • Black: ${String.format(Locale.US, "%.2f%%", blackPct)} • Zero: ${String.format(Locale.US, "%.2f%%", zeroPct)} (Theo 2.70%)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    val simStats = (0..36).map { n ->
                                        PocketStat(
                                            number = n,
                                            count = sim.pocketCounts[n],
                                            observedPct = sim.pocketObservedPcts[n],
                                            theoreticalPct = RouletteConstants.SINGLE_POCKET_PROB * 100.0,
                                            currentGap = 0,
                                            maxGap = 0,
                                            zScore = 0.0
                                        )
                                    }
                                    FrequencyBarChart(pocketStats = simStats)
                                    OutlinedButton(
                                        onClick = { simExportLauncher.launch("simulation_${sim.sampleSize}.csv") },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.exportSimulationButton)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // 10 Charts & Visual Reports
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Button(
                            onClick = { pdfLauncher.launch("research_flash_10_charts.pdf") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.exportPdfButton)
                        }
                    }

                    // 1. 0-36 Frequency Bar Chart
                    item {
                        ChartCard("1. 0–36 Pocket Frequency Bar Chart") {
                            FrequencyBarChart(pocketStats = snapshot.pocketStats)
                        }
                    }

                    // 2. European Wheel Distribution Chart
                    item {
                        ChartCard("2. European Wheel Distribution Chart") {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                EuropeanWheelChart(
                                    pocketStats = snapshot.pocketStats,
                                    highlightedNumbers = snapshot.nextProbableNine.map { it.number }.toSet()
                                )
                            }
                        }
                    }

                    // 3. Dozen Distribution Chart
                    item {
                        val d1 = snapshot.methodDetails[AnalysisMethodId.FIRST_DOZEN]?.categories?.firstOrNull()
                        val d2 = snapshot.methodDetails[AnalysisMethodId.SECOND_DOZEN]?.categories?.firstOrNull()
                        val d3 = snapshot.methodDetails[AnalysisMethodId.THIRD_DOZEN]?.categories?.firstOrNull()
                        val z = snapshot.methodDetails[AnalysisMethodId.RED_BLACK]?.categories?.getOrNull(2)
                        ChartCard("3. Dozen Distribution Chart") {
                            DualComparisonBarChart(
                                labels = listOf("1st (1-12)", "2nd (13-24)", "3rd (25-36)", "Zero"),
                                observedValues = listOf(d1?.observedPct ?: 0.0, d2?.observedPct ?: 0.0, d3?.observedPct ?: 0.0, z?.observedPct ?: 0.0),
                                theoreticalValues = listOf(32.43, 32.43, 32.43, 2.70)
                            )
                        }
                    }

                    // 4. Red/Black Chart
                    item {
                        val rb = snapshot.methodDetails[AnalysisMethodId.RED_BLACK]
                        ChartCard("4. Red / Black / Zero Chart") {
                            DualComparisonBarChart(
                                labels = rb?.chartLabels ?: listOf("Red", "Black", "Zero"),
                                observedValues = rb?.chartObservedValues ?: listOf(0.0, 0.0, 0.0),
                                theoreticalValues = rb?.chartTheoreticalValues ?: listOf(48.65, 48.65, 2.70)
                            )
                        }
                    }

                    // 5. Even/Odd Chart
                    item {
                        val eo = snapshot.methodDetails[AnalysisMethodId.EVEN_ODD]
                        ChartCard("5. Even / Odd / Zero Chart") {
                            DualComparisonBarChart(
                                labels = eo?.chartLabels ?: listOf("Even", "Odd", "Zero"),
                                observedValues = eo?.chartObservedValues ?: listOf(0.0, 0.0, 0.0),
                                theoreticalValues = eo?.chartTheoreticalValues ?: listOf(48.65, 48.65, 2.70)
                            )
                        }
                    }

                    // 6. High/Low Chart
                    item {
                        val hl = snapshot.methodDetails[AnalysisMethodId.HIGH_LOW]
                        ChartCard("6. High / Low / Zero Chart") {
                            DualComparisonBarChart(
                                labels = hl?.chartLabels ?: listOf("Low", "High", "Zero"),
                                observedValues = hl?.chartObservedValues ?: listOf(0.0, 0.0, 0.0),
                                theoreticalValues = hl?.chartTheoreticalValues ?: listOf(48.65, 48.65, 2.70)
                            )
                        }
                    }

                    // 7. Gap Distribution Chart
                    item {
                        val gap = snapshot.methodDetails[AnalysisMethodId.GAP]
                        ChartCard("7. Top Current Gap Distribution Chart (Spins Since Last Seen)") {
                            DualComparisonBarChart(
                                labels = gap?.chartLabels ?: emptyList(),
                                observedValues = gap?.chartObservedValues ?: emptyList(),
                                theoreticalValues = gap?.chartTheoreticalValues ?: emptyList()
                            )
                        }
                    }

                    // 8. Historical Trend Chart (Cumulative Red % convergence)
                    item {
                        val redCell = snapshot.probabilityCells.getOrNull(2)
                        val trendPts = remember(snapshot.totalSpins, redCell?.observedPct) {
                            if (snapshot.totalSpins == 0) emptyList()
                            else listOf(
                                AccuracyTrendPoint(1, redCell?.observedPct ?: 0.0, 48.65, System.currentTimeMillis())
                            )
                        }
                        ChartCard("8. Historical Trend Summary (Red Share vs 48.65% Baseline)") {
                            AccuracyTrendLineChart(points = trendPts)
                        }
                    }

                    // 9. Accuracy Over Time Chart
                    item {
                        ChartCard("9. Accuracy Over Time Chart") {
                            AccuracyTrendLineChart(points = snapshot.accuracySummary.trendPoints)
                        }
                    }

                    // 10. Theoretical vs Observed Probability Chart
                    item {
                        val cells = snapshot.probabilityCells
                        ChartCard("10. Theoretical vs. Observed Probability (All 9 Categories)") {
                            DualComparisonBarChart(
                                labels = cells.map { it.title.take(6) },
                                observedValues = cells.map { it.observedPct },
                                theoreticalValues = cells.map { it.theoreticalPct }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = GoldAccent)
            content()
        }
    }
}
