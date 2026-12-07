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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import com.example.data.preferences.UserSettings
import com.example.domain.AnalysisConfig
import com.example.domain.BoardFamilyMode
import com.example.domain.OppositeMode
import com.example.ui.AiChatMessage
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.ThemeMode
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    analysisConfig: AnalysisConfig,
    strings: AppStrings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onUpdateAnalysisConfig: (AnalysisConfig) -> Unit,
    onUpdateAiConfig: (Boolean, Boolean, String, String, String) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenDocumentation: () -> Unit,
    modifier: Modifier = Modifier
) {
    var aiEnabled by remember(settings.aiEnabled) { mutableStateOf(settings.aiEnabled) }
    var aiConsent by remember(settings.aiConsentGranted) { mutableStateOf(settings.aiConsentGranted) }
    var aiEndpoint by remember(settings.aiEndpointUrl) { mutableStateOf(settings.aiEndpointUrl) }
    var aiModel by remember(settings.aiModel) { mutableStateOf(settings.aiModel) }
    var aiKey by remember(settings.aiUserApiKey) { mutableStateOf(settings.aiUserApiKey) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(strings.navSettings, style = MaterialTheme.typography.headlineSmall, color = TealPrimary)
            }

            // Theme & Language
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.themeSettingLabel, style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.name) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name}")
                                )
                            }
                        }

                        Text(strings.languageSettingLabel, style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = { onSetLanguage(lang) },
                                    label = { Text(lang.displayName) },
                                    modifier = Modifier.testTag("lang_chip_${lang.code}")
                                )
                            }
                        }
                    }
                }
            }

            // Configurable Analysis Mappings
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Analysis Mapping Configuration", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                        Text(
                            "Wheel Neighbour Radius: ±${analysisConfig.wheelNeighbourRadius} pockets (${analysisConfig.wheelNeighbourRadius * 2 + 1} total)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = analysisConfig.wheelNeighbourRadius.toFloat(),
                            onValueChange = {
                                onUpdateAnalysisConfig(analysisConfig.copy(wheelNeighbourRadius = it.roundToInt().coerceIn(1, 4)))
                            },
                            valueRange = 1f..4f,
                            steps = 2
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Board Neighbour Include Diagonals", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = analysisConfig.boardIncludeDiagonals,
                                onCheckedChange = {
                                    onUpdateAnalysisConfig(analysisConfig.copy(boardIncludeDiagonals = it))
                                }
                            )
                        }
                        Text("Board Family Definition", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BoardFamilyMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = analysisConfig.boardFamilyMode == mode,
                                    onClick = { onUpdateAnalysisConfig(analysisConfig.copy(boardFamilyMode = mode)) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                        Text("Opposite Number Definition", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OppositeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = analysisConfig.oppositeMode == mode,
                                    onClick = { onUpdateAnalysisConfig(analysisConfig.copy(oppositeMode = mode)) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                    }
                }
            }

            // Optional ChatGPT AI Connection (Zero embedded keys!)
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.aiSettingsTitle, style = MaterialTheme.typography.titleMedium, color = TealPrimary)
                        Text(strings.aiConsentSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable Remote AI Connection", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = aiEnabled, onCheckedChange = { aiEnabled = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Consent to Send Aggregate Stats", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = aiConsent, onCheckedChange = { aiConsent = it })
                        }
                        OutlinedTextField(
                            value = aiEndpoint,
                            onValueChange = { aiEndpoint = it },
                            label = { Text("HTTPS ChatGPT / Proxy Endpoint") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = aiModel,
                            onValueChange = { aiModel = it },
                            label = { Text("Model ID (e.g. gpt-4o-mini)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = aiKey,
                            onValueChange = { aiKey = it },
                            label = { Text("Your Personal API Key (Stored Locally Only)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onUpdateAiConfig(aiEnabled, aiConsent, aiEndpoint, aiModel, aiKey) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save AI Settings")
                            }
                            OutlinedButton(
                                onClick = onOpenAiAssistant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Open Assistant")
                            }
                        }
                    }
                }
            }

            // Documentation & Version Info
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("RESEARCH FLASH AI • Version 3.0", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                        Text(
                            text = "Offline-first European Roulette (0–36) statistical calculator. Zero hardcoded API keys, zero automatic self-modification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenDocumentation,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Database Schema, Formulas & User Manual")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    messages: List<AiChatMessage>,
    isLoading: Boolean,
    settings: UserSettings,
    strings: AppStrings,
    onBack: () -> Unit,
    onAsk: (String, Boolean) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var input by remember { mutableStateOf("") }
    val remoteReady = settings.aiEnabled && settings.aiConsentGranted && settings.aiUserApiKey.isNotBlank()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Statistical Research Assistant", style = MaterialTheme.typography.titleLarge, color = TealPrimary)
                Text(
                    text = if (remoteReady) "Remote ChatGPT Connected (User Key)" else "Offline Statistical Explainer Mode",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent
                )
            }
            OutlinedButton(onClick = onClear) { Text("Clear") }
        }

        Text(
            text = strings.aiDisclaimer,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            listOf(
                "Summarize research stats",
                "Explain confidence intervals",
                "Compare Wheel vs Board Neighbour",
                "Check calculation consistency"
            ).forEach { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { onAsk(prompt, remoteReady) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { msg ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (msg.isUser) "Researcher" else if (msg.isRemote) "ChatGPT Assistant" else "Offline Statistical Engine",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (msg.isUser) MaterialTheme.colorScheme.onPrimaryContainer else GoldAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = msg.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (isLoading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyzing statistical summary...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Ask statistical question...") },
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onAsk(input, remoteReady)
                        input = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = TealPrimary)
            }
        }
    }
}

@Composable
fun DocumentationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text("Documentation & Schema (v3.0)", style = MaterialTheme.typography.headlineSmall, color = TealPrimary)
                }
            }
            item {
                DocCard(
                    title = "1. Room Database Schema",
                    body = "• spin_records(id, number [0..36], timestamp, datasetVersion, source, notes)\n" +
                        "• dataset_metadata(id=1, datasetVersion, lastModifiedTimestamp, totalSpins)\n" +
                        "• analysis_config(id=1, wheelNeighbourRadius, boardIncludeDiagonals, boardFamilyMode, oppositeMode, updatedAt)\n" +
                        "• accuracy_tests(id, methodId, predictedNumbersCsv, actualOutcome, isCorrect, baselineProbability, datasetVersionAtCreation, spinCountAtCreation, createdAt, resolvedAt, status, UNIQUE testSignature)\n" +
                        "• simulation_records(id, sampleSize, countsCsv, chiSquare, maxDeviationPct, zeroCount, redCount, blackCount, evenCount, oddCount, lowCount, highCount, dozenCountsCsv, createdAt)"
                )
            }
            item {
                DocCard(
                    title = "2. European Roulette Mathematical Constants",
                    body = "• Total Pockets = 37 (0–36)\n" +
                        "• Single Pocket Probability = 1/37 ≈ 2.7027%\n" +
                        "• Zero = 1/37 (2.7027%), strictly isolated from Red/Black, Even/Odd, Low/High, Dozens, Columns, Streets, and Lines.\n" +
                        "• Red / Black / Even / Odd / Low (1–18) / High (19–36) = 18/37 ≈ 48.6486% each.\n" +
                        "• Dozen / Column = 12/37 ≈ 32.4324%; Line = 6/37 ≈ 16.2162%; Street = 3/37 ≈ 8.1081%.\n" +
                        "• Accuracy % = (Correct Tests / Total Valid Tests) × 100 with 95% Wilson Score Confidence Interval."
                )
            }
            item {
                DocCard(
                    title = "3. User Manual & Integrity Rules",
                    body = "• Enter single spins (0–36) or paste bulk comma/space/newline lists in DATA. Repeated numbers are valid observations and never deduplicated.\n" +
                        "• Every new spin increments datasetVersion and recalculates both 9-cell windows, all 15 methods, and all 10 charts.\n" +
                        "• In ACCURACY, always lock pre-spin tests BEFORE entering actual outcomes. Duplicate signatures are rejected and completed tests are immutable.\n" +
                        "• Use SETTINGS to switch Dark/Light theme, English/Nepali language, or configure an optional user-owned ChatGPT API connection."
                )
            }
            item {
                DocCard(
                    title = "4. Release & Update Policy (v3.0)",
                    body = "• Release 3.0.0: Initial production release featuring dual 3×3 Research & Probability Windows, 15 historical modules, Accuracy Test Lab, Simulation Lab, 10 native Canvas charts, PDF/CSV export, WorkManager integrity snapshots, and bilingual EN/NE UI."
                )
            }
        }
    }
}

@Composable
private fun DocCard(title: String, body: String) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GoldAccent)
            Text(body, style = MaterialTheme.typography.bodySmall)
        }
    }
}
