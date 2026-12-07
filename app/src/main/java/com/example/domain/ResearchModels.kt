package com.example.domain

enum class AnalysisMethodId(
    val id: String,
    val title: String,
    val shortTitle: String,
    val isInFlashWindow: Boolean
) {
    WHEEL_NEIGHBOUR("wheel_neighbour", "Wheel Neighbour Analysis", "Wheel Neighbour", true),
    BOARD_NEIGHBOUR("board_neighbour", "Board Neighbour Analysis", "Board Neighbour", true),
    BOARD_FAMILY("board_family", "Board Family Analysis", "Board Family", true),
    OPPOSITE_NUMBER("opposite_number", "Opposite Number Historical Analysis", "Opposite Number", true),
    FREQUENCY("frequency", "Frequency Analysis", "Frequency", true),
    GAP("gap", "Gap Analysis", "Gap Analysis", true),
    RED_BLACK("red_black", "Colour Distribution (Red/Black)", "Colour Dist.", true),
    EVEN_ODD("even_odd", "Even/Odd Distribution", "Even / Odd", true),
    FIRST_DOZEN("first_dozen", "First Dozen (1–12)", "1st Dozen", false),
    SECOND_DOZEN("second_dozen", "Second Dozen (13–24)", "2nd Dozen", false),
    THIRD_DOZEN("third_dozen", "Third Dozen (25–36)", "3rd Dozen", false),
    SIX_NUMBER_LINE("six_number_line", "Six-Number Line Distribution", "6-Num Line", false),
    THREE_NUMBER_STREET("three_number_street", "Three-Number Street Distribution", "3-Num Street", false),
    COLUMN_DISTRIBUTION("column_distribution", "Column Distribution", "Column Dist.", false),
    HIGH_LOW("high_low", "High/Low Distribution", "High / Low", false);

    companion object {
        fun fromId(id: String): AnalysisMethodId =
            entries.find { it.id == id } ?: FREQUENCY
    }
}

enum class CalculationStatus(val label: String) {
    EMPTY("No Data"),
    INSUFFICIENT("Low Sample (<30)"),
    READY("Calculated")
}

data class FlashCellSummary(
    val id: String,
    val methodId: AnalysisMethodId,
    val title: String,
    val sampleSize: Int,
    val primaryMetric: String,
    val distributionSummary: String,
    val status: CalculationStatus,
    val dataCoveragePct: Double,
    val lastUpdatedTimestamp: Long?,
    val futureNineNumbers: List<Int>
)

data class ProbabilityCellSummary(
    val id: String,
    val title: String,
    val theoreticalPct: Double,
    val observedPct: Double,
    val observedCount: Int,
    val sampleSize: Int,
    val deltaPct: Double,
    val zScore: Double,
    val explanation: String,
    val simulationPct: Double?,
    val simulationSampleSize: Int
)

data class CategoryRow(
    val label: String,
    val count: Int,
    val observedPct: Double,
    val theoreticalPct: Double,
    val deltaPct: Double,
    val pocketsDescription: String
)

data class AnalysisMethodDetail(
    val methodId: AnalysisMethodId,
    val title: String,
    val definition: String,
    val calculationRules: String,
    val sampleSize: Int,
    val coveragePct: Double,
    val status: CalculationStatus,
    val categories: List<CategoryRow>,
    val chartLabels: List<String>,
    val chartObservedValues: List<Double>,
    val chartTheoreticalValues: List<Double>,
    val futureNineSuggestions: List<Int>,
    val detailedExplanation: String
)

data class CandidateNumber(
    val number: Int,
    val compositeScore: Double,
    val observedCount: Int,
    val observedPct: Double,
    val currentGap: Int,
    val primarySignal: String
)

data class AccuracyTrendPoint(
    val index: Int,
    val cumulativeAccuracyPct: Double,
    val baselinePct: Double,
    val timestamp: Long
)

data class MethodAccuracyRow(
    val methodId: String,
    val methodTitle: String,
    val totalValidTests: Int,
    val correctTests: Int,
    val accuracyPct: Double?, // null => "Not Evaluated"
    val baselinePct: Double
)

data class AccuracySummary(
    val totalCompletedTests: Int,
    val totalPendingTests: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val accuracyPct: Double?,
    val ciLowerPct: Double,
    val ciUpperPct: Double,
    val baselinePct: Double,
    val insufficientSample: Boolean,
    val trendPoints: List<AccuracyTrendPoint>,
    val methodBreakdown: List<MethodAccuracyRow>
)

data class PocketStat(
    val number: Int,
    val count: Int,
    val observedPct: Double,
    val theoreticalPct: Double,
    val currentGap: Int,
    val maxGap: Int,
    val zScore: Double
)

data class SpinInputModel(
    val id: Long,
    val number: Int,
    val timestamp: Long,
    val datasetVersion: Int,
    val source: String
)

data class AccuracyTestInputModel(
    val id: Long,
    val methodId: String,
    val predictedNumbers: List<Int>,
    val actualOutcome: Int?,
    val isCorrect: Boolean?,
    val baselineProbability: Double,
    val datasetVersionAtCreation: Int,
    val createdAt: Long,
    val resolvedAt: Long?,
    val status: String
)

data class SimulationSummary(
    val sampleSize: Int,
    val pocketCounts: List<Int>, // 37 items for 0..36
    val pocketObservedPcts: List<Double>,
    val chiSquare: Double,
    val maxDeviationPct: Double,
    val zeroCount: Int,
    val redCount: Int,
    val blackCount: Int,
    val evenCount: Int,
    val oddCount: Int,
    val lowCount: Int,
    val highCount: Int,
    val dozenCounts: List<Int>, // D1, D2, D3
    val createdAt: Long
)

data class ResearchSnapshot(
    val totalSpins: Int,
    val uniqueNumbersCount: Int,
    val latestSpin: SpinInputModel?,
    val lastUpdatedTimestamp: Long?,
    val datasetVersion: Int,
    val pocketStats: List<PocketStat>,
    val chiSquareOverall: Double,
    val flashCells: List<FlashCellSummary>,
    val probabilityCells: List<ProbabilityCellSummary>,
    val methodDetails: Map<AnalysisMethodId, AnalysisMethodDetail>,
    val nextProbableNine: List<CandidateNumber>,
    val accuracySummary: AccuracySummary,
    val latestSimulation: SimulationSummary?
)
