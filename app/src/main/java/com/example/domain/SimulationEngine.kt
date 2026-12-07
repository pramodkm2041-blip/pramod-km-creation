package com.example.domain

import java.security.SecureRandom
import kotlin.math.abs
import kotlin.random.Random

object SimulationEngine {

    /**
     * Generates [sampleSize] independent uniform European Roulette outcomes (0..36).
     * Never produces betting recommendations or next-spin predictions.
     */
    fun runIndependentSimulation(
        sampleSize: Int,
        seed: Long? = null
    ): SimulationSummary {
        val safeN = sampleSize.coerceIn(10, 100_000)
        val counts = IntArray(RouletteConstants.TOTAL_POCKETS)

        if (seed != null) {
            val rng = Random(seed)
            repeat(safeN) {
                counts[rng.nextInt(RouletteConstants.TOTAL_POCKETS)]++
            }
        } else {
            val secureRng = SecureRandom()
            repeat(safeN) {
                counts[secureRng.nextInt(RouletteConstants.TOTAL_POCKETS)]++
            }
        }

        val expected = safeN * RouletteConstants.SINGLE_POCKET_PROB
        var chiSquare = 0.0
        var maxDeviationPct = 0.0
        val observedPcts = (0 until RouletteConstants.TOTAL_POCKETS).map { n ->
            val c = counts[n]
            val diff = c - expected
            chiSquare += (diff * diff) / expected
            val obsPct = (c * 100.0) / safeN
            val dev = abs(obsPct - RouletteConstants.SINGLE_POCKET_PROB * 100.0)
            if (dev > maxDeviationPct) maxDeviationPct = dev
            obsPct
        }

        val zeroCount = counts[0]
        val redCount = (1..36).filter { RouletteConstants.isRed(it) }.sumOf { counts[it] }
        val blackCount = (1..36).filter { RouletteConstants.isBlack(it) }.sumOf { counts[it] }
        val evenCount = (1..36).filter { RouletteConstants.isEven(it) }.sumOf { counts[it] }
        val oddCount = (1..36).filter { RouletteConstants.isOdd(it) }.sumOf { counts[it] }
        val lowCount = (1..18).sumOf { counts[it] }
        val highCount = (19..36).sumOf { counts[it] }
        val d1 = (1..12).sumOf { counts[it] }
        val d2 = (13..24).sumOf { counts[it] }
        val d3 = (25..36).sumOf { counts[it] }

        return SimulationSummary(
            sampleSize = safeN,
            pocketCounts = counts.toList(),
            pocketObservedPcts = observedPcts,
            chiSquare = chiSquare,
            maxDeviationPct = maxDeviationPct,
            zeroCount = zeroCount,
            redCount = redCount,
            blackCount = blackCount,
            evenCount = evenCount,
            oddCount = oddCount,
            lowCount = lowCount,
            highCount = highCount,
            dozenCounts = listOf(d1, d2, d3),
            createdAt = System.currentTimeMillis()
        )
    }
}
