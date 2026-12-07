package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AccuracyTestEntity
import com.example.data.local.AnalysisConfigEntity
import com.example.data.local.DatasetMetadataEntity
import com.example.data.local.ResearchDatabase
import com.example.data.local.SimulationRecordEntity
import com.example.data.local.SpinRecordEntity
import com.example.domain.AccuracyTestInputModel
import com.example.domain.AnalysisConfig
import com.example.domain.BoardFamilyMode
import com.example.domain.OppositeMode
import com.example.domain.ResearchSnapshot
import com.example.domain.RouletteConstants
import com.example.domain.SimulationEngine
import com.example.domain.SimulationSummary
import com.example.domain.SpinInputModel
import com.example.domain.StatisticalCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

sealed interface RecordTestResult {
    data class Created(val id: Long) : RecordTestResult
    data object DuplicatePrevented : RecordTestResult
    data class Invalid(val reason: String) : RecordTestResult
}

class ResearchRepository(private val db: ResearchDatabase) {

    private val spinDao = db.spinDao()
    private val metadataDao = db.datasetMetadataDao()
    private val configDao = db.analysisConfigDao()
    private val accuracyDao = db.accuracyTestDao()
    private val simulationDao = db.simulationDao()

    val spinsFlow: Flow<List<SpinRecordEntity>> = spinDao.observeAllChronological()
    val accuracyTestsFlow: Flow<List<AccuracyTestEntity>> = accuracyDao.observeAll()

    val analysisConfigFlow: Flow<AnalysisConfig> = configDao.observeConfig().combine(metadataDao.observeMetadata()) { cfg, _ ->
        cfg.toDomain()
    }

    val snapshotFlow: Flow<ResearchSnapshot> = combine(
        spinDao.observeAllChronological(),
        configDao.observeConfig(),
        accuracyDao.observeAll(),
        simulationDao.observeLatest(),
        metadataDao.observeMetadata()
    ) { spins, cfgEntity, tests, latestSimEntity, meta ->
        val config = cfgEntity.toDomain()
        val spinInputs = spins.map {
            SpinInputModel(
                id = it.id,
                number = it.number,
                timestamp = it.timestamp,
                datasetVersion = it.datasetVersion,
                source = it.source
            )
        }
        val testInputs = tests.map {
            AccuracyTestInputModel(
                id = it.id,
                methodId = it.methodId,
                predictedNumbers = it.predictedNumbersCsv.split(",").mapNotNull { s -> s.trim().toIntOrNull() },
                actualOutcome = it.actualOutcome,
                isCorrect = it.isCorrect,
                baselineProbability = it.baselineProbability,
                datasetVersionAtCreation = it.datasetVersionAtCreation,
                createdAt = it.createdAt,
                resolvedAt = it.resolvedAt,
                status = it.status
            )
        }
        val simSummary = latestSimEntity?.toDomain()
        val version = meta?.datasetVersion ?: 1
        val lastUpdated = meta?.lastModifiedTimestamp?.takeIf { it > 0L } ?: spins.lastOrNull()?.timestamp

        StatisticalCalculator.calculate(
            chronologicalSpins = spinInputs,
            config = config,
            accuracyTests = testInputs,
            latestSimulation = simSummary,
            datasetVersion = version,
            lastUpdatedTimestamp = lastUpdated
        )
    }.flowOn(Dispatchers.Default)

    suspend fun addSpins(numbers: List<Int>, source: String = "manual", notes: String = ""): Int {
        val valid = numbers.filter { RouletteConstants.isValidPocket(it) }
        if (valid.isEmpty()) return 0

        db.withTransaction {
            val now = System.currentTimeMillis()
            val currentMeta = metadataDao.getMetadataSync() ?: DatasetMetadataEntity()
            val nextVersion = currentMeta.datasetVersion + 1
            val entities = valid.mapIndexed { index, num ->
                SpinRecordEntity(
                    number = num,
                    timestamp = now + index,
                    datasetVersion = nextVersion,
                    source = source,
                    notes = notes
                )
            }
            spinDao.insertAll(entities)
            val total = spinDao.getAllChronologicalSync().size
            metadataDao.upsert(
                DatasetMetadataEntity(
                    id = 1,
                    datasetVersion = nextVersion,
                    lastModifiedTimestamp = now,
                    totalSpins = total
                )
            )
        }
        return valid.size
    }

    suspend fun updateSpinNumber(entity: SpinRecordEntity, newNumber: Int) {
        if (!RouletteConstants.isValidPocket(newNumber)) return
        db.withTransaction {
            val now = System.currentTimeMillis()
            val currentMeta = metadataDao.getMetadataSync() ?: DatasetMetadataEntity()
            val nextVersion = currentMeta.datasetVersion + 1
            spinDao.updateSpin(entity.copy(number = newNumber, datasetVersion = nextVersion))
            val total = spinDao.getAllChronologicalSync().size
            metadataDao.upsert(
                currentMeta.copy(
                    datasetVersion = nextVersion,
                    lastModifiedTimestamp = now,
                    totalSpins = total
                )
            )
        }
    }

    suspend fun deleteSpin(id: Long) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            spinDao.deleteById(id)
            val currentMeta = metadataDao.getMetadataSync() ?: DatasetMetadataEntity()
            val total = spinDao.getAllChronologicalSync().size
            metadataDao.upsert(
                currentMeta.copy(
                    datasetVersion = currentMeta.datasetVersion + 1,
                    lastModifiedTimestamp = now,
                    totalSpins = total
                )
            )
        }
    }

    suspend fun undoLastSpin(): Boolean {
        val latest = spinDao.getLatestSpin() ?: return false
        deleteSpin(latest.id)
        return true
    }

    suspend fun clearAllSpins() {
        db.withTransaction {
            val now = System.currentTimeMillis()
            spinDao.deleteAll()
            val currentMeta = metadataDao.getMetadataSync() ?: DatasetMetadataEntity()
            metadataDao.upsert(
                currentMeta.copy(
                    datasetVersion = currentMeta.datasetVersion + 1,
                    lastModifiedTimestamp = now,
                    totalSpins = 0
                )
            )
        }
    }

    suspend fun updateAnalysisConfig(config: AnalysisConfig) {
        configDao.upsert(
            AnalysisConfigEntity(
                id = 1,
                wheelNeighbourRadius = config.wheelNeighbourRadius.coerceIn(1, 5),
                boardIncludeDiagonals = config.boardIncludeDiagonals,
                boardFamilyMode = config.boardFamilyMode.name,
                oppositeMode = config.oppositeMode.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Records a pre-spin accuracy test BEFORE observing the actual outcome.
     * Prevents duplicate test signatures for the same method + dataset version + candidates.
     */
    suspend fun recordPreSpinAccuracyTest(
        methodId: String,
        predictedNumbers: List<Int>
    ): RecordTestResult {
        val cleanNumbers = predictedNumbers.filter { RouletteConstants.isValidPocket(it) }.distinct()
        if (cleanNumbers.isEmpty()) {
            return RecordTestResult.Invalid("Select at least one valid pocket (0–36).")
        }
        val meta = metadataDao.getMetadataSync() ?: DatasetMetadataEntity()
        val spinsCount = spinDao.getAllChronologicalSync().size
        val sortedCsv = cleanNumbers.sorted().joinToString(",")
        val signature = "$methodId|v${meta.datasetVersion}|n$spinsCount|$sortedCsv"

        if (accuracyDao.findBySignature(signature) != null) {
            return RecordTestResult.DuplicatePrevented
        }

        val baseline = cleanNumbers.size.toDouble() / RouletteConstants.TOTAL_POCKETS.toDouble()
        val id = accuracyDao.insert(
            AccuracyTestEntity(
                methodId = methodId,
                predictedNumbersCsv = sortedCsv,
                actualOutcome = null,
                isCorrect = null,
                baselineProbability = baseline,
                datasetVersionAtCreation = meta.datasetVersion,
                spinCountAtCreation = spinsCount,
                createdAt = System.currentTimeMillis(),
                resolvedAt = null,
                status = "PENDING",
                testSignature = signature
            )
        )
        return RecordTestResult.Created(id)
    }

    /**
     * Evaluates a PENDING test against the actual observed spin outcome.
     * Completed test records are immutable and cannot be re-evaluated silently.
     */
    suspend fun resolveAccuracyTest(testId: Long, actualOutcome: Int, alsoAppendSpin: Boolean = true): Boolean {
        if (!RouletteConstants.isValidPocket(actualOutcome)) return false
        val existing = accuracyDao.getById(testId) ?: return false
        if (existing.status == "COMPLETED") return false

        val predicted = existing.predictedNumbersCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
        val isHit = actualOutcome in predicted
        accuracyDao.update(
            existing.copy(
                actualOutcome = actualOutcome,
                isCorrect = isHit,
                resolvedAt = System.currentTimeMillis(),
                status = "COMPLETED"
            )
        )
        if (alsoAppendSpin) {
            addSpins(listOf(actualOutcome), source = "accuracy_eval", notes = "Test #$testId")
        }
        return true
    }

    suspend fun deleteAccuracyTest(testId: Long) {
        accuracyDao.deleteById(testId)
    }

    suspend fun clearAllAccuracyTests() {
        accuracyDao.deleteAll()
    }

    suspend fun runAndSaveSimulation(sampleSize: Int): SimulationSummary {
        val summary = SimulationEngine.runIndependentSimulation(sampleSize)
        simulationDao.insert(
            SimulationRecordEntity(
                sampleSize = summary.sampleSize,
                countsCsv = summary.pocketCounts.joinToString(","),
                chiSquare = summary.chiSquare,
                maxDeviationPct = summary.maxDeviationPct,
                zeroCount = summary.zeroCount,
                redCount = summary.redCount,
                blackCount = summary.blackCount,
                evenCount = summary.evenCount,
                oddCount = summary.oddCount,
                lowCount = summary.lowCount,
                highCount = summary.highCount,
                dozenCountsCsv = summary.dozenCounts.joinToString(","),
                createdAt = summary.createdAt
            )
        )
        return summary
    }

    suspend fun clearSimulations() {
        simulationDao.deleteAll()
    }

    suspend fun getFullBackupData(): BackupBundle {
        return BackupBundle(
            spins = spinDao.getAllChronologicalSync(),
            metadata = metadataDao.getMetadataSync() ?: DatasetMetadataEntity(),
            config = configDao.getConfigSync() ?: AnalysisConfigEntity(),
            accuracyTests = accuracyDao.getAllSync(),
            simulations = simulationDao.getAllSync()
        )
    }

    suspend fun restoreFullBackup(bundle: BackupBundle, replaceExisting: Boolean = true) {
        db.withTransaction {
            if (replaceExisting) {
                spinDao.deleteAll()
                accuracyDao.deleteAll()
                simulationDao.deleteAll()
            }
            val validSpins = bundle.spins.filter { RouletteConstants.isValidPocket(it.number) }
                .map { it.copy(id = 0) }
            if (validSpins.isNotEmpty()) {
                spinDao.insertAll(validSpins)
            }
            val tests = bundle.accuracyTests.map { it.copy(id = 0) }
            if (tests.isNotEmpty()) {
                accuracyDao.insertAllIgnore(tests)
            }
            val sims = bundle.simulations.map { it.copy(id = 0) }
            if (sims.isNotEmpty()) {
                simulationDao.insertAll(sims)
            }
            configDao.upsert(bundle.config.copy(id = 1))
            val total = spinDao.getAllChronologicalSync().size
            metadataDao.upsert(
                bundle.metadata.copy(
                    id = 1,
                    totalSpins = total,
                    lastModifiedTimestamp = System.currentTimeMillis()
                )
            )
        }
    }

    private fun AnalysisConfigEntity?.toDomain(): AnalysisConfig {
        if (this == null) return AnalysisConfig()
        return AnalysisConfig(
            wheelNeighbourRadius = wheelNeighbourRadius.coerceIn(1, 5),
            boardIncludeDiagonals = boardIncludeDiagonals,
            boardFamilyMode = runCatching { BoardFamilyMode.valueOf(boardFamilyMode) }
                .getOrDefault(BoardFamilyMode.FINAL_DIGIT),
            oppositeMode = runCatching { OppositeMode.valueOf(oppositeMode) }
                .getOrDefault(OppositeMode.WHEEL_180)
        )
    }

    private fun SimulationRecordEntity.toDomain(): SimulationSummary {
        val counts = countsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
            .let { if (it.size == 37) it else List(37) { 0 } }
        val pcts = counts.map { if (sampleSize > 0) (it * 100.0) / sampleSize else 0.0 }
        val dozens = dozenCountsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
            .let { if (it.size == 3) it else listOf(0, 0, 0) }
        return SimulationSummary(
            sampleSize = sampleSize,
            pocketCounts = counts,
            pocketObservedPcts = pcts,
            chiSquare = chiSquare,
            maxDeviationPct = maxDeviationPct,
            zeroCount = zeroCount,
            redCount = redCount,
            blackCount = blackCount,
            evenCount = evenCount,
            oddCount = oddCount,
            lowCount = lowCount,
            highCount = highCount,
            dozenCounts = dozens,
            createdAt = createdAt
        )
    }
}

data class BackupBundle(
    val spins: List<SpinRecordEntity>,
    val metadata: DatasetMetadataEntity,
    val config: AnalysisConfigEntity,
    val accuracyTests: List<AccuracyTestEntity>,
    val simulations: List<SimulationRecordEntity>
)
