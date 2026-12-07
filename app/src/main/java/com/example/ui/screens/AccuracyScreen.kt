package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AccuracyTestEntity
import com.example.domain.AnalysisMethodId
import com.example.domain.ResearchSnapshot
import com.example.domain.StatisticalCalculator
import com.example.ui.components.AccuracyTrendLineChart
import com.example.ui.components.PocketBadge
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TealPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccuracyScreen(
    snapshot: ResearchSnapshot,
    tests: List<AccuracyTestEntity>,
    strings: AppStrings,
    onRecordPreSpinTest: (String, List<Int>) -> Unit,
    onResolveTest: (Long, String, Boolean) -> Unit,
    onDeleteTest: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val acc = snapshot.accuracySummary
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault()) }

    var selectedMethodId by remember { mutableStateOf("composite_9") }
    var methodMenuExpanded by remember { mutableStateOf(false) }
    var alsoAppendToHistory by remember { mutableStateOf(true) }
    val outcomeInputs = remember { mutableStateMapOf<Long, String>() }
    var confirmDeleteId by remember { mutableStateOf<Long?>(null) }

    val candidateNumbers = remember(selectedMethodId, snapshot) {
        if (selectedMethodId == "composite_9") {
            snapshot.nextProbableNine.map { it.number }
        } else {
            val m = AnalysisMethodId.fromId(selectedMethodId)
            snapshot.methodDetails[m]?.futureNineSuggestions.orEmpty()
        }
    }

    val selectedMethodLabel = if (selectedMethodId == "composite_9") {
        "Composite 9 Candidates"
    } else {
        AnalysisMethodId.fromId(selectedMethodId).title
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
                Text("HISTORICAL ACCURACY TEST LAB", style = MaterialTheme.typography.headlineSmall, color = TealPrimary)
                Text(
                    text = "Strict chronological train/test separation. Historical accuracy never guarantees future outcomes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Metrics Summary
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val accStr = acc.accuracyPct?.let { StatisticalCalculator.formatPct(it) } ?: strings.notEvaluated
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Accuracy %", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(accStr, style = MaterialTheme.typography.headlineMedium, color = GoldAccent, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Completed / Pending", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${acc.totalCompletedTests} / ${acc.totalPendingTests}", style = MaterialTheme.typography.titleLarge, color = TealPrimary)
                            }
                        }
                        Text(
                            text = "Correct: ${acc.correctCount} | Incorrect: ${acc.incorrectCount} | Formula: (Correct / Total Valid) × 100",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "95% Wilson Confidence Interval: [${StatisticalCalculator.formatPct(acc.ciLowerPct)}, ${StatisticalCalculator.formatPct(acc.ciUpperPct)}] vs. Random Baseline ${StatisticalCalculator.formatPct(acc.baselinePct)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealPrimary
                        )
                        if (acc.insufficientSample) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, StatusWarning.copy(alpha = 0.5f), MaterialTheme.shapes.small)
                                    .padding(8.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = StatusWarning)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.insufficientSampleWarning, style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                            }
                        }
                    }
                }
            }

            // Accuracy Over Time Chart
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Performance Over Time (Teal) vs. Baseline (Gold)", style = MaterialTheme.typography.titleMedium)
                        AccuracyTrendLineChart(points = acc.trendPoints)
                    }
                }
            }

            // Pre-Spin Test Locking Card
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.recordNewTestTitle, style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                        Box {
                            OutlinedButton(
                                onClick = { methodMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Method: $selectedMethodLabel")
                            }
                            DropdownMenu(
                                expanded = methodMenuExpanded,
                                onDismissRequest = { methodMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Composite 9 Candidates") },
                                    onClick = {
                                        selectedMethodId = "composite_9"
                                        methodMenuExpanded = false
                                    }
                                )
                                AnalysisMethodId.entries.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m.title) },
                                        onClick = {
                                            selectedMethodId = m.id
                                            methodMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            candidateNumbers.forEach { PocketBadge(number = it, size = 30.dp, goldRing = true) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = alsoAppendToHistory,
                                onCheckedChange = { alsoAppendToHistory = it }
                            )
                            Text("Also append evaluated outcome to historical dataset", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = { onRecordPreSpinTest(selectedMethodId, candidateNumbers) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("accuracy_lock_test_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.recordTestButton)
                        }
                    }
                }
            }

            // Method-wise Comparison Table
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Method-Wise Out-of-Sample Comparison", style = MaterialTheme.typography.titleMedium)
                        acc.methodBreakdown.forEachIndexed { idx, row ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(row.methodTitle, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.4f))
                                Text("N=${row.totalValidTests}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(48.dp))
                                Text(
                                    text = row.accuracyPct?.let { StatisticalCalculator.formatPct(it) } ?: strings.notEvaluated,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (row.accuracyPct != null) TealPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Test Records List
            item {
                Text("Recorded Test Ledger (${tests.size})", style = MaterialTheme.typography.titleMedium)
            }

            if (tests.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Text(
                            text = strings.noTestsYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(tests, key = { it.id }) { test ->
                    Card(
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Test #${test.id} • ${test.methodId} (v${test.datasetVersionAtCreation}, N=${test.spinCountAtCreation})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Locked: ${dateFormat.format(Date(test.createdAt))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (test.status == "PENDING") {
                                    IconButton(onClick = { confirmDeleteId = test.id }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete pending test", tint = StatusError)
                                    }
                                }
                            }

                            Text(
                                text = "Candidates: ${test.predictedNumbersCsv}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent
                            )

                            if (test.status == "PENDING") {
                                val currentInput = outcomeInputs[test.id].orEmpty()
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = currentInput,
                                        onValueChange = { outcomeInputs[test.id] = it },
                                        label = { Text(strings.enterActualOutcomeLabel) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = {
                                        onResolveTest(test.id, currentInput, alsoAppendToHistory)
                                    }) {
                                        Text(strings.evaluateOutcomeButton)
                                    }
                                }
                            } else {
                                val hitColor = if (test.isCorrect == true) StatusSuccess else StatusError
                                val hitLabel = if (test.isCorrect == true) "HIT (Correct)" else "MISS (Incorrect)"
                                Text(
                                    text = "Actual Outcome: #${test.actualOutcome} • $hitLabel (Immutable Record)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = hitColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDeleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text("Delete pending test #$id?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTest(id)
                    confirmDeleteId = null
                }) { Text(strings.confirmAction, color = StatusError) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteId = null }) { Text(strings.cancelAction) }
            }
        )
    }
}
