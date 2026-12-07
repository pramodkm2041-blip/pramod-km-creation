package com.example.domain

data class ParseResult(
    val validNumbers: List<Int>,
    val invalidTokens: List<String>
) {
    val hasValid: Boolean get() = validNumbers.isNotEmpty()
    val hasErrors: Boolean get() = invalidTokens.isNotEmpty()
}

object InputParser {
    private val SPLIT_REGEX = Regex("[,;\\s\\n\\r\\t]+")

    /**
     * Parses single or bulk roulette inputs (comma, space, semicolon, or newline separated).
     * Repeated numbers are preserved in exact input order because repeated roulette outcomes
     * are valid historical observations.
     */
    fun parseSpinInput(rawText: String): ParseResult {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return ParseResult(emptyList(), emptyList())
        }

        val tokens = trimmed.split(SPLIT_REGEX).filter { it.isNotBlank() }
        val valid = mutableListOf<Int>()
        val invalid = mutableListOf<String>()

        for (token in tokens) {
            // Reject tokens like "00" or decimals or signs explicitly
            if (!token.all { it.isDigit() }) {
                invalid.add(token)
                continue
            }
            // Reject "00", "01" only if literally "00"? Wait: "00" is American roulette, invalid in European 0-36!
            if (token == "00" || token.length > 2) {
                invalid.add(token)
                continue
            }
            val parsed = token.toIntOrNull()
            if (parsed != null && RouletteConstants.isValidPocket(parsed)) {
                valid.add(parsed)
            } else {
                invalid.add(token)
            }
        }
        return ParseResult(validNumbers = valid, invalidTokens = invalid)
    }

    fun parseSingleSpin(rawText: String): Int? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || trimmed == "00" || !trimmed.all { it.isDigit() }) return null
        val value = trimmed.toIntOrNull() ?: return null
        return if (RouletteConstants.isValidPocket(value)) value else null
    }
}
