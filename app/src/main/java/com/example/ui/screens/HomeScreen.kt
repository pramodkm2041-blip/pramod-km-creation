package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AnalysisMethodId
import com.example.domain.CalculationStatus
import com.example.domain.FlashCellSummary
import com.example.domain.ProbabilityCellSummary
import com.example.domain.ResearchSnapshot
import com.example.domain.StatisticalCalculator
import com.example.ui.components.PocketBadge
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    snapshot: ResearchSnapshot,
    strings: AppStrings,
    aiEnabled: Boolean,
    onQuickAddSpin: (String) -> Boolean,
    onOpenMethodDetail: (AnalysisMethodId) -> Unit,
    onNavigateToTab: (String) -> Unit,
    onOpenSimulationLab: () -> Unit,
    onOpenChartsReports: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenDocumentation: () -> Unit,
    onLogCandidateTest: (List<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    var quickSpinInput by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault()) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. App Header and Logo
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_research_header_1796631365911),
                            contentDescription = "Research Flash AI Header Artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xBB0B132B),
                                            Color(0xE60B132B)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_art_1796631364947),
                                    contentDescription = "Research Flash AI Logo",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, GoldAccent, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.appTitle,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.appSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TealPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = GoldAccent.copy(alpha = 0.2f),
                                    modifier = Modifier.border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(50))
                                ) {
                                    Text(
                                        text = strings.versionBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = strings.independenceNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Total Historical Spins, 3. Total Unique Numbers, 4. Last Updated Information
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryMetricCard(
                        title = strings.totalSpinsLabel,
                        value = snapshot.totalSpins.toString(),
                        subtitle = if (snapshot.latestSpin != null) "Last: #${snapshot.latestSpin.number}" else "0–36",
                        accentColor = TealPrimary,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    SummaryMetricCard(
                        title = strings.uniqueNumbersLabel,
                        value = "${snapshot.uniqueNumbersCount}/37",
                        subtitle = "${String.format(Locale.US, "%.1f", snapshot.uniqueNumbersCount / 37.0 * 100)}%",
                        accentColor = GoldAccent,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    SummaryMetricCard(
                        title = strings.lastUpdatedLabel,
                        value = "${strings.datasetVersionLabel} v${snapshot.datasetVersion}",
                        subtitle = snapshot.lastUpdatedTimestamp?.let { dateFormat.format(Date(it)) }
                            ?: strings.neverUpdated,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1.15f).fillMaxHeight()
                    )
                }
            }

            // 5. Historical Research Flash Window – 9 Cells (Exact 3x3 Matrix)
            item {
                SectionHeader(
                    title = strings.flashWindowTitle,
                    subtitle = strings.flashWindowSubtitle
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snapshot.flashCells.chunked(3).forEach { rowCells ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowCells.forEach { cell ->
                                FlashGridCellCard(
                                    cell = cell,
                                    dateFormat = dateFormat,
                                    buttonLabel = strings.openDetailedAnalysis,
                                    onClick = { onOpenMethodDetail(cell.methodId) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

            // 6. Probability and Simulation Window – 9 Cells (Exact 3x3 Matrix)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = strings.probWindowTitle,
                        subtitle = strings.probWindowSubtitle,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = onOpenSimulationLab,
                        modifier = Modifier.testTag("home_open_simulation_button")
                    ) {
                        Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sim Lab", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snapshot.probabilityCells.chunked(3).forEach { rowCells ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowCells.forEach { cell ->
                                ProbabilityGridCellCard(
                                    cell = cell,
                                    onClick = onOpenSimulationLab,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

            // 7. Accuracy Testing Dashboard
            item {
                val acc = snapshot.accuracySummary
                val accText = acc.accuracyPct?.let { StatisticalCalculator.formatPct(it) } ?: strings.notEvaluated
                DashboardActionCard(
                    title = strings.accuracyDashboardTitle,
                    icon = Icons.Default.CheckCircle,
                    metric = "Accuracy: $accText (${acc.correctCount}/${acc.totalCompletedTests})",
                    detail = "95% CI: [${StatisticalCalculator.formatPct(acc.ciLowerPct)}, ${StatisticalCalculator.formatPct(acc.ciUpperPct)}] • Baseline: ${StatisticalCalculator.formatPct(acc.baselinePct)} • Pending: ${acc.totalPendingTests}",
                    buttonText = strings.openAccuracyLab,
                    testTag = "home_accuracy_card",
                    onClick = { onNavigateToTab("accuracy") }
                )
            }

            // 8. Fifteen Analysis Methods
            item {
                DashboardActionCard(
                    title = strings.fifteenMethodsTitle,
                    icon = Icons.Default.Analytics,
                    metric = "15 Independent Modules • χ² = ${String.format(Locale.US, "%.2f", snapshot.chiSquareOverall)}",
                    detail = "Wheel/Board Neighbours, Board Family, Opposite, Frequency, Gap, Colour, Even/Odd, Dozens 1–3, Lines, Streets, Columns, High/Low.",
                    buttonText = strings.navAnalysis,
                    testTag = "home_fifteen_methods_card",
                    onClick = { onNavigateToTab("analysis") }
                )
            }

            // 9. Historical Data Entry (Quick Spin Recorder + Open Full Data Screen)
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Dataset, contentDescription = null, tint = TealPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.historicalDataEntryTitle, style = MaterialTheme.typography.titleLarge)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = quickSpinInput,
                                onValueChange = { quickSpinInput = it },
                                label = { Text(strings.enterSingleNumberHint) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = {
                                    if (onQuickAddSpin(quickSpinInput)) quickSpinInput = ""
                                }),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_quick_spin_input")
                            )
                            Button(
                                onClick = {
                                    if (onQuickAddSpin(quickSpinInput)) quickSpinInput = ""
                                },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("home_quick_add_button")
                            ) {
                                Text(strings.addSpinButton)
                            }
                        }
                        OutlinedButton(
                            onClick = { onNavigateToTab("data") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.openDataEntry)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // 10. Charts and Reports
            item {
                DashboardActionCard(
                    title = strings.chartsReportsTitle,
                    icon = Icons.Default.BarChart,
                    metric = "10 Interactive Charts & PDF Reports",
                    detail = "0–36 Frequency, European Wheel, Dozen, Red/Black, Even/Odd, High/Low, Gap, Historical Trend, Accuracy Over Time, Theo vs. Obs.",
                    buttonText = strings.openChartsReports,
                    testTag = "home_charts_reports_card",
                    onClick = onOpenChartsReports
                )
            }

            // 11. Database Management
            item {
                DashboardActionCard(
                    title = strings.databaseManagementTitle,
                    icon = Icons.Default.Storage,
                    metric = "Room Local Persistence • v${snapshot.datasetVersion}",
                    detail = "Offline SQLite storage, SHA-256 JSON Backup/Restore, CSV Import/Export, WorkManager integrity snapshots.",
                    buttonText = strings.openDataEntry,
                    testTag = "home_database_card",
                    onClick = { onNavigateToTab("data") }
                )
            }

            // 12. Settings and AI Assistant
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = GoldAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.settingsAndAiTitle, style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = if (aiEnabled) "AI Assistant: User Connection Enabled • Theme & Nepali/English"
                            else "Offline Statistical Explainer Ready • Optional ChatGPT Connection • Docs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = onOpenAiAssistant,
                                modifier = Modifier.weight(1f).testTag("home_ai_assistant_btn")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Assistant")
                            }
                            OutlinedButton(
                                onClick = onOpenDocumentation,
                                modifier = Modifier.weight(1f).testTag("home_docs_btn")
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.openDocumentation)
                            }
                        }
                    }
                }
            }

            // 13. 9 Next Probable Numbers
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, GoldAccent.copy(alpha = 0.65f), MaterialTheme.shapes.large)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.nextProbableNumbersTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = GoldAccent
                                )
                                Text(
                                    text = strings.nextProbableSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            snapshot.nextProbableNine.forEach { cand ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.border(
                                        1.dp,
                                        GoldAccent.copy(alpha = 0.4f),
                                        RoundedCornerShape(12.dp)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PocketBadge(number = cand.number, size = 30.dp, goldRing = true)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column {
                                            Text(
                                                text = cand.primarySignal,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Obs ${cand.observedCount} • Gap ${cand.currentGap}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Independent Spin Reminder: Each pocket stays 1/37 (2.7027%). Use 'Log Candidate Test' to track validated out-of-sample performance without hindsight bias.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { onLogCandidateTest(snapshot.nextProbableNine.map { it.number }) },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF0B132B)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_log_candidate_test_button")
                        ) {
                            Text(strings.logAsAccuracyTest, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FlashGridCellCard(
    cell: FlashCellSummary,
    dateFormat: SimpleDateFormat,
    buttonLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = when (cell.status) {
        CalculationStatus.READY -> StatusSuccess
        CalculationStatus.INSUFFICIENT -> StatusWarning
        CalculationStatus.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag("flash_cell_${cell.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = cell.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cell.primaryMetric,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.sp),
                    color = TealPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cell.distributionSummary,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "N=${cell.sampleSize} • Cov ${String.format(Locale.US, "%.0f%%", cell.dataCoveragePct)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = cell.status.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = statusColor,
                    maxLines = 1
                )
                Text(
                    text = "F9: ${cell.futureNineNumbers.take(4).joinToString(",")}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = GoldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cell.lastUpdatedTimestamp?.let { dateFormat.format(Date(it)) } ?: "No timestamp",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$buttonLabel →",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ProbabilityGridCellCard(
    cell: ProbabilityCellSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag("prob_cell_${cell.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = cell.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Theo: ${String.format(Locale.US, "%.2f%%", cell.theoreticalPct)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = GoldAccent
                )
                Text(
                    text = "Obs: ${String.format(Locale.US, "%.2f%%", cell.observedPct)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = TealPrimary
                )
                Text(
                    text = "Δ ${String.format(Locale.US, "%+.2f%%", cell.deltaPct)} (N=${cell.sampleSize})",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = cell.simulationPct?.let {
                        "Sim(${cell.simulationSampleSize}): ${String.format(Locale.US, "%.2f%%", it)}"
                    } ?: "Sim: Tap to run",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cell.explanation,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp, lineHeight = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DashboardActionCard(
    title: String,
    icon: ImageVector,
    metric: String,
    detail: String,
    buttonText: String,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(icon, contentDescription = null, tint = TealPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.titleLarge)
                }
                FilledTonalButton(onClick = onClick) {
                    Text(buttonText)
                }
            }
            Text(
                text = metric,
                style = MaterialTheme.typography.titleMedium,
                color = GoldAccent
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
