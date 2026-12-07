package com.example.data.export

import com.example.data.local.AccuracyTestEntity
import com.example.data.local.AnalysisConfigEntity
import com.example.data.local.DatasetMetadataEntity
import com.example.data.local.SimulationRecordEntity
import com.example.data.local.SpinRecordEntity
import com.example.data.repository.BackupBundle
import com.example.domain.AnalysisMethodDetail
import com.example.domain.InputParser
import com.example.domain.RouletteConstants
import com.example.domain.SimulationSummary
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CsvImportResult(
    val importedSpins: List<SpinRecordEntity>,
    val rejectedLines: List<String>
)

sealed interface BackupRestoreResult {
    data class Success(val bundle: BackupBundle) : BackupRestoreResult
    data class Failure(val reason: String) : BackupRestoreResult
}

@JsonClass(generateAdapter = true)
data class BackupPayloadDto(
    val formatVersion: Int = 3,
    val exportedAt: Long,
    val spins: List<SpinDto>,
    val datasetVersion: Int,
    val lastModifiedTimestamp: Long,
    val wheelNeighbourRadius: Int,
    val boardIncludeDiagonals: Boolean,
    val boardFamilyMode: String,
    val oppositeMode: String,
    val accuracyTests: List<AccuracyTestDto>,
    val simulations: List<SimulationDto>
)

@JsonClass(generateAdapter = true)
data class SpinDto(
    val number: Int,
    val timestamp: Long,
    val datasetVersion: Int,
    val source: String,
    val notes: String
)

@JsonClass(generateAdapter = true)
data class AccuracyTestDto(
    val methodId: String,
    val predictedNumbersCsv: String,
    val actualOutcome: Int?,
    val isCorrect: Boolean?,
    val baselineProbability: Double,
    val datasetVersionAtCreation: Int,
    val spinCountAtCreation: Int,
    val createdAt: Long,
    val resolvedAt: Long?,
    val status: String,
    val testSignature: String
)

@JsonClass(generateAdapter = true)
data class SimulationDto(
    val sampleSize: Int,
    val countsCsv: String,
    val chiSquare: Double,
    val maxDeviationPct: Double,
    val zeroCount: Int,
    val redCount: Int,
    val blackCount: Int,
    val evenCount: Int,
    val oddCount: Int,
    val lowCount: Int,
    val highCount: Int,
    val dozenCountsCsv: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class SignedBackupEnvelope(
    val sha256: String,
    val payloadJson: String
)

object CsvBackupManager {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(BackupPayloadDto::class.java)
    private val envelopeAdapter = moshi.adapter(SignedBackupEnvelope::class.java)

    fun exportSpinsToCsv(spins: List<SpinRecordEntity>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("id,number,timestamp,iso_datetime,dataset_version,source,notes")
        for (s in spins) {
            val safeNotes = s.notes.replace("\"", "\"\"")
            val dateStr = sdf.format(Date(s.timestamp))
            sb.appendLine("${s.id},${s.number},${s.timestamp},\"$dateStr\",${s.datasetVersion},${s.source},\"$safeNotes\"")
        }
        return sb.toString()
    }

    fun parseCsvSpins(csvContent: String): CsvImportResult {
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val imported = mutableListOf<SpinRecordEntity>()
        val rejected = mutableListOf<String>()
        val baseTime = System.currentTimeMillis()

        lines.forEachIndexed { index, line ->
            if (index == 0 && line.lowercase().contains("number")) {
                return@forEachIndexed
            }
            val cols = line.split(",")
            if (cols.size >= 2 && cols[0].trim().all { it.isDigit() } && cols[1].trim().all { it.isDigit() }) {
                val number = InputParser.parseSingleSpin(cols[1].trim())
                if (number != null) {
                    val ts = cols.getOrNull(2)?.trim()?.toLongOrNull() ?: (baseTime + index)
                    val ver = cols.getOrNull(4)?.trim()?.toIntOrNull() ?: 1
                    val src = cols.getOrNull(5)?.trim()?.ifEmpty { "csv" } ?: "csv"
                    imported.add(
                        SpinRecordEntity(
                            number = number,
                            timestamp = ts,
                            datasetVersion = ver,
                            source = src,
                            notes = "CSV import"
                        )
                    )
                } else {
                    rejected.add("Line ${index + 1}: $line")
                }
            } else {
                // Fallback: treat row as raw delimited spin numbers
                val parsed = InputParser.parseSpinInput(line)
                parsed.validNumbers.forEachIndexed { offset, num ->
                    imported.add(
                        SpinRecordEntity(
                            number = num,
                            timestamp = baseTime + index * 100L + offset,
                            datasetVersion = 1,
                            source = "csv"
                        )
                    )
                }
                parsed.invalidTokens.forEach { bad ->
                    rejected.add("Line ${index + 1}: invalid '$bad'")
                }
            }
        }
        return CsvImportResult(imported, rejected)
    }

    fun exportMethodReportCsv(detail: AnalysisMethodDetail): String {
        val sb = StringBuilder()
        sb.appendLine("method_id,method_title,sample_size,coverage_pct,status")
        sb.appendLine("${detail.methodId.id},\"${detail.title}\",${detail.sampleSize},${String.format(Locale.US, "%.2f", detail.coveragePct)},${detail.status.label}")
        sb.appendLine()
        sb.appendLine("category,count,observed_pct,theoretical_pct,delta_pct,pockets")
        detail.categories.forEach { c ->
            sb.appendLine("\"${c.label}\",${c.count},${String.format(Locale.US, "%.4f", c.observedPct)},${String.format(Locale.US, "%.4f", c.theoreticalPct)},${String.format(Locale.US, "%.4f", c.deltaPct)},\"${c.pocketsDescription}\"")
        }
        return sb.toString()
    }

    fun exportSimulationReportCsv(sim: SimulationSummary): String {
        val sb = StringBuilder()
        sb.appendLine("sample_size,chi_square,max_deviation_pct,zero,red,black,even,odd,low,high")
        sb.appendLine("${sim.sampleSize},${String.format(Locale.US, "%.4f", sim.chiSquare)},${String.format(Locale.US, "%.4f", sim.maxDeviationPct)},${sim.zeroCount},${sim.redCount},${sim.blackCount},${sim.evenCount},${sim.oddCount},${sim.lowCount},${sim.highCount}")
        sb.appendLine()
        sb.appendLine("pocket,count,observed_pct,theoretical_pct")
        for (n in 0..36) {
            sb.appendLine("$n,${sim.pocketCounts[n]},${String.format(Locale.US, "%.4f", sim.pocketObservedPcts[n])},${String.format(Locale.US, "%.4f", RouletteConstants.SINGLE_POCKET_PROB * 100.0)}")
        }
        return sb.toString()
    }

    fun exportFullBackupJson(bundle: BackupBundle): String {
        val payload = BackupPayloadDto(
            exportedAt = System.currentTimeMillis(),
            spins = bundle.spins.map { SpinDto(it.number, it.timestamp, it.datasetVersion, it.source, it.notes) },
            datasetVersion = bundle.metadata.datasetVersion,
            lastModifiedTimestamp = bundle.metadata.lastModifiedTimestamp,
            wheelNeighbourRadius = bundle.config.wheelNeighbourRadius,
            boardIncludeDiagonals = bundle.config.boardIncludeDiagonals,
            boardFamilyMode = bundle.config.boardFamilyMode,
            oppositeMode = bundle.config.oppositeMode,
            accuracyTests = bundle.accuracyTests.map {
                AccuracyTestDto(
                    methodId = it.methodId,
                    predictedNumbersCsv = it.predictedNumbersCsv,
                    actualOutcome = it.actualOutcome,
                    isCorrect = it.isCorrect,
                    baselineProbability = it.baselineProbability,
                    datasetVersionAtCreation = it.datasetVersionAtCreation,
                    spinCountAtCreation = it.spinCountAtCreation,
                    createdAt = it.createdAt,
                    resolvedAt = it.resolvedAt,
                    status = it.status,
                    testSignature = it.testSignature
                )
            },
            simulations = bundle.simulations.map {
                SimulationDto(
                    sampleSize = it.sampleSize,
                    countsCsv = it.countsCsv,
                    chiSquare = it.chiSquare,
                    maxDeviationPct = it.maxDeviationPct,
                    zeroCount = it.zeroCount,
                    redCount = it.redCount,
                    blackCount = it.blackCount,
                    evenCount = it.evenCount,
                    oddCount = it.oddCount,
                    lowCount = it.lowCount,
                    highCount = it.highCount,
                    dozenCountsCsv = it.dozenCountsCsv,
                    createdAt = it.createdAt
                )
            }
        )
        val payloadJson = payloadAdapter.toJson(payload)
        val envelope = SignedBackupEnvelope(
            sha256 = sha256(payloadJson),
            payloadJson = payloadJson
        )
        return envelopeAdapter.toJson(envelope)
    }

    fun parseFullBackupJson(json: String): BackupRestoreResult {
        return try {
            val envelope = envelopeAdapter.fromJson(json)
                ?: return BackupRestoreResult.Failure("Invalid backup envelope JSON.")
            val expectedHash = sha256(envelope.payloadJson)
            if (envelope.sha256 != expectedHash) {
                return BackupRestoreResult.Failure("Data integrity check failed (SHA-256 mismatch).")
            }
            val payload = payloadAdapter.fromJson(envelope.payloadJson)
                ?: return BackupRestoreResult.Failure("Corrupted backup payload.")

            val invalidSpin = payload.spins.any { !RouletteConstants.isValidPocket(it.number) }
            if (invalidSpin) {
                return BackupRestoreResult.Failure("Backup contains out-of-range roulette pockets (must be 0–36).")
            }

            val bundle = BackupBundle(
                spins = payload.spins.map {
                    SpinRecordEntity(
                        number = it.number,
                        timestamp = it.timestamp,
                        datasetVersion = it.datasetVersion,
                        source = it.source,
                        notes = it.notes
                    )
                },
                metadata = DatasetMetadataEntity(
                    id = 1,
                    datasetVersion = payload.datasetVersion,
                    lastModifiedTimestamp = payload.lastModifiedTimestamp,
                    totalSpins = payload.spins.size
                ),
                config = AnalysisConfigEntity(
                    id = 1,
                    wheelNeighbourRadius = payload.wheelNeighbourRadius.coerceIn(1, 5),
                    boardIncludeDiagonals = payload.boardIncludeDiagonals,
                    boardFamilyMode = payload.boardFamilyMode,
                    oppositeMode = payload.oppositeMode,
                    updatedAt = System.currentTimeMillis()
                ),
                accuracyTests = payload.accuracyTests.map {
                    AccuracyTestEntity(
                        methodId = it.methodId,
                        predictedNumbersCsv = it.predictedNumbersCsv,
                        actualOutcome = it.actualOutcome,
                        isCorrect = it.isCorrect,
                        baselineProbability = it.baselineProbability,
                        datasetVersionAtCreation = it.datasetVersionAtCreation,
                        spinCountAtCreation = it.spinCountAtCreation,
                        createdAt = it.createdAt,
                        resolvedAt = it.resolvedAt,
                        status = it.status,
                        testSignature = it.testSignature
                    )
                },
                simulations = payload.simulations.map {
                    SimulationRecordEntity(
                        sampleSize = it.sampleSize,
                        countsCsv = it.countsCsv,
                        chiSquare = it.chiSquare,
                        maxDeviationPct = it.maxDeviationPct,
                        zeroCount = it.zeroCount,
                        redCount = it.redCount,
                        blackCount = it.blackCount,
                        evenCount = it.evenCount,
                        oddCount = it.oddCount,
                        lowCount = it.lowCount,
                        highCount = it.highCount,
                        dozenCountsCsv = it.dozenCountsCsv,
                        createdAt = it.createdAt
                    )
                }
            )
            BackupRestoreResult.Success(bundle)
        } catch (e: Exception) {
            BackupRestoreResult.Failure(e.localizedMessage ?: "Failed to parse backup file.")
        }
    }

    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
