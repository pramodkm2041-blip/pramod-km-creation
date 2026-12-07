package com.example.data.ai

import com.example.data.preferences.UserSettings
import com.example.domain.ResearchSnapshot
import com.example.domain.StatisticalCalculator
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ChatMessageDto(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class ChatCompletionRequestDto(
    val model: String,
    val messages: List<ChatMessageDto>,
    val temperature: Double = 0.2
)

@JsonClass(generateAdapter = true)
data class ChatChoiceDto(
    val message: ChatMessageDto
)

@JsonClass(generateAdapter = true)
data class ChatCompletionResponseDto(
    val choices: List<ChatChoiceDto>
)

sealed interface AiResponseResult {
    data class Success(val answer: String, val isRemote: Boolean) : AiResponseResult
    data class Error(val message: String) : AiResponseResult
}

object AiResearchAssistant {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val reqAdapter = moshi.adapter(ChatCompletionRequestDto::class.java)
    private val respAdapter = moshi.adapter(ChatCompletionResponseDto::class.java)

    suspend fun askAssistant(
        question: String,
        snapshot: ResearchSnapshot,
        settings: UserSettings,
        useRemoteApi: Boolean
    ): AiResponseResult {
        if (!useRemoteApi) {
            return AiResponseResult.Success(
                answer = generateOfflineExplanation(question, snapshot),
                isRemote = false
            )
        }

        if (!settings.aiEnabled || !settings.aiConsentGranted) {
            return AiResponseResult.Error("Enable AI Assistant and grant data consent in Settings first.")
        }
        if (settings.aiUserApiKey.isBlank()) {
            return AiResponseResult.Error("No API key configured. Enter your personal ChatGPT/OpenAI-compatible key or backend token in Settings.")
        }
        if (!settings.aiEndpointUrl.startsWith("https://")) {
            return AiResponseResult.Error("AI endpoint must use HTTPS for secure transmission.")
        }

        val contextSummary = buildAnonymizedStatisticalSummary(snapshot)
        val systemPrompt = """
            You are an objective statistical research assistant for RESEARCH FLASH AI (European Roulette 0-36).
            Rules:
            - Explain historical statistical results, probability concepts, confidence intervals, chi-square, and method comparisons clearly.
            - NEVER claim that AI or historical statistics can predict independent roulette spins or guarantee winning outcomes.
            - Always distinguish historical observed frequencies from the exact theoretical baseline (1/37 = 2.7027%).
        """.trimIndent()

        val payload = ChatCompletionRequestDto(
            model = settings.aiModel,
            messages = listOf(
                ChatMessageDto("system", systemPrompt),
                ChatMessageDto("user", "Dataset Summary:\n$contextSummary\n\nResearch Question:\n$question")
            )
        )

        return withContext(Dispatchers.IO) {
            try {
                val body = reqAdapter.toJson(payload)
                    .toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url(settings.aiEndpointUrl)
                    .addHeader("Authorization", "Bearer ${settings.aiUserApiKey}")
                    .addHeader("Content-Type", "application/json")
                    .post(body)
                    .build()

                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext AiResponseResult.Error("API returned HTTP ${response.code}: ${raw.take(180)}")
                    }
                    val parsed = respAdapter.fromJson(raw)
                    val reply = parsed?.choices?.firstOrNull()?.message?.content
                    if (reply.isNullOrBlank()) {
                        AiResponseResult.Error("AI endpoint returned an empty response.")
                    } else {
                        AiResponseResult.Success(reply.trim(), isRemote = true)
                    }
                }
            } catch (e: Exception) {
                AiResponseResult.Error(e.localizedMessage ?: "Network error while contacting AI endpoint.")
            }
        }
    }

    fun buildAnonymizedStatisticalSummary(snapshot: ResearchSnapshot): String {
        val acc = snapshot.accuracySummary
        val accStr = acc.accuracyPct?.let { String.format(Locale.US, "%.2f%%", it) } ?: "Not Evaluated"
        return buildString {
            appendLine("Total Spins: ${snapshot.totalSpins}")
            appendLine("Unique Numbers Observed: ${snapshot.uniqueNumbersCount}/37")
            appendLine("Chi-Square (df=36): ${String.format(Locale.US, "%.2f", snapshot.chiSquareOverall)}")
            appendLine("Red/Black/Zero: ${snapshot.probabilityCells.getOrNull(2)?.observedCount ?: 0} / ${snapshot.probabilityCells.getOrNull(3)?.observedCount ?: 0} / ${snapshot.probabilityCells.getOrNull(1)?.observedCount ?: 0}")
            appendLine("Accuracy Lab: $accStr (${acc.correctCount}/${acc.totalCompletedTests}), 95% CI [${String.format(Locale.US, "%.2f", acc.ciLowerPct)}%, ${String.format(Locale.US, "%.2f", acc.ciUpperPct)}%], Baseline ${String.format(Locale.US, "%.2f", acc.baselinePct)}%")
        }
    }

    fun generateOfflineExplanation(question: String, snapshot: ResearchSnapshot): String {
        val q = question.lowercase()
        val acc = snapshot.accuracySummary
        return when {
            "confidence" in q || "ci" in q || "interval" in q -> {
                "95% Wilson Confidence Interval Explanation:\n" +
                    "With ${acc.correctCount} correct out of ${acc.totalCompletedTests} completed tests, the observed accuracy is " +
                    "${acc.accuracyPct?.let { StatisticalCalculator.formatPct(it) } ?: "Not Evaluated"} and the 95% Wilson CI is " +
                    "[${StatisticalCalculator.formatPct(acc.ciLowerPct)}, ${StatisticalCalculator.formatPct(acc.ciUpperPct)}]. " +
                    "Compare this interval against the random theoretical baseline (${StatisticalCalculator.formatPct(acc.baselinePct)}). " +
                    "If the baseline falls inside the interval—or if sample size N < 30—the observed difference is consistent with random variance."
            }
            "consisten" in q || "audit" in q || "verify" in q || "zero" in q -> {
                val red = snapshot.probabilityCells.getOrNull(2)?.observedCount ?: 0
                val black = snapshot.probabilityCells.getOrNull(3)?.observedCount ?: 0
                val zero = snapshot.probabilityCells.getOrNull(1)?.observedCount ?: 0
                val sumCheck = red + black + zero
                "Calculation Consistency Check:\n" +
                    "• Total Spins = ${snapshot.totalSpins}\n" +
                    "• Red ($red) + Black ($black) + Zero ($zero) = $sumCheck (Exact match: ${sumCheck == snapshot.totalSpins})\n" +
                    "• Zero is isolated from Red/Black, Even/Odd, High/Low, Dozens, and Columns per European Roulette rules.\n" +
                    "• Chi-Square (df=36) = ${String.format(Locale.US, "%.2f", snapshot.chiSquareOverall)} (expected mean under uniform 1/37 = 36.0)."
            }
            "compare" in q || "wheel" in q || "board" in q || "method" in q -> {
                val wheel = snapshot.flashCells.getOrNull(0)
                val board = snapshot.flashCells.getOrNull(1)
                "Method Comparison (Wheel vs. Board Neighbour):\n" +
                    "• Wheel Neighbour (${wheel?.primaryMetric ?: "0%"}) measures consecutive physical rotor proximity along the 37-pocket European wheel.\n" +
                    "• Board Neighbour (${board?.primaryMetric ?: "0%"}) measures spatial adjacency on the 3×12 betting felt.\n" +
                    "Because wheel order scrambles table order, a cluster on the felt is scattered around the physical rotor. Neither alters the independent 1/37 per-pocket probability."
            }
            else -> {
                "Offline Statistical Research Summary (N = ${snapshot.totalSpins} spins):\n" +
                    "• Unique Pockets Seen: ${snapshot.uniqueNumbersCount} / 37\n" +
                    "• Overall Chi-Square (df=36): ${String.format(Locale.US, "%.2f", snapshot.chiSquareOverall)}\n" +
                    "• Top Historical Candidates: ${snapshot.nextProbableNine.joinToString(", ") { "#${it.number}" }}\n" +
                    "• Theoretical Baseline: Each individual pocket remains exactly 1/37 (2.7027%) on every independent spin, and any 9-pocket set has exact theoretical coverage 9/37 (24.3243%).\n" +
                    "• Tip: Connect an optional ChatGPT/OpenAI-compatible endpoint in Settings if you want remote LLM narrative explanations."
            }
        }
    }
}
