package com.example

import com.example.data.export.BackupRestoreResult
import com.example.data.export.CsvBackupManager
import com.example.data.local.SpinRecordEntity
import com.example.domain.AccuracyTestInputModel
import com.example.domain.AnalysisConfig
import com.example.domain.AnalysisMethodId
import com.example.domain.BoardFamilyMode
import com.example.domain.InputParser
import com.example.domain.OppositeMode
import com.example.domain.PocketColor
import com.example.domain.RouletteConstants
import com.example.domain.SimulationEngine
import com.example.domain.SpinInputModel
import com.example.domain.StatisticalCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatisticalEngineTest {

    @Test
    fun `every pocket 0 to 36 is valid and partitions cleanly`() {
        for (n in 0..36) {
            assertTrue("Pocket $n should be valid", RouletteConstants.isValidPocket(n))
        }
        assertFalse(RouletteConstants.isValidPocket(-1))
        assertFalse(RouletteConstants.isValidPocket(37))
        assertEquals(37, RouletteConstants.WHEEL_ORDER.size)
        assertEquals((0..36).toSet(), RouletteConstants.WHEEL_ORDER.toSet())
    }

    @Test
    fun `zero is isolated from red black even odd high low dozens and columns`() {
        assertEquals(PocketColor.ZERO, RouletteConstants.colorOf(0))
        assertTrue(RouletteConstants.isZero(0))
        assertFalse(RouletteConstants.isRed(0))
        assertFalse(RouletteConstants.isBlack(0))
        assertFalse(RouletteConstants.isEven(0))
        assertFalse(RouletteConstants.isOdd(0))
        assertFalse(RouletteConstants.isLow(0))
        assertFalse(RouletteConstants.isHigh(0))
        assertEquals(0, RouletteConstants.dozenOf(0))
        assertEquals(0, RouletteConstants.columnOf(0))
        assertEquals(0, RouletteConstants.streetOf(0))
        assertEquals(0, RouletteConstants.lineOf(0))

        assertEquals(18, (1..36).count { RouletteConstants.isRed(it) })
        assertEquals(18, (1..36).count { RouletteConstants.isBlack(it) })
        assertEquals(18, (1..36).count { RouletteConstants.isEven(it) })
        assertEquals(18, (1..36).count { RouletteConstants.isOdd(it) })
        assertEquals(18, (1..36).count { RouletteConstants.isLow(it) })
        assertEquals(18, (1..36).count { RouletteConstants.isHigh(it) })
    }

    @Test
    fun `bulk parser supports comma space newline preserves repeats and rejects invalid tokens`() {
        val raw = "0, 32 15\n15, 37, -1, 00, abc, 36\n0"
        val res = InputParser.parseSpinInput(raw)
        assertEquals(listOf(0, 32, 15, 15, 36, 0), res.validNumbers)
        assertEquals(listOf("37", "-1", "00", "abc"), res.invalidTokens)
    }

    @Test
    fun `wheel neighbours board neighbours family and opposite mappings are consistent`() {
        val wheelN = RouletteConstants.wheelNeighbours(0, radius = 2)
        assertEquals(listOf(3, 26, 0, 32, 15), wheelN)

        val boardN = RouletteConstants.boardNeighbours(0, includeDiagonals = true)
        assertEquals(listOf(0, 1, 2, 3), boardN)

        val finale7 = RouletteConstants.boardFamilyMembers(17, BoardFamilyMode.FINAL_DIGIT)
        assertEquals(listOf(7, 17, 27), finale7)

        val oppComp = RouletteConstants.oppositeNumbers(1, OppositeMode.COMPLEMENT_37)
        assertEquals(listOf(36), oppComp)

        val oppWheel = RouletteConstants.oppositeNumbers(0, OppositeMode.WHEEL_180)
        assertEquals(2, oppWheel.size)
    }

    @Test
    fun `all 15 analysis methods and both 9 cell windows calculate deterministically`() {
        val numbers = listOf(0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 15, 15, 0, 19, 4, 21, 2, 25, 17, 34)
        val spins = numbers.mapIndexed { i, n ->
            SpinInputModel(id = i + 1L, number = n, timestamp = 1000L + i, datasetVersion = 1, source = "test")
        }
        val sim = SimulationEngine.runIndependentSimulation(1000, seed = 42L)
        val snapshot = StatisticalCalculator.calculate(
            chronologicalSpins = spins,
            config = AnalysisConfig(),
            accuracyTests = emptyList(),
            latestSimulation = sim,
            datasetVersion = 1,
            lastUpdatedTimestamp = 9999L
        )

        assertEquals(30, snapshot.totalSpins)
        assertEquals(9, snapshot.flashCells.size)
        assertEquals(9, snapshot.probabilityCells.size)
        assertEquals(15, snapshot.methodDetails.size)
        assertEquals(9, snapshot.nextProbableNine.size)
        assertEquals(9, snapshot.nextProbableNine.map { it.number }.distinct().size)

        // Repeated 15 appears 3 times -> 10.0%
        val p15 = snapshot.pocketStats.first { it.number == 15 }
        assertEquals(3, p15.count)

        // Zero appears twice -> isolated from Red/Black
        val rb = snapshot.methodDetails[AnalysisMethodId.RED_BLACK]!!
        assertEquals(30, rb.categories.sumOf { it.count })
        assertEquals(2, rb.categories[2].count)
    }

    @Test
    fun `accuracy summary computes formula wilson CI and not evaluated states`() {
        val tests = listOf(
            AccuracyTestInputModel(1L, "composite_9", listOf(0, 1, 2, 3, 4, 5, 6, 7, 8), 5, true, 9.0 / 37.0, 1, 100L, 200L, "COMPLETED"),
            AccuracyTestInputModel(2L, "composite_9", listOf(0, 1, 2, 3, 4, 5, 6, 7, 8), 20, false, 9.0 / 37.0, 2, 300L, 400L, "COMPLETED"),
            AccuracyTestInputModel(3L, "frequency", listOf(10, 11, 12, 13, 14, 15, 16, 17, 18), null, null, 9.0 / 37.0, 2, 500L, null, "PENDING")
        )
        val summary = StatisticalCalculator.computeAccuracySummary(tests)
        assertEquals(2, summary.totalCompletedTests)
        assertEquals(1, summary.totalPendingTests)
        assertEquals(1, summary.correctCount)
        assertEquals(1, summary.incorrectCount)
        assertEquals(50.0, summary.accuracyPct!!, 0.001)
        assertTrue(summary.ciLowerPct < 50.0 && summary.ciUpperPct > 50.0)
        assertTrue(summary.insufficientSample)

        val freqRow = summary.methodBreakdown.first { it.methodId == "frequency" }
        assertNull(freqRow.accuracyPct) // "Not Evaluated"
    }

    @Test
    fun `simulation engine produces exact sample size and valid pocket counts`() {
        val sim = SimulationEngine.runIndependentSimulation(5000, seed = 1234L)
        assertEquals(5000, sim.sampleSize)
        assertEquals(37, sim.pocketCounts.size)
        assertEquals(5000, sim.pocketCounts.sum())
        assertEquals(5000, sim.zeroCount + sim.redCount + sim.blackCount)
        assertEquals(5000, sim.zeroCount + sim.evenCount + sim.oddCount)
        assertEquals(5000, sim.zeroCount + sim.lowCount + sim.highCount)
        assertTrue(sim.chiSquare > 0.0)
    }

    @Test
    fun `csv export and import preserves repeated spins and rejects invalid rows`() {
        val spins = listOf(
            SpinRecordEntity(1, 0, 1000L, 1, "manual"),
            SpinRecordEntity(2, 17, 2000L, 1, "manual"),
            SpinRecordEntity(3, 17, 3000L, 1, "manual")
        )
        val csv = CsvBackupManager.exportSpinsToCsv(spins)
        val imported = CsvBackupManager.parseCsvSpins(csv)
        assertEquals(listOf(0, 17, 17), imported.importedSpins.map { it.number })
        assertTrue(imported.rejectedLines.isEmpty())
    }

    @Test
    fun `backup json detects tampering via sha256 checksum`() {
        val bundle = com.example.data.repository.BackupBundle(
            spins = listOf(SpinRecordEntity(1, 7, 1000L, 1, "manual")),
            metadata = com.example.data.local.DatasetMetadataEntity(1, 1, 1000L, 1),
            config = com.example.data.local.AnalysisConfigEntity(),
            accuracyTests = emptyList(),
            simulations = emptyList()
        )
        val json = CsvBackupManager.exportFullBackupJson(bundle)
        val ok = CsvBackupManager.parseFullBackupJson(json)
        assertTrue(ok is BackupRestoreResult.Success)

        val tampered = json.replace("\\\"number\\\":7", "\\\"number\\\":99")
        val fail = CsvBackupManager.parseFullBackupJson(tampered)
        assertTrue(fail is BackupRestoreResult.Failure)
    }

    @Test
    fun `bilingual English and Nepali catalogs are populated and AI offline audit matches total spins`() {
        val en = com.example.ui.i18n.StringsCatalog.English
        val ne = com.example.ui.i18n.StringsCatalog.Nepali
        assertTrue(en.flashWindowTitle.isNotBlank() && ne.flashWindowTitle.isNotBlank())
        assertTrue(en.probWindowTitle.isNotBlank() && ne.probWindowTitle.isNotBlank())

        val spins = listOf(0, 1, 2, 17, 32).mapIndexed { idx, n ->
            SpinInputModel(idx + 1L, n, 1000L + idx, 1, "manual")
        }
        val snapshot = StatisticalCalculator.calculate(
            chronologicalSpins = spins,
            config = AnalysisConfig(),
            accuracyTests = emptyList(),
            latestSimulation = null,
            datasetVersion = 1,
            lastUpdatedTimestamp = 1004L
        )
        val audit = com.example.data.ai.AiResearchAssistant.generateOfflineExplanation("check consistency", snapshot)
        assertTrue(audit.contains("Exact match: true"))
    }
}
