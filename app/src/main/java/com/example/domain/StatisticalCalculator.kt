package com.example.domain

import kotlin.math.abs
import kotlin.math.sqrt

object StatisticalCalculator {

    fun calculate(
        chronologicalSpins: List<SpinInputModel>,
        config: AnalysisConfig,
        accuracyTests: List<AccuracyTestInputModel>,
        latestSimulation: SimulationSummary?,
        datasetVersion: Int,
        lastUpdatedTimestamp: Long?
    ): ResearchSnapshot {
        val total = chronologicalSpins.size
        val counts = IntArray(RouletteConstants.TOTAL_POCKETS)
        val lastSeenIndex = IntArray(RouletteConstants.TOTAL_POCKETS) { -1 }
        val maxGaps = IntArray(RouletteConstants.TOTAL_POCKETS) { 0 }

        chronologicalSpins.forEachIndexed { idx, spin ->
            val n = spin.number
            if (RouletteConstants.isValidPocket(n)) {
                counts[n]++
                val gap = if (lastSeenIndex[n] == -1) idx else idx - lastSeenIndex[n] - 1
                if (gap > maxGaps[n]) maxGaps[n] = gap
                lastSeenIndex[n] = idx
            }
        }

        val currentGaps = IntArray(RouletteConstants.TOTAL_POCKETS) { n ->
            if (total == 0) 0
            else if (lastSeenIndex[n] == -1) total
            else (total - 1) - lastSeenIndex[n]
        }

        for (n in 0 until RouletteConstants.TOTAL_POCKETS) {
            if (currentGaps[n] > maxGaps[n]) {
                maxGaps[n] = currentGaps[n]
            }
        }

        val pocketStats = (0 until RouletteConstants.TOTAL_POCKETS).map { n ->
            val count = counts[n]
            val obsPct = if (total > 0) (count * 100.0) / total else 0.0
            val theoPct = RouletteConstants.SINGLE_POCKET_PROB * 100.0
            val z = computeZScore(count, total, RouletteConstants.SINGLE_POCKET_PROB)
            PocketStat(
                number = n,
                count = count,
                observedPct = obsPct,
                theoreticalPct = theoPct,
                currentGap = currentGaps[n],
                maxGap = maxGaps[n],
                zScore = z
            )
        }

        val chiSquareOverall = if (total > 0) {
            val expected = total * RouletteConstants.SINGLE_POCKET_PROB
            (0 until RouletteConstants.TOTAL_POCKETS).sumOf { n ->
                val diff = counts[n] - expected
                (diff * diff) / expected
            }
        } else 0.0

        val uniqueCount = counts.count { it > 0 }
        val status = when {
            total == 0 -> CalculationStatus.EMPTY
            total < 30 -> CalculationStatus.INSUFFICIENT
            else -> CalculationStatus.READY
        }

        val coveragePct = (uniqueCount / 37.0) * 100.0
        val latestSpin = chronologicalSpins.lastOrNull()

        // Build all 15 analysis details deterministically
        val methodDetails = buildAllFifteenMethods(
            spins = chronologicalSpins,
            counts = counts,
            currentGaps = currentGaps,
            maxGaps = maxGaps,
            pocketStats = pocketStats,
            config = config,
            status = status,
            coveragePct = coveragePct
        )

        // Build 9-cell Historical Research Flash Window
        val flashCells = buildFlashCells(
            spins = chronologicalSpins,
            counts = counts,
            currentGaps = currentGaps,
            config = config,
            status = status,
            coveragePct = coveragePct,
            lastUpdatedTimestamp = lastUpdatedTimestamp,
            methodDetails = methodDetails
        )

        // Build 9-cell Probability & Simulation Window
        val probabilityCells = buildProbabilityCells(
            spins = chronologicalSpins,
            counts = counts,
            latestSimulation = latestSimulation
        )

        // Composite 9 probable numbers
        val nextProbableNine = computeCompositeNineCandidates(
            spins = chronologicalSpins,
            counts = counts,
            currentGaps = currentGaps,
            config = config
        )

        // Accuracy summary
        val accuracySummary = computeAccuracySummary(accuracyTests)

        return ResearchSnapshot(
            totalSpins = total,
            uniqueNumbersCount = uniqueCount,
            latestSpin = latestSpin,
            lastUpdatedTimestamp = lastUpdatedTimestamp,
            datasetVersion = datasetVersion,
            pocketStats = pocketStats,
            chiSquareOverall = chiSquareOverall,
            flashCells = flashCells,
            probabilityCells = probabilityCells,
            methodDetails = methodDetails,
            nextProbableNine = nextProbableNine,
            accuracySummary = accuracySummary,
            latestSimulation = latestSimulation
        )
    }

    fun computeZScore(observedCount: Int, sampleSize: Int, theoreticalProb: Double): Double {
        if (sampleSize <= 0 || theoreticalProb <= 0.0 || theoreticalProb >= 1.0) return 0.0
        val expected = sampleSize * theoreticalProb
        val stdDev = sqrt(sampleSize * theoreticalProb * (1.0 - theoreticalProb))
        return if (stdDev > 0.0) (observedCount - expected) / stdDev else 0.0
    }

    /**
     * 95% Wilson Score Confidence Interval (in percentage 0..100).
     */
    fun wilsonConfidenceInterval95(successes: Int, total: Int): Pair<Double, Double> {
        if (total <= 0) return 0.0 to 0.0
        val z = 1.95996398454
        val n = total.toDouble()
        val p = successes.toDouble() / n
        val z2 = z * z
        val denominator = 1.0 + z2 / n
        val center = (p + z2 / (2.0 * n)) / denominator
        val margin = (z * sqrt((p * (1.0 - p) + z2 / (4.0 * n)) / n)) / denominator
        val lower = ((center - margin).coerceIn(0.0, 1.0)) * 100.0
        val upper = ((center + margin).coerceIn(0.0, 1.0)) * 100.0
        return lower to upper
    }

    private fun buildAllFifteenMethods(
        spins: List<SpinInputModel>,
        counts: IntArray,
        currentGaps: IntArray,
        maxGaps: IntArray,
        pocketStats: List<PocketStat>,
        config: AnalysisConfig,
        status: CalculationStatus,
        coveragePct: Double
    ): Map<AnalysisMethodId, AnalysisMethodDetail> {
        val total = spins.size
        val map = linkedMapOf<AnalysisMethodId, AnalysisMethodDetail>()

        // 1. Wheel Neighbour
        val wheelFollowHits = countTransitionHits(spins) { prev, curr ->
            curr in RouletteConstants.wheelNeighbours(prev, config.wheelNeighbourRadius)
        }
        val wheelTransitions = (total - 1).coerceAtLeast(0)
        val wheelBandSize = config.wheelNeighbourRadius * 2 + 1
        val wheelTheoPct = (wheelBandSize / 37.0) * 100.0
        val wheelObsPct = if (wheelTransitions > 0) (wheelFollowHits * 100.0) / wheelTransitions else 0.0
        val wheelCandidates = if (spins.isNotEmpty()) {
            val anchor = spins.last().number
            val base = RouletteConstants.wheelNeighbours(anchor, config.wheelNeighbourRadius)
            fillToNine(base, pocketStats)
        } else {
            topNineByFrequency(pocketStats)
        }
        map[AnalysisMethodId.WHEEL_NEIGHBOUR] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.WHEEL_NEIGHBOUR,
            title = AnalysisMethodId.WHEEL_NEIGHBOUR.title,
            definition = "Measures how often spin t+1 lands within ±${config.wheelNeighbourRadius} pockets of spin t on the 37-pocket European wheel.",
            calculationRules = "Wheel Order: 0,32,15,19,4,21,2,25,17,34,6,27,13,36,11,30,8,23,10,5,24,16,33,1,20,14,31,9,22,18,29,7,28,12,35,3,26. Band size = $wheelBandSize pockets.",
            sampleSize = wheelTransitions,
            coveragePct = coveragePct,
            status = status,
            categories = listOf(
                CategoryRow("Within ±${config.wheelNeighbourRadius} Wheel Neighbours", wheelFollowHits, wheelObsPct, wheelTheoPct, wheelObsPct - wheelTheoPct, "$wheelBandSize pockets around previous spin"),
                CategoryRow("Outside Wheel Band", (wheelTransitions - wheelFollowHits).coerceAtLeast(0), if (wheelTransitions > 0) 100.0 - wheelObsPct else 0.0, 100.0 - wheelTheoPct, (if (wheelTransitions > 0) 100.0 - wheelObsPct else 0.0) - (100.0 - wheelTheoPct), "${37 - wheelBandSize} remaining pockets")
            ),
            chartLabels = listOf("Wheel Band", "Outside Band"),
            chartObservedValues = listOf(wheelObsPct, if (wheelTransitions > 0) 100.0 - wheelObsPct else 0.0),
            chartTheoreticalValues = listOf(wheelTheoPct, 100.0 - wheelTheoPct),
            futureNineSuggestions = wheelCandidates,
            detailedExplanation = "Under independent European spins, consecutive outcomes fall inside a $wheelBandSize-pocket arc with probability ${formatPct(wheelTheoPct)}. Historical deviation does not indicate rotor bias unless statistically significant across large samples."
        )

        // 2. Board Neighbour
        val boardFollowHits = countTransitionHits(spins) { prev, curr ->
            curr in RouletteConstants.boardNeighbours(prev, config.boardIncludeDiagonals)
        }
        val boardObsPct = if (wheelTransitions > 0) (boardFollowHits * 100.0) / wheelTransitions else 0.0
        val avgBoardSize = (0..36).map { RouletteConstants.boardNeighbours(it, config.boardIncludeDiagonals).size }.average()
        val boardTheoPct = (avgBoardSize / 37.0) * 100.0
        val boardCandidates = if (spins.isNotEmpty()) {
            val base = RouletteConstants.boardNeighbours(spins.last().number, config.boardIncludeDiagonals)
            fillToNine(base, pocketStats)
        } else topNineByFrequency(pocketStats)
        map[AnalysisMethodId.BOARD_NEIGHBOUR] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.BOARD_NEIGHBOUR,
            title = AnalysisMethodId.BOARD_NEIGHBOUR.title,
            definition = "Tracks consecutive transitions between adjacent cells on the standard 3×12 European betting felt layout (${if (config.boardIncludeDiagonals) "orthogonal + diagonal" else "orthogonal only"}).",
            calculationRules = "3×12 grid adjacency (0 borders 1, 2, 3). Average neighbourhood size ≈ ${String.format("%.2f", avgBoardSize)} pockets.",
            sampleSize = wheelTransitions,
            coveragePct = coveragePct,
            status = status,
            categories = listOf(
                CategoryRow("Adjacent Felt Neighbours", boardFollowHits, boardObsPct, boardTheoPct, boardObsPct - boardTheoPct, "Felt-adjacent to previous spin"),
                CategoryRow("Non-Adjacent Pockets", (wheelTransitions - boardFollowHits).coerceAtLeast(0), if (wheelTransitions > 0) 100.0 - boardObsPct else 0.0, 100.0 - boardTheoPct, 0.0, "Remaining pockets")
            ),
            chartLabels = listOf("Board Adj.", "Non-Adj."),
            chartObservedValues = listOf(boardObsPct, if (wheelTransitions > 0) 100.0 - boardObsPct else 0.0),
            chartTheoreticalValues = listOf(boardTheoPct, 100.0 - boardTheoPct),
            futureNineSuggestions = boardCandidates,
            detailedExplanation = "Layout adjacency is purely geometric on the betting table and has no physical connection to the roulette wheel rotor."
        )

        // 3. Board Family
        val familyRows = when (config.boardFamilyMode) {
            BoardFamilyMode.FINAL_DIGIT -> (0..9).map { digit ->
                val members = (0..36).filter { it % 10 == digit }
                val count = members.sumOf { counts[it] }
                val obs = if (total > 0) (count * 100.0) / total else 0.0
                val theo = (members.size / 37.0) * 100.0
                CategoryRow("Finale $digit", count, obs, theo, obs - theo, members.joinToString(","))
            }
            BoardFamilyMode.WHEEL_SECTOR -> listOf(
                Triple("Voisins du Zéro", RouletteConstants.VOISINS_DU_ZERO_SET, 17.0 / 37.0 * 100.0),
                Triple("Tiers du Cylindre", RouletteConstants.TIERS_DU_CYLINDRE_SET, 12.0 / 37.0 * 100.0),
                Triple("Orphelins", RouletteConstants.ORPHELINS_SET, 8.0 / 37.0 * 100.0)
            ).map { (name, set, theo) ->
                val count = set.sumOf { counts[it] }
                val obs = if (total > 0) (count * 100.0) / total else 0.0
                CategoryRow(name, count, obs, theo, obs - theo, set.sorted().joinToString(","))
            }
        }
        val topFamilyPockets = if (spins.isNotEmpty()) {
            val fam = RouletteConstants.boardFamilyMembers(spins.last().number, config.boardFamilyMode)
            fillToNine(fam, pocketStats)
        } else topNineByFrequency(pocketStats)
        map[AnalysisMethodId.BOARD_FAMILY] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.BOARD_FAMILY,
            title = AnalysisMethodId.BOARD_FAMILY.title,
            definition = "Groups numbers into documented board families: ${config.boardFamilyMode.label}.",
            calculationRules = "Configurable in Settings: Final-Digit endings (Finale 0–9) or French Wheel Sectors (Voisins 17, Tiers 12, Orphelins 8).",
            sampleSize = total,
            coveragePct = coveragePct,
            status = status,
            categories = familyRows,
            chartLabels = familyRows.map { it.label.take(9) },
            chartObservedValues = familyRows.map { it.observedPct },
            chartTheoreticalValues = familyRows.map { it.theoreticalPct },
            futureNineSuggestions = topFamilyPockets,
            detailedExplanation = "Compares observed historical counts across documented number families against exact pocket-count ratios."
        )

        // 4. Opposite Number
        val oppHits = countTransitionHits(spins) { prev, curr ->
            curr in RouletteConstants.oppositeNumbers(prev, config.oppositeMode)
        }
        val oppPocketCount = if (config.oppositeMode == OppositeMode.WHEEL_180) 2 else 1
        val oppTheoPct = (oppPocketCount / 37.0) * 100.0
        val oppObsPct = if (wheelTransitions > 0) (oppHits * 100.0) / wheelTransitions else 0.0
        val oppCandidates = if (spins.isNotEmpty()) {
            val opp = RouletteConstants.oppositeNumbers(spins.last().number, config.oppositeMode)
            val extended = opp.flatMap { RouletteConstants.wheelNeighbours(it, 1) }.distinct()
            fillToNine(extended, pocketStats)
        } else topNineByFrequency(pocketStats)
        map[AnalysisMethodId.OPPOSITE_NUMBER] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.OPPOSITE_NUMBER,
            title = AnalysisMethodId.OPPOSITE_NUMBER.title,
            definition = "Evaluates transitions from spin t to its opposite pocket(s) under ${config.oppositeMode.label}.",
            calculationRules = "Wheel-Opposite checks +18/+19 clockwise indices (2/37 = 5.41%). Complement checks 37−n (1/37 = 2.70%).",
            sampleSize = wheelTransitions,
            coveragePct = coveragePct,
            status = status,
            categories = listOf(
                CategoryRow("Opposite Target Hit", oppHits, oppObsPct, oppTheoPct, oppObsPct - oppTheoPct, config.oppositeMode.label),
                CategoryRow("Non-Opposite Outcome", (wheelTransitions - oppHits).coerceAtLeast(0), if (wheelTransitions > 0) 100.0 - oppObsPct else 0.0, 100.0 - oppTheoPct, 0.0, "Other pockets")
            ),
            chartLabels = listOf("Opposite", "Other"),
            chartObservedValues = listOf(oppObsPct, if (wheelTransitions > 0) 100.0 - oppObsPct else 0.0),
            chartTheoreticalValues = listOf(oppTheoPct, 100.0 - oppTheoPct),
            futureNineSuggestions = oppCandidates,
            detailedExplanation = "Measures consecutive spin transitions to diametrically opposite rotor pockets or arithmetic complements."
        )

        // 5. Frequency Analysis
        val sortedByFreq = pocketStats.sortedWith(compareByDescending<PocketStat> { it.count }.thenBy { it.number })
        val freqRows = sortedByFreq.take(12).map { p ->
            CategoryRow("Pocket ${p.number}", p.count, p.observedPct, p.theoreticalPct, p.observedPct - p.theoreticalPct, RouletteConstants.colorOf(p.number).name)
        }
        map[AnalysisMethodId.FREQUENCY] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.FREQUENCY,
            title = AnalysisMethodId.FREQUENCY.title,
            definition = "Exact historical count and percentage for each European Roulette pocket 0–36 versus 1/37 (2.7027%).",
            calculationRules = "Count(i) / N × 100 for i ∈ [0,36]. Repeated occurrences are preserved verbatim.",
            sampleSize = total,
            coveragePct = coveragePct,
            status = status,
            categories = freqRows,
            chartLabels = sortedByFreq.take(10).map { it.number.toString() },
            chartObservedValues = sortedByFreq.take(10).map { it.observedPct },
            chartTheoreticalValues = List(10) { RouletteConstants.SINGLE_POCKET_PROB * 100.0 },
            futureNineSuggestions = sortedByFreq.take(9).map { it.number },
            detailedExplanation = "Displays the highest-frequency pockets observed in the stored dataset. In independent trials, past hot numbers carry the exact same 1/37 probability on the next spin."
        )

        // 6. Gap Analysis
        val sortedByGap = pocketStats.sortedWith(compareByDescending<PocketStat> { it.currentGap }.thenBy { it.number })
        val gapRows = sortedByGap.take(12).map { p ->
            CategoryRow("Pocket ${p.number} (Gap ${p.currentGap})", p.count, p.observedPct, p.theoreticalPct, p.observedPct - p.theoreticalPct, "Max gap: ${p.maxGap}")
        }
        map[AnalysisMethodId.GAP] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.GAP,
            title = AnalysisMethodId.GAP.title,
            definition = "Tracks current spins elapsed since each pocket 0–36 last appeared, alongside historical maximum gap.",
            calculationRules = "Current Gap = (Total Spins − 1) − LastIndex(n). Theoretical expected waiting time = 37 spins.",
            sampleSize = total,
            coveragePct = coveragePct,
            status = status,
            categories = gapRows,
            chartLabels = sortedByGap.take(10).map { it.number.toString() },
            chartObservedValues = sortedByGap.take(10).map { it.currentGap.toDouble() },
            chartTheoreticalValues = List(10) { 36.0 },
            futureNineSuggestions = sortedByGap.take(9).map { it.number },
            detailedExplanation = "Avoid the Gambler's Fallacy: a long gap does not make a pocket 'due' on a memoryless wheel (probability remains 1/37)."
        )

        // 7. Red/Black Analysis (Zero separated!)
        val zeroCount = counts[0]
        val redCount = (1..36).filter { RouletteConstants.isRed(it) }.sumOf { counts[it] }
        val blackCount = (1..36).filter { RouletteConstants.isBlack(it) }.sumOf { counts[it] }
        val rbRows = listOf(
            buildCatRow("Red (18 pockets)", redCount, total, RouletteConstants.RED_PROB * 100.0, "1,3,5,7,9,12,14,16,18,19,21,23,25,27,30,32,34,36"),
            buildCatRow("Black (18 pockets)", blackCount, total, RouletteConstants.BLACK_PROB * 100.0, "2,4,6,8,10,11,13,15,17,20,22,24,26,28,29,31,33,35"),
            buildCatRow("Zero (0)", zeroCount, total, RouletteConstants.ZERO_PROB * 100.0, "0 (Excluded from Red/Black)")
        )
        val dominantColorPockets = if (redCount >= blackCount) {
            pocketStats.filter { RouletteConstants.isRed(it.number) }.sortedByDescending { it.count }.take(9).map { it.number }
        } else {
            pocketStats.filter { RouletteConstants.isBlack(it.number) }.sortedByDescending { it.count }.take(9).map { it.number }
        }
        map[AnalysisMethodId.RED_BLACK] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.RED_BLACK,
            title = AnalysisMethodId.RED_BLACK.title,
            definition = "Colour distribution separating Red (18/37), Black (18/37), and Zero (1/37).",
            calculationRules = "Zero (0) is isolated from Red and Black per European Roulette rules.",
            sampleSize = total,
            coveragePct = coveragePct,
            status = status,
            categories = rbRows,
            chartLabels = listOf("Red", "Black", "Zero"),
            chartObservedValues = rbRows.map { it.observedPct },
            chartTheoreticalValues = rbRows.map { it.theoreticalPct },
            futureNineSuggestions = dominantColorPockets,
            detailedExplanation = "Theoretical probability is 48.6486% Red, 48.6486% Black, and 2.7027% Zero."
        )

        // 8. Even/Odd Analysis (Zero separated!)
        val evenCount = (1..36).filter { RouletteConstants.isEven(it) }.sumOf { counts[it] }
        val oddCount = (1..36).filter { RouletteConstants.isOdd(it) }.sumOf { counts[it] }
        val eoRows = listOf(
            buildCatRow("Even (2–36)", evenCount, total, RouletteConstants.EVEN_PROB * 100.0, "18 pockets"),
            buildCatRow("Odd (1–35)", oddCount, total, RouletteConstants.ODD_PROB * 100.0, "18 pockets"),
            buildCatRow("Zero (0)", zeroCount, total, RouletteConstants.ZERO_PROB * 100.0, "0 (Excluded from Even/Odd)")
        )
        val parityPockets = if (evenCount >= oddCount) {
            pocketStats.filter { RouletteConstants.isEven(it.number) }.sortedByDescending { it.count }.take(9).map { it.number }
        } else {
            pocketStats.filter { RouletteConstants.isOdd(it.number) }.sortedByDescending { it.count }.take(9).map { it.number }
        }
        map[AnalysisMethodId.EVEN_ODD] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.EVEN_ODD,
            title = AnalysisMethodId.EVEN_ODD.title,
            definition = "Parity distribution separating Even (18/37), Odd (18/37), and Zero (1/37).",
            calculationRules = "Zero (0) is treated as neither Even nor Odd in European Roulette.",
            sampleSize = total,
            coveragePct = coveragePct,
            status = status,
            categories = eoRows,
            chartLabels = listOf("Even", "Odd", "Zero"),
            chartObservedValues = eoRows.map { it.observedPct },
            chartTheoreticalValues = eoRows.map { it.theoreticalPct },
            futureNineSuggestions = parityPockets,
            detailedExplanation = "Theoretical parity probability is 18/37 = 48.6486% each, with 1/37 = 2.7027% Zero."
        )

        // 9, 10, 11. First, Second, Third Dozen
        val d1Count = (1..12).sumOf { counts[it] }
        val d2Count = (13..24).sumOf { counts[it] }
        val d3Count = (25..36).sumOf { counts[it] }
        val dozenConfigs = listOf(
            Triple(AnalysisMethodId.FIRST_DOZEN, 1..12, d1Count),
            Triple(AnalysisMethodId.SECOND_DOZEN, 13..24, d2Count),
            Triple(AnalysisMethodId.THIRD_DOZEN, 25..36, d3Count)
        )
        dozenConfigs.forEach { (method, range, dCount) ->
            val rows = listOf(
                buildCatRow("${method.shortTitle} (${range.first}–${range.last})", dCount, total, RouletteConstants.DOZEN_PROB * 100.0, "${range.first}..${range.last}"),
                buildCatRow("Other Dozens", (total - dCount - zeroCount).coerceAtLeast(0), total, 24.0 / 37.0 * 100.0, "24 pockets"),
                buildCatRow("Zero (0)", zeroCount, total, RouletteConstants.ZERO_PROB * 100.0, "0")
            )
            val candidates = pocketStats.filter { it.number in range }.sortedByDescending { it.count }.take(9).map { it.number }
            map[method] = AnalysisMethodDetail(
                methodId = method,
                title = method.title,
                definition = "Evaluates historical share of ${range.first}–${range.last} (12 pockets) against 12/37 (32.4324%).",
                calculationRules = "Counts spins in ${range.first}..${range.last} divided by total spins N.",
                sampleSize = total,
                coveragePct = coveragePct,
                status = status,
                categories = rows,
                chartLabels = listOf(method.shortTitle, "Other", "Zero"),
                chartObservedValues = rows.map { it.observedPct },
                chartTheoreticalValues = rows.map { it.theoreticalPct },
                futureNineSuggestions = candidates,
                detailedExplanation = "Each dozen covers 12 of 37 pockets (32.4324%). Zero (2.7027%) belongs to no dozen."
            )
        }

        // 12. Six-Number Line Distribution
        val lineRows = (1..6).map { lineIdx ->
            val start = (lineIdx - 1) * 6 + 1
            val end = lineIdx * 6
            val count = (start..end).sumOf { counts[it] }
            buildCatRow("Line $lineIdx ($start–$end)", count, total, RouletteConstants.LINE_PROB * 100.0, "$start..$end")
        } + buildCatRow("Zero (0)", zeroCount, total, RouletteConstants.ZERO_PROB * 100.0, "0")
        val topLineRange = (1..6).maxByOrNull { lineIdx ->
            val start = (lineIdx - 1) * 6 + 1
            (start..(lineIdx * 6)).sumOf { counts[it] }
        } ?: 1
        val lineStart = (topLineRange - 1) * 6 + 1
        val lineCandidates = fillToNine((lineStart..(topLineRange * 6)).toList(), pocketStats)
        map[AnalysisMethodId.SIX_NUMBER_LINE] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.SIX_NUMBER_LINE,
            title = AnalysisMethodId.SIX_NUMBER_LINE.title,
            definition = "Analyzes the 6 Six-Number Lines (Double Streets: 1–6, 7–12, 13–18, 19–24, 25–30, 31–36) plus Zero.",
            calculationRules = "Each line covers 6/37 = 16.2162% theoretical probability.",
            sampleSize = total,
            coveragePct = coveragePct,
            status = status,
            categories = lineRows,
            chartLabels = (1..6).map { "L$it" } + "0",
            chartObservedValues = lineRows.map { it.observedPct },
            chartTheoreticalValues = lineRows.map { it.theoreticalPct },
            futureNineSuggestions = lineCandidates,
            detailedExplanation = "Tracks historical density across six consecutive double-streets of 6 pockets each."
        )

        // 13. Three-Number Street Distribution
        val streetRows = (1..12).map { s ->
            val start = (s - 1) * 3 + 1
            val end = s * 3
            val count = (start..end).sumOf { counts[it] }
            buildCatRow("Street $s ($start–$end)", count, total, RouletteConstants.STREET_PROB * 100.0, "$start,$start+1,$end")
        } + buildCatRow("Zero (0)", zeroCount, total, RouletteConstants.ZERO_PROB * 100.0, "0")
        val topStreets = (1..12).sortedByDescending { s ->
            val start = (s - 1) * 3 + 1
            (start..(s * 3)).sumOf { counts[it] }
        }.take(3).flatMap { s ->
            val start = (s - 1) * 3 + 1
            (start..(s * 3)).toList()
        }
        map[AnalysisMethodId.THREE_NUMBER_STREET] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.THREE_NUMBER_STREET,
            title = AnalysisMethodId.THREE_NUMBER_STREET.title,
            definition = "Analyzes all 12 Three-Number Streets (rows of 3 on the felt: 1–3 up to 34–36) plus Zero.",
            calculationRules = "Each street covers 3/37 = 8.1081% theoretical probability.",
            sampleSize = total,
            coveragePct = coveragePct,
            status = status,
            categories = streetRows,
            chartLabels = (1..12).map { "S$it" } + "0",
            chartObservedValues = streetRows.map { it.observedPct },
            chartTheoreticalValues = streetRows.map { it.theoreticalPct },
            futureNineSuggestions = topStreets.take(9),
            detailedExplanation = "Measures historical balance across the 12 horizontal three-number streets."
        )

        // 14. Column Distribution
        val c1Count = (1..36).filter { RouletteConstants.columnOf(it) == 1 }.sumOf { counts[it] }
        val c2Count = (1..36).filter { RouletteConstants.columnOf(it) == 2 }.sumOf { counts[it] }
        val c3Count = (1..36).filter { RouletteConstants.columnOf(it) == 3 }.sumOf { counts[it] }
        val colRows = listOf(
            buildCatRow("Column 1 (1,4..34)", c1Count, total, RouletteConstants.COLUMN_PROB * 100.0, "12 pockets"),
            buildCatRow("Column 2 (2,5..35)", c2Count, total, RouletteConstants.COLUMN_PROB * 100.0, "12 pockets"),
            buildCatRow("Column 3 (3,6..36)", c3Count, total, RouletteConstants.COLUMN_PROB * 100.0, "12 pockets"),
            buildCatRow("Zero (0)", zeroCount, total, RouletteConstants.ZERO_PROB * 100.0, "0")
        )
        val topCol = listOf(1 to c1Count, 2 to c2Count, 3 to c3Count).maxByOrNull { it.second }?.first ?: 1
        val colCandidates = pocketStats.filter { RouletteConstants.columnOf(it.number) == topCol }
            .sortedByDescending { it.count }.take(9).map { it.number }
        map[AnalysisMethodId.COLUMN_DISTRIBUTION] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.COLUMN_DISTRIBUTION,
            title = AnalysisMethodId.COLUMN_DISTRIBUTION.title,
            definition = "Distribution across the 3 layout columns (12 pockets each = 32.4324%) and Zero (2.7027%).",
            calculationRules = "Col 1: n≡1(mod 3), Col 2: n≡2(mod 3), Col 3: n≡0(mod 3) for n∈[1,36].",
            sampleSize = total,
            coveragePct = coveragePct,
            status = status,
            categories = colRows,
            chartLabels = listOf("Col 1", "Col 2", "Col 3", "Zero"),
            chartObservedValues = colRows.map { it.observedPct },
            chartTheoreticalValues = colRows.map { it.theoreticalPct },
            futureNineSuggestions = colCandidates,
            detailedExplanation = "Evaluates vertical column density on the European table."
        )

        // 15. High/Low Distribution (Zero separated!)
        val lowCount = (1..18).sumOf { counts[it] }
        val highCount = (19..36).sumOf { counts[it] }
        val hlRows = listOf(
            buildCatRow("Low (1–18)", lowCount, total, RouletteConstants.LOW_PROB * 100.0, "18 pockets"),
            buildCatRow("High (19–36)", highCount, total, RouletteConstants.HIGH_PROB * 100.0, "18 pockets"),
            buildCatRow("Zero (0)", zeroCount, total, RouletteConstants.ZERO_PROB * 100.0, "0 (Excluded from High/Low)")
        )
        val hlCandidates = if (lowCount >= highCount) {
            pocketStats.filter { RouletteConstants.isLow(it.number) }.sortedByDescending { it.count }.take(9).map { it.number }
        } else {
            pocketStats.filter { RouletteConstants.isHigh(it.number) }.sortedByDescending { it.count }.take(9).map { it.number }
        }
        map[AnalysisMethodId.HIGH_LOW] = AnalysisMethodDetail(
            methodId = AnalysisMethodId.HIGH_LOW,
            title = AnalysisMethodId.HIGH_LOW.title,
            definition = "Distribution between Low (1–18), High (19–36), and Zero (0).",
            calculationRules = "Low = 18/37 (48.6486%), High = 18/37 (48.6486%), Zero = 1/37 (2.7027%).",
            sampleSize = total,
            coveragePct = coveragePct,
            status = status,
            categories = hlRows,
            chartLabels = listOf("Low 1-18", "High 19-36", "Zero"),
            chartObservedValues = hlRows.map { it.observedPct },
            chartTheoreticalValues = hlRows.map { it.theoreticalPct },
            futureNineSuggestions = hlCandidates,
            detailedExplanation = "Zero is strictly excluded from both Low and High ranges."
        )

        return map
    }

    private fun buildFlashCells(
        spins: List<SpinInputModel>,
        counts: IntArray,
        currentGaps: IntArray,
        config: AnalysisConfig,
        status: CalculationStatus,
        coveragePct: Double,
        lastUpdatedTimestamp: Long?,
        methodDetails: Map<AnalysisMethodId, AnalysisMethodDetail>
    ): List<FlashCellSummary> {
        val total = spins.size
        val transitions = (total - 1).coerceAtLeast(0)

        fun cell(
            methodId: AnalysisMethodId,
            title: String,
            sampleSize: Int,
            primaryMetric: String,
            distSummary: String
        ): FlashCellSummary {
            val detail = methodDetails[methodId]
            return FlashCellSummary(
                id = methodId.id,
                methodId = methodId,
                title = title,
                sampleSize = sampleSize,
                primaryMetric = primaryMetric,
                distributionSummary = distSummary,
                status = status,
                dataCoveragePct = coveragePct,
                lastUpdatedTimestamp = lastUpdatedTimestamp,
                futureNineNumbers = detail?.futureNineSuggestions ?: emptyList()
            )
        }

        val wheelDetail = methodDetails[AnalysisMethodId.WHEEL_NEIGHBOUR]!!
        val boardDetail = methodDetails[AnalysisMethodId.BOARD_NEIGHBOUR]!!
        val familyDetail = methodDetails[AnalysisMethodId.BOARD_FAMILY]!!
        val oppDetail = methodDetails[AnalysisMethodId.OPPOSITE_NUMBER]!!
        val freqDetail = methodDetails[AnalysisMethodId.FREQUENCY]!!
        val gapDetail = methodDetails[AnalysisMethodId.GAP]!!
        val rbDetail = methodDetails[AnalysisMethodId.RED_BLACK]!!
        val eoDetail = methodDetails[AnalysisMethodId.EVEN_ODD]!!

        val d1 = (1..12).sumOf { counts[it] }
        val d2 = (13..24).sumOf { counts[it] }
        val d3 = (25..36).sumOf { counts[it] }
        val d1Pct = if (total > 0) d1 * 100.0 / total else 0.0
        val d2Pct = if (total > 0) d2 * 100.0 / total else 0.0
        val d3Pct = if (total > 0) d3 * 100.0 / total else 0.0

        val topFreq = freqDetail.categories.firstOrNull()
        val topGap = (0..36).maxByOrNull { currentGaps[it] } ?: 0
        val topFamily = familyDetail.categories.maxByOrNull { it.count }

        val topDozenMethod = when {
            d1 >= d2 && d1 >= d3 -> AnalysisMethodId.FIRST_DOZEN
            d2 >= d1 && d2 >= d3 -> AnalysisMethodId.SECOND_DOZEN
            else -> AnalysisMethodId.THIRD_DOZEN
        }

        return listOf(
            cell(
                AnalysisMethodId.WHEEL_NEIGHBOUR,
                "Wheel Neighbour Analysis",
                transitions,
                formatPct(wheelDetail.categories.first().observedPct),
                "±${config.wheelNeighbourRadius} wheel hit rate"
            ),
            cell(
                AnalysisMethodId.BOARD_NEIGHBOUR,
                "Board Neighbour Analysis",
                transitions,
                formatPct(boardDetail.categories.first().observedPct),
                "Adjacent felt transition"
            ),
            cell(
                AnalysisMethodId.BOARD_FAMILY,
                "Board Family Analysis",
                total,
                topFamily?.let { "${it.label}: ${formatPct(it.observedPct)}" } ?: "0.0%",
                config.boardFamilyMode.name.replace('_', ' ')
            ),
            cell(
                AnalysisMethodId.OPPOSITE_NUMBER,
                "Opposite Number Historical Analysis",
                transitions,
                formatPct(oppDetail.categories.first().observedPct),
                config.oppositeMode.name.replace('_', ' ')
            ),
            cell(
                AnalysisMethodId.FREQUENCY,
                "Frequency Analysis",
                total,
                topFreq?.let { "${it.label}: ${it.count}×" } ?: "N/A",
                "Peak pocket frequency"
            ),
            cell(
                AnalysisMethodId.GAP,
                "Gap Analysis",
                total,
                "#$topGap: ${currentGaps[topGap]} spins",
                "Longest current absence"
            ),
            cell(
                AnalysisMethodId.RED_BLACK,
                "Colour Distribution",
                total,
                "R ${formatPct(rbDetail.categories[0].observedPct)} | B ${formatPct(rbDetail.categories[1].observedPct)}",
                "Zero: ${formatPct(rbDetail.categories[2].observedPct)}"
            ),
            cell(
                AnalysisMethodId.EVEN_ODD,
                "Even/Odd Distribution",
                total,
                "E ${formatPct(eoDetail.categories[0].observedPct)} | O ${formatPct(eoDetail.categories[1].observedPct)}",
                "Zero: ${formatPct(eoDetail.categories[2].observedPct)}"
            ),
            cell(
                topDozenMethod,
                "Dozen Distribution",
                total,
                "D1 ${formatPct(d1Pct)} | D2 ${formatPct(d2Pct)}",
                "D3: ${formatPct(d3Pct)}"
            )
        )
    }

    private fun buildProbabilityCells(
        spins: List<SpinInputModel>,
        counts: IntArray,
        latestSimulation: SimulationSummary?
    ): List<ProbabilityCellSummary> {
        val total = spins.size
        val simN = latestSimulation?.sampleSize ?: 0

        fun simPctFor(predicate: (Int) -> Boolean): Double? {
            if (latestSimulation == null || simN <= 0) return null
            val simCount = (0..36).filter(predicate).sumOf { latestSimulation.pocketCounts[it] }
            return (simCount * 100.0) / simN
        }

        val maxPocketCount = (0..36).maxOfOrNull { counts[it] } ?: 0
        val avgPocketObservedPct = if (total > 0) (maxPocketCount * 100.0) / total else 0.0
        val zeroCount = counts[0]
        val redCount = (1..36).filter { RouletteConstants.isRed(it) }.sumOf { counts[it] }
        val blackCount = (1..36).filter { RouletteConstants.isBlack(it) }.sumOf { counts[it] }
        val evenCount = (1..36).filter { RouletteConstants.isEven(it) }.sumOf { counts[it] }
        val oddCount = (1..36).filter { RouletteConstants.isOdd(it) }.sumOf { counts[it] }
        val lowCount = (1..18).sumOf { counts[it] }
        val highCount = (19..36).sumOf { counts[it] }
        val d1Count = (1..12).sumOf { counts[it] }

        fun makeProbCell(
            id: String,
            title: String,
            theoProb: Double,
            obsCount: Int,
            obsPctOverride: Double? = null,
            explanation: String,
            simPct: Double?
        ): ProbabilityCellSummary {
            val theoPct = theoProb * 100.0
            val obsPct = obsPctOverride ?: if (total > 0) (obsCount * 100.0) / total else 0.0
            val z = computeZScore(obsCount, total, theoProb)
            return ProbabilityCellSummary(
                id = id,
                title = title,
                theoreticalPct = theoPct,
                observedPct = obsPct,
                observedCount = obsCount,
                sampleSize = total,
                deltaPct = if (total > 0) obsPct - theoPct else 0.0,
                zScore = z,
                explanation = explanation,
                simulationPct = simPct,
                simulationSampleSize = simN
            )
        }

        return listOf(
            makeProbCell(
                "single_pocket",
                "Single Pocket Theoretical Probability",
                RouletteConstants.SINGLE_POCKET_PROB,
                maxPocketCount,
                avgPocketObservedPct,
                "1/37 = 2.7027% exact uniform pocket probability (peak pocket shown).",
                latestSimulation?.let { sim ->
                    if (simN > 0) (sim.pocketCounts.max() * 100.0) / simN else null
                }
            ),
            makeProbCell(
                "zero_prob",
                "Zero Probability",
                RouletteConstants.ZERO_PROB,
                zeroCount,
                explanation = "1/37 = 2.7027%. Zero (0) is isolated from Red/Black, Even/Odd, Low/High.",
                simPct = simPctFor { it == 0 }
            ),
            makeProbCell(
                "red_prob",
                "Red Probability",
                RouletteConstants.RED_PROB,
                redCount,
                explanation = "18/37 = 48.6486% across 18 red pockets (excludes 0).",
                simPct = simPctFor { RouletteConstants.isRed(it) }
            ),
            makeProbCell(
                "black_prob",
                "Black Probability",
                RouletteConstants.BLACK_PROB,
                blackCount,
                explanation = "18/37 = 48.6486% across 18 black pockets (excludes 0).",
                simPct = simPctFor { RouletteConstants.isBlack(it) }
            ),
            makeProbCell(
                "even_prob",
                "Even Probability",
                RouletteConstants.EVEN_PROB,
                evenCount,
                explanation = "18/37 = 48.6486% for even numbers 2–36 (0 is excluded).",
                simPct = simPctFor { RouletteConstants.isEven(it) }
            ),
            makeProbCell(
                "odd_prob",
                "Odd Probability",
                RouletteConstants.ODD_PROB,
                oddCount,
                explanation = "18/37 = 48.6486% for odd numbers 1–35 (0 is excluded).",
                simPct = simPctFor { RouletteConstants.isOdd(it) }
            ),
            makeProbCell(
                "low_prob",
                "Low Number Probability (1–18)",
                RouletteConstants.LOW_PROB,
                lowCount,
                explanation = "18/37 = 48.6486% for pockets 1–18 (0 is excluded).",
                simPct = simPctFor { RouletteConstants.isLow(it) }
            ),
            makeProbCell(
                "high_prob",
                "High Number Probability (19–36)",
                RouletteConstants.HIGH_PROB,
                highCount,
                explanation = "18/37 = 48.6486% for pockets 19–36 (0 is excluded).",
                simPct = simPctFor { RouletteConstants.isHigh(it) }
            ),
            makeProbCell(
                "dozen_prob",
                "Dozen Probability Distribution",
                RouletteConstants.DOZEN_PROB,
                d1Count,
                explanation = "12/37 = 32.4324% per dozen (D1 shown; D1/D2/D3 equal theoretically).",
                simPct = simPctFor { RouletteConstants.dozenOf(it) == 1 }
            )
        )
    }

    /**
     * Deterministically computes the 9 historical research candidate numbers by combining
     * historical frequency, gap/recency, and latest-spin topological proximity across the
     * configured wheel/board/opposite/family modules.
     */
    fun computeCompositeNineCandidates(
        spins: List<SpinInputModel>,
        counts: IntArray,
        currentGaps: IntArray,
        config: AnalysisConfig
    ): List<CandidateNumber> {
        val total = spins.size
        if (total == 0) {
            return RouletteConstants.WHEEL_ORDER.take(9).map { n ->
                CandidateNumber(
                    number = n,
                    compositeScore = 1.0 / 37.0 * 100.0,
                    observedCount = 0,
                    observedPct = 0.0,
                    currentGap = 0,
                    primarySignal = "Uniform Baseline (1/37)"
                )
            }
        }

        val lastSpin = spins.last().number
        val wheelSet = RouletteConstants.wheelNeighbours(lastSpin, config.wheelNeighbourRadius).toSet()
        val boardSet = RouletteConstants.boardNeighbours(lastSpin, config.boardIncludeDiagonals).toSet()
        val famSet = RouletteConstants.boardFamilyMembers(lastSpin, config.boardFamilyMode).toSet()
        val oppSet = RouletteConstants.oppositeNumbers(lastSpin, config.oppositeMode).toSet()

        val expected = total / 37.0
        val maxGap = currentGaps.maxOrNull()?.coerceAtLeast(1) ?: 1

        val scored = (0..36).map { n ->
            val freqRatio = counts[n] / expected.coerceAtLeast(1.0)
            val gapRatio = currentGaps[n].toDouble() / maxGap.toDouble()
            val wheelBonus = if (n in wheelSet) 0.35 else 0.0
            val boardBonus = if (n in boardSet) 0.25 else 0.0
            val famBonus = if (n in famSet) 0.20 else 0.0
            val oppBonus = if (n in oppSet) 0.30 else 0.0

            val score = (freqRatio * 0.45) + (gapRatio * 0.20) + wheelBonus + boardBonus + famBonus + oppBonus

            val primarySignal = when {
                n in wheelSet && counts[n] >= expected -> "Freq + Wheel Arc"
                n in oppSet -> "Opposite Cluster"
                n in wheelSet -> "Wheel Neighbour"
                n in boardSet -> "Board Neighbour"
                n in famSet -> "Board Family"
                counts[n] >= expected -> "Historical Freq"
                else -> "Gap Index"
            }

            CandidateNumber(
                number = n,
                compositeScore = score,
                observedCount = counts[n],
                observedPct = (counts[n] * 100.0) / total,
                currentGap = currentGaps[n],
                primarySignal = primarySignal
            )
        }

        return scored.sortedWith(
            compareByDescending<CandidateNumber> { it.compositeScore }
                .thenByDescending { it.observedCount }
                .thenBy { it.number }
        ).take(9)
    }

    fun computeAccuracySummary(tests: List<AccuracyTestInputModel>): AccuracySummary {
        val completed = tests.filter { it.status == "COMPLETED" && it.actualOutcome != null && it.isCorrect != null }
            .sortedBy { it.resolvedAt ?: it.createdAt }
        val pending = tests.count { it.status == "PENDING" }
        val validCount = completed.size
        val correctCount = completed.count { it.isCorrect == true }
        val incorrectCount = validCount - correctCount

        val accuracyPct = if (validCount > 0) (correctCount.toDouble() / validCount.toDouble()) * 100.0 else null
        val (ciLow, ciHigh) = wilsonConfidenceInterval95(correctCount, validCount)

        val avgBaseline = if (completed.isNotEmpty()) {
            completed.map { it.baselineProbability * 100.0 }.average()
        } else {
            RouletteConstants.NINE_POCKET_BASELINE_PROB * 100.0
        }

        var runningCorrect = 0
        val trend = completed.mapIndexed { idx, t ->
            if (t.isCorrect == true) runningCorrect++
            AccuracyTrendPoint(
                index = idx + 1,
                cumulativeAccuracyPct = (runningCorrect.toDouble() / (idx + 1)) * 100.0,
                baselinePct = t.baselineProbability * 100.0,
                timestamp = t.resolvedAt ?: t.createdAt
            )
        }

        val byMethod = completed.groupBy { it.methodId }
        val methodRows = AnalysisMethodId.entries.map { method ->
            val list = byMethod[method.id].orEmpty()
            val mValid = list.size
            val mCorrect = list.count { it.isCorrect == true }
            MethodAccuracyRow(
                methodId = method.id,
                methodTitle = method.title,
                totalValidTests = mValid,
                correctTests = mCorrect,
                accuracyPct = if (mValid > 0) (mCorrect.toDouble() / mValid) * 100.0 else null,
                baselinePct = if (mValid > 0) list.map { it.baselineProbability * 100.0 }.average() else RouletteConstants.NINE_POCKET_BASELINE_PROB * 100.0
            )
        }

        // Also include Composite 9-Number method if evaluated
        val compositeList = byMethod["composite_9"].orEmpty()
        val allMethodRows = listOf(
            MethodAccuracyRow(
                methodId = "composite_9",
                methodTitle = "Composite 9 Candidates",
                totalValidTests = compositeList.size,
                correctTests = compositeList.count { it.isCorrect == true },
                accuracyPct = if (compositeList.isNotEmpty()) (compositeList.count { it.isCorrect == true }.toDouble() / compositeList.size) * 100.0 else null,
                baselinePct = RouletteConstants.NINE_POCKET_BASELINE_PROB * 100.0
            )
        ) + methodRows

        return AccuracySummary(
            totalCompletedTests = validCount,
            totalPendingTests = pending,
            correctCount = correctCount,
            incorrectCount = incorrectCount,
            accuracyPct = accuracyPct,
            ciLowerPct = ciLow,
            ciUpperPct = ciHigh,
            baselinePct = avgBaseline,
            insufficientSample = validCount in 1..29 || validCount == 0,
            trendPoints = trend,
            methodBreakdown = allMethodRows
        )
    }

    private fun countTransitionHits(
        spins: List<SpinInputModel>,
        predicate: (prev: Int, curr: Int) -> Boolean
    ): Int {
        if (spins.size < 2) return 0
        var hits = 0
        for (i in 1 until spins.size) {
            if (predicate(spins[i - 1].number, spins[i].number)) {
                hits++
            }
        }
        return hits
    }

    private fun buildCatRow(
        label: String,
        count: Int,
        total: Int,
        theoPct: Double,
        desc: String
    ): CategoryRow {
        val obs = if (total > 0) (count * 100.0) / total else 0.0
        return CategoryRow(
            label = label,
            count = count,
            observedPct = obs,
            theoreticalPct = theoPct,
            deltaPct = if (total > 0) obs - theoPct else 0.0,
            pocketsDescription = desc
        )
    }

    private fun fillToNine(seed: List<Int>, pocketStats: List<PocketStat>): List<Int> {
        val result = linkedSetOf<Int>()
        seed.forEach { if (it in 0..36 && result.size < 9) result.add(it) }
        if (result.size < 9) {
            pocketStats.sortedWith(compareByDescending<PocketStat> { it.count }.thenBy { it.number })
                .forEach { if (result.size < 9) result.add(it.number) }
        }
        return result.toList()
    }

    private fun topNineByFrequency(pocketStats: List<PocketStat>): List<Int> =
        pocketStats.sortedWith(compareByDescending<PocketStat> { it.count }.thenBy { it.number })
            .take(9).map { it.number }

    fun formatPct(value: Double): String = String.format("%.2f%%", value)
}
