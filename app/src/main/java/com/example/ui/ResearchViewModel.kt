package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ResearchFlashApp
import com.example.data.ai.AiResearchAssistant
import com.example.data.ai.AiResponseResult
import com.example.data.export.BackupRestoreResult
import com.example.data.export.CsvBackupManager
import com.example.data.export.PdfReportGenerator
import com.example.data.local.AccuracyTestEntity
import com.example.data.local.SpinRecordEntity
import com.example.data.preferences.UserSettings
import com.example.data.repository.RecordTestResult
import com.example.domain.AnalysisConfig
import com.example.domain.AnalysisMethodId
import com.example.domain.InputParser
import com.example.domain.ResearchSnapshot
import com.example.domain.RouletteConstants
import com.example.domain.StatisticalCalculator
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

data class AiChatMessage(
    val isUser: Boolean,
    val text: String,
    val isRemote: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

class ResearchViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ResearchFlashApp
    private val repo = app.repository
    private val prefs = app.preferencesRepository

    private val emptySnapshot = StatisticalCalculator.calculate(
        chronologicalSpins = emptyList(),
        config = AnalysisConfig(),
        accuracyTests = emptyList(),
        latestSimulation = null,
        datasetVersion = 1,
        lastUpdatedTimestamp = null
    )

    val snapshot: StateFlow<ResearchSnapshot> = repo.snapshotFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySnapshot)

    val spins: StateFlow<List<SpinRecordEntity>> = repo.spinsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val accuracyTests: StateFlow<List<AccuracyTestEntity>> = repo.accuracyTestsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val analysisConfig: StateFlow<AnalysisConfig> = repo.analysisConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalysisConfig())

    val settings: StateFlow<UserSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    fun addSingleSpin(rawInput: String): Boolean {
        val parsed = InputParser.parseSingleSpin(rawInput)
        if (parsed == null) {
            emitMessage("Invalid input '$rawInput'. Enter an integer from 0 to 36.")
            return false
        }
        viewModelScope.launch {
            repo.addSpins(listOf(parsed), source = "manual")
            emitMessage("Recorded spin #$parsed (Dataset recalculated)")
        }
        return true
    }

    fun addBulkSpins(rawText: String): Boolean {
        val result = InputParser.parseSpinInput(rawText)
        if (!result.hasValid) {
            val bad = result.invalidTokens.take(5).joinToString(", ")
            emitMessage(
                if (bad.isNotEmpty()) "No valid spins found. Rejected: $bad"
                else "Enter numbers between 0 and 36."
            )
            return false
        }
        viewModelScope.launch {
            val added = repo.addSpins(result.validNumbers, source = "bulk")
            val rejectedNote = if (result.hasErrors) {
                " (${result.invalidTokens.size} invalid tokens skipped)"
            } else ""
            emitMessage("Imported $added spins$rejectedNote")
        }
        return true
    }

    fun editSpin(entity: SpinRecordEntity, rawNewNumber: String) {
        val parsed = InputParser.parseSingleSpin(rawNewNumber)
        if (parsed == null) {
            emitMessage("Invalid pocket '$rawNewNumber'. Must be 0–36.")
            return
        }
        viewModelScope.launch {
            repo.updateSpinNumber(entity, parsed)
            emitMessage("Updated spin #${entity.id} to $parsed")
        }
    }

    fun deleteSpin(id: Long) {
        viewModelScope.launch {
            repo.deleteSpin(id)
            emitMessage("Spin deleted & historical metrics recalculated")
        }
    }

    fun undoLastSpin() {
        viewModelScope.launch {
            val undone = repo.undoLastSpin()
            emitMessage(if (undone) "Removed last spin entry" else "No spins to undo")
        }
    }

    fun clearAllSpins() {
        viewModelScope.launch {
            repo.clearAllSpins()
            emitMessage("Cleared all historical spins")
        }
    }

    fun importCsvText(csvContent: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                CsvBackupManager.parseCsvSpins(csvContent)
            }
            if (result.importedSpins.isEmpty()) {
                emitMessage("CSV import failed: no valid 0–36 spins found.")
                return@launch
            }
            val nums = result.importedSpins.map { it.number }
            val count = repo.addSpins(nums, source = "csv")
            val msg = if (result.rejectedLines.isNotEmpty()) {
                "Imported $count spins (${result.rejectedLines.size} invalid rows skipped)"
            } else {
                "Imported $count spins from CSV"
            }
            emitMessage(msg)
        }
    }

    fun buildSpinsCsv(): String = CsvBackupManager.exportSpinsToCsv(spins.value)

    fun buildMethodCsv(methodId: AnalysisMethodId): String {
        val detail = snapshot.value.methodDetails[methodId] ?: return ""
        return CsvBackupManager.exportMethodReportCsv(detail)
    }

    fun buildSimulationCsv(): String {
        val sim = snapshot.value.latestSimulation ?: return ""
        return CsvBackupManager.exportSimulationReportCsv(sim)
    }

    suspend fun buildFullBackupJson(): String = withContext(Dispatchers.IO) {
        val bundle = repo.getFullBackupData()
        CsvBackupManager.exportFullBackupJson(bundle)
    }

    fun restoreFullBackupJson(json: String) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.Default) {
                CsvBackupManager.parseFullBackupJson(json)
            }
            when (parsed) {
                is BackupRestoreResult.Success -> {
                    repo.restoreFullBackup(parsed.bundle, replaceExisting = true)
                    emitMessage("Database restored (${parsed.bundle.spins.size} spins verified)")
                }
                is BackupRestoreResult.Failure -> {
                    emitMessage("Restore failed: ${parsed.reason}")
                }
            }
        }
    }

    suspend fun writePdfReport(outputStream: OutputStream): Boolean = withContext(Dispatchers.IO) {
        try {
            PdfReportGenerator.generateReport(snapshot.value, outputStream)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun recordPreSpinTest(methodId: String, candidateNumbers: List<Int>) {
        viewModelScope.launch {
            when (val res = repo.recordPreSpinAccuracyTest(methodId, candidateNumbers)) {
                is RecordTestResult.Created -> emitMessage("Pre-spin test locked (#${res.id}). Enter actual spin when observed.")
                is RecordTestResult.DuplicatePrevented -> emitMessage("Duplicate test prevented for current dataset version & candidates.")
                is RecordTestResult.Invalid -> emitMessage(res.reason)
            }
        }
    }

    fun resolveAccuracyTest(testId: Long, rawOutcome: String, appendToDataset: Boolean) {
        val outcome = InputParser.parseSingleSpin(rawOutcome)
        if (outcome == null) {
            emitMessage("Enter a valid actual spin (0–36).")
            return
        }
        viewModelScope.launch {
            val ok = repo.resolveAccuracyTest(testId, outcome, appendToDataset)
            emitMessage(if (ok) "Test #$testId evaluated against outcome #$outcome" else "Could not evaluate test #$testId")
        }
    }

    fun deleteAccuracyTest(testId: Long) {
        viewModelScope.launch {
            repo.deleteAccuracyTest(testId)
            emitMessage("Deleted accuracy test record")
        }
    }

    fun runSimulation(sampleSize: Int) {
        viewModelScope.launch {
            val sim = repo.runAndSaveSimulation(sampleSize)
            emitMessage("Simulated ${sim.sampleSize} independent spins (χ²=${String.format("%.2f", sim.chiSquare)})")
        }
    }

    fun resetSimulation() {
        viewModelScope.launch {
            repo.clearSimulations()
            emitMessage("Simulation data reset")
        }
    }

    fun updateAnalysisConfig(config: AnalysisConfig) {
        viewModelScope.launch {
            repo.updateAnalysisConfig(config)
            emitMessage("Updated analysis method configuration")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun updateAiConfig(
        enabled: Boolean,
        consentGranted: Boolean,
        endpointUrl: String,
        model: String,
        userApiKey: String
    ) {
        viewModelScope.launch {
            prefs.updateAiConfig(enabled, consentGranted, endpointUrl, model, userApiKey)
            emitMessage("Saved AI Assistant settings")
        }
    }

    fun askAiAssistant(question: String, useRemote: Boolean) {
        val cleanQ = question.trim()
        if (cleanQ.isEmpty()) return
        _aiMessages.value = _aiMessages.value + AiChatMessage(isUser = true, text = cleanQ)
        viewModelScope.launch {
            _aiLoading.value = true
            val res = AiResearchAssistant.askAssistant(
                question = cleanQ,
                snapshot = snapshot.value,
                settings = settings.value,
                useRemoteApi = useRemote
            )
            _aiLoading.value = false
            val reply = when (res) {
                is AiResponseResult.Success -> AiChatMessage(isUser = false, text = res.answer, isRemote = res.isRemote)
                is AiResponseResult.Error -> AiChatMessage(isUser = false, text = "Connection Note: ${res.message}", isRemote = false)
            }
            _aiMessages.value = _aiMessages.value + reply
        }
    }

    fun clearAiChat() {
        _aiMessages.value = emptyList()
    }

    fun notifyMessage(msg: String) {
        emitMessage(msg)
    }

    private fun emitMessage(msg: String) {
        _snackbar.tryEmit(msg)
    }
}
