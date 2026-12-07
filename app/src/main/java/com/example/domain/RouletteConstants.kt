package com.example.domain

enum class PocketColor { ZERO, RED, BLACK }

enum class BoardFamilyMode(val label: String) {
    FINAL_DIGIT("Final-Digit Families (Finale 0–9)"),
    WHEEL_SECTOR("French Wheel Sectors (Voisins / Tiers / Orphelins)")
}

enum class OppositeMode(val label: String) {
    WHEEL_180("Wheel-Opposite (180° Rotor Sector +18/+19)"),
    COMPLEMENT_37("Arithmetic 37-Complement (37 − n)")
}

data class AnalysisConfig(
    val wheelNeighbourRadius: Int = 2,
    val boardIncludeDiagonals: Boolean = true,
    val boardFamilyMode: BoardFamilyMode = BoardFamilyMode.FINAL_DIGIT,
    val oppositeMode: OppositeMode = OppositeMode.WHEEL_180
)

object RouletteConstants {
    const val TOTAL_POCKETS = 37
    const val SINGLE_POCKET_PROB = 1.0 / 37.0
    const val ZERO_PROB = 1.0 / 37.0
    const val RED_PROB = 18.0 / 37.0
    const val BLACK_PROB = 18.0 / 37.0
    const val EVEN_PROB = 18.0 / 37.0
    const val ODD_PROB = 18.0 / 37.0
    const val LOW_PROB = 18.0 / 37.0
    const val HIGH_PROB = 18.0 / 37.0
    const val DOZEN_PROB = 12.0 / 37.0
    const val COLUMN_PROB = 12.0 / 37.0
    const val LINE_PROB = 6.0 / 37.0
    const val STREET_PROB = 3.0 / 37.0
    const val NINE_POCKET_BASELINE_PROB = 9.0 / 37.0

    val WHEEL_ORDER: List<Int> = listOf(
        0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10,
        5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26
    )

    private val WHEEL_INDEX_MAP: Map<Int, Int> = WHEEL_ORDER.withIndex().associate { it.value to it.index }

    val RED_NUMBERS: Set<Int> = setOf(
        1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36
    )

    val BLACK_NUMBERS: Set<Int> = setOf(
        2, 4, 6, 8, 10, 11, 13, 15, 17, 20, 22, 24, 26, 28, 29, 31, 33, 35
    )

    // Traditional European Wheel Sectors
    val JEU_ZERO_SET: Set<Int> = setOf(12, 35, 3, 26, 0, 32, 15)
    val VOISINS_DU_ZERO_SET: Set<Int> = setOf(
        22, 18, 29, 7, 28, 12, 35, 3, 26, 0, 32, 15, 19, 4, 21, 2, 25
    )
    val TIERS_DU_CYLINDRE_SET: Set<Int> = setOf(
        27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33
    )
    val ORPHELINS_SET: Set<Int> = setOf(1, 20, 14, 31, 9, 17, 34, 6)

    fun isValidPocket(n: Int): Boolean = n in 0..36

    fun colorOf(n: Int): PocketColor = when {
        n == 0 -> PocketColor.ZERO
        n in RED_NUMBERS -> PocketColor.RED
        else -> PocketColor.BLACK
    }

    fun isZero(n: Int): Boolean = n == 0
    fun isRed(n: Int): Boolean = n in RED_NUMBERS
    fun isBlack(n: Int): Boolean = n in BLACK_NUMBERS
    fun isEven(n: Int): Boolean = n in 1..36 && n % 2 == 0
    fun isOdd(n: Int): Boolean = n in 1..36 && n % 2 == 1
    fun isLow(n: Int): Boolean = n in 1..18
    fun isHigh(n: Int): Boolean = n in 19..36

    /** Returns 0 for Zero, 1 for 1-12, 2 for 13-24, 3 for 25-36 */
    fun dozenOf(n: Int): Int = when (n) {
        0 -> 0
        in 1..12 -> 1
        in 13..24 -> 2
        else -> 3
    }

    /** Returns 0 for Zero, 1 for Col1 (1,4..34), 2 for Col2 (2,5..35), 3 for Col3 (3,6..36) */
    fun columnOf(n: Int): Int = when {
        n == 0 -> 0
        n % 3 == 1 -> 1
        n % 3 == 2 -> 2
        else -> 3
    }

    /** Returns 0 for Zero, 1..12 for Street 1 (1-3)..Street 12 (34-36) */
    fun streetOf(n: Int): Int = if (n == 0) 0 else ((n - 1) / 3) + 1

    /** Returns 0 for Zero, 1..6 for Six-Number Line 1 (1-6)..Line 6 (31-36) */
    fun lineOf(n: Int): Int = if (n == 0) 0 else ((n - 1) / 6) + 1

    fun wheelIndexOf(n: Int): Int = WHEEL_INDEX_MAP[n] ?: 0

    /**
     * Returns wheel neighbours of [n] within +/- [radius] pockets on the 37-pocket European wheel,
     * including [n] itself in clockwise wheel order.
     */
    fun wheelNeighbours(n: Int, radius: Int = 2): List<Int> {
        val safeRadius = radius.coerceIn(1, 5)
        val idx = wheelIndexOf(n)
        return (-safeRadius..safeRadius).map { offset ->
            val wrapped = ((idx + offset) % TOTAL_POCKETS + TOTAL_POCKETS) % TOTAL_POCKETS
            WHEEL_ORDER[wrapped]
        }
    }

    /**
     * Standard European 3x12 felt board layout:
     * Row 0 (top):    3, 6, 9, ..., 36
     * Row 1 (middle): 2, 5, 8, ..., 35
     * Row 2 (bottom): 1, 4, 7, ..., 34
     * Pocket 0 borders 1, 2, 3 at column -1.
     */
    fun boardNeighbours(n: Int, includeDiagonals: Boolean = true): List<Int> {
        if (n !in 0..36) return emptyList()
        if (n == 0) return listOf(0, 1, 2, 3)

        val col = (n - 1) / 3 // 0..11
        val row = when (n % 3) {
            0 -> 0
            2 -> 1
            else -> 2
        }

        val result = linkedSetOf(n)
        if (col == 0) {
            result.add(0)
        }
        for (dc in -1..1) {
            for (dr in -1..1) {
                if (dc == 0 && dr == 0) continue
                if (!includeDiagonals && dc != 0 && dr != 0) continue
                val nc = col + dc
                val nr = row + dr
                if (nc in 0..11 && nr in 0..2) {
                    val neighbour = nc * 3 + (3 - nr)
                    result.add(neighbour)
                }
            }
        }
        return result.toList()
    }

    /**
     * Documented Board Family mapping:
     * - FINAL_DIGIT: Same last digit (e.g. Finale 4 = 4, 14, 24, 34).
     * - WHEEL_SECTOR: French wheel call sectors (Voisins du Zero, Tiers, Orphelins).
     */
    fun boardFamilyMembers(n: Int, mode: BoardFamilyMode): List<Int> {
        if (n !in 0..36) return emptyList()
        return when (mode) {
            BoardFamilyMode.FINAL_DIGIT -> {
                val digit = n % 10
                (0..36).filter { it % 10 == digit }
            }
            BoardFamilyMode.WHEEL_SECTOR -> {
                when (n) {
                    in VOISINS_DU_ZERO_SET -> VOISINS_DU_ZERO_SET.toList().sorted()
                    in TIERS_DU_CYLINDRE_SET -> TIERS_DU_CYLINDRE_SET.toList().sorted()
                    else -> ORPHELINS_SET.toList().sorted()
                }
            }
        }
    }

    fun boardFamilyName(n: Int, mode: BoardFamilyMode): String = when (mode) {
        BoardFamilyMode.FINAL_DIGIT -> "Finale ${n % 10}"
        BoardFamilyMode.WHEEL_SECTOR -> when (n) {
            in JEU_ZERO_SET -> "Voisins (Jeu Zéro)"
            in VOISINS_DU_ZERO_SET -> "Voisins du Zéro"
            in TIERS_DU_CYLINDRE_SET -> "Tiers du Cylindre"
            else -> "Orphelins"
        }
    }

    /**
     * Documented Opposite Number mapping:
     * - WHEEL_180: Exact +18 and +19 clockwise positions on the 37-pocket wheel.
     * - COMPLEMENT_37: 37 - n (or 0 for 0).
     */
    fun oppositeNumbers(n: Int, mode: OppositeMode): List<Int> {
        if (n !in 0..36) return emptyList()
        return when (mode) {
            OppositeMode.WHEEL_180 -> {
                val idx = wheelIndexOf(n)
                listOf(
                    WHEEL_ORDER[(idx + 18) % TOTAL_POCKETS],
                    WHEEL_ORDER[(idx + 19) % TOTAL_POCKETS]
                )
            }
            OppositeMode.COMPLEMENT_37 -> {
                listOf(if (n == 0) 0 else 37 - n)
            }
        }
    }
}
