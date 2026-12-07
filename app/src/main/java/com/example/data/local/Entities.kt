package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "spin_records")
data class SpinRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: Int,
    val timestamp: Long,
    val datasetVersion: Int,
    val source: String = "manual",
    val notes: String = ""
)

@Entity(tableName = "dataset_metadata")
data class DatasetMetadataEntity(
    @PrimaryKey val id: Int = 1,
    val datasetVersion: Int = 1,
    val lastModifiedTimestamp: Long = 0L,
    val totalSpins: Int = 0
)

@Entity(tableName = "analysis_config")
data class AnalysisConfigEntity(
    @PrimaryKey val id: Int = 1,
    val wheelNeighbourRadius: Int = 2,
    val boardIncludeDiagonals: Boolean = true,
    val boardFamilyMode: String = "FINAL_DIGIT",
    val oppositeMode: String = "WHEEL_180",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "accuracy_tests",
    indices = [Index(value = ["testSignature"], unique = true)]
)
data class AccuracyTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val methodId: String,
    val predictedNumbersCsv: String,
    val actualOutcome: Int? = null,
    val isCorrect: Boolean? = null,
    val baselineProbability: Double,
    val datasetVersionAtCreation: Int,
    val spinCountAtCreation: Int,
    val createdAt: Long,
    val resolvedAt: Long? = null,
    val status: String = "PENDING", // PENDING, COMPLETED, NOT_EVALUATED
    val testSignature: String
)

@Entity(tableName = "simulation_records")
data class SimulationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
