package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AnalysisMethodDetail
import com.example.domain.AnalysisMethodId
import com.example.domain.ResearchSnapshot
import com.example.ui.components.DualComparisonBarChart
import com.example.ui.components.PocketBadge
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.TealPrimary
import java.util.Locale

@Composable
fun AnalysisScreen(
    snapshot: ResearchSnapshot,
    strings: AppStrings,
    onOpenMethodDetail: (AnalysisMethodId) -> Unit,
    onOpenChartsReports: () -> Unit,
    onOpenSimulationLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(strings.fifteenMethodsTitle, style = MaterialTheme.typography.headlineSmall, color = TealPrimary)
                Text(
                    text = "Dataset: ${snapshot.totalSpins} spins • Coverage: ${snapshot.uniqueNumbersCount}/37 pockets • χ² = ${String.format(Locale.US, "%.2f", snapshot.chiSquareOverall)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onOpenChartsReports, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("10 Charts")
                    }
                    FilledTonalButton(onClick = onOpenSimulationLab, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Simulation Lab")
                    }
                }
            }

            items(AnalysisMethodId.entries) { methodId ->
                val detail = snapshot.methodDetails[methodId]
                if (detail != null) {
                    val topCategory = detail.categories.firstOrNull()
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMethodDetail(methodId) }
                            .testTag("analysis_method_${methodId.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${methodId.ordinal + 1}. ${detail.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open ${detail.title}",
                                    tint = TealPrimary
                                )
                            }
                            Text(
                                text = detail.definition,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Sample N=${detail.sampleSize} • ${detail.status.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldAccent
                                )
                                if (topCategory != null) {
                                    Text(
                                        text = "${topCategory.label}: ${String.format(Locale.US, "%.2f%%", topCategory.observedPct)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TealPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalysisDetailScreen(
    detail: AnalysisMethodDetail,
    onBack: () -> Unit,
    onExportMethodCsv: () -> String,
    onLogMethodTest: (String, List<Int>) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(onExportMethodCsv().toByteArray(Charsets.UTF_8))
            }
            onNotify("Exported ${detail.methodId.shortTitle} CSV report")
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(detail.title, style = MaterialTheme.typography.headlineSmall, color = TealPrimary)
                        Text(
                            text = "Sample N=${detail.sampleSize} • Coverage ${String.format(Locale.US, "%.1f%%", detail.coveragePct)} • ${detail.status.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent
                        )
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Method Definition & Rules", style = MaterialTheme.typography.titleMedium)
                        Text(detail.definition, style = MaterialTheme.typography.bodyMedium)
                        Text(detail.calculationRules, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(detail.detailedExplanation, style = MaterialTheme.typography.bodySmall, color = TealPrimary)
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Distribution Chart (Observed vs. Theoretical %)", style = MaterialTheme.typography.titleMedium)
                        DualComparisonBarChart(
                            labels = detail.chartLabels,
                            observedValues = detail.chartObservedValues,
                            theoreticalValues = detail.chartTheoreticalValues
                        )
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Frequency Table", style = MaterialTheme.typography.titleMedium)
                        detail.categories.forEachIndexed { idx, row ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.3f)) {
                                    Text(row.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        row.pocketsDescription,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = "${row.count}×",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.width(42.dp)
                                )
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = String.format(Locale.US, "%.2f%%", row.observedPct),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TealPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Theo ${String.format(Locale.US, "%.2f%%", row.theoreticalPct)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Method Historical Candidate Set (9 Pockets)", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            detail.futureNineSuggestions.forEach { n ->
                                PocketBadge(number = n, size = 34.dp, goldRing = true)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLogMethodTest(detail.methodId.id, detail.futureNineSuggestions) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Log Pre-Spin Test")
                            }
                            OutlinedButton(
                                onClick = { exportLauncher.launch("${detail.methodId.id}_report.csv") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export CSV")
                            }
                        }
                    }
                }
            }
        }
    }
}
