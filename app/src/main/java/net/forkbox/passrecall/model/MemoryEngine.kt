package net.forkbox.passrecall.model

/**
 * MemoryEngine handles rapid-timeline spaced repetition with memory hysteresis.
 * Evaluates recall based on delta (gain, maintain, lose) and applies specific interval curves.
 */
object MemoryEngine {

    val BASE_INTERVALS_MINUTES: List<Long> = listOf(
        2L,        // Stage 0: 2m
        10L,       // Stage 1: 10m
        30L,       // Stage 2: 30m
        120L,      // Stage 3: 2h
        360L,      // Stage 4: 6h
        720L,      // Stage 5: 12h
        1440L,     // Stage 6: 24h (1d)
        4320L,     // Stage 7: 3d
        10080L,    // Stage 8: 7d
        20160L,    // Stage 9: 14d
        43200L     // Stage 10: 30d
    )

    const val SNOOZE_DURATION_MINUTES = 60L // 1 hour
    const val PARTIAL_MAINTAIN_CAP_MINUTES = 60L // 1 hour cap for partial chunks

    fun getIntervalMinutes(stageIndex: Int): Long {
        if (stageIndex < 0) return BASE_INTERVALS_MINUTES[0]
        if (stageIndex < BASE_INTERVALS_MINUTES.size) {
            return BASE_INTERVALS_MINUTES[stageIndex]
        }
        val excessStages = (stageIndex - (BASE_INTERVALS_MINUTES.size - 1)).coerceAtMost(20)
        val multiplier = 1L shl excessStages
        return BASE_INTERVALS_MINUTES.last() * multiplier
    }

    fun findNearestStageIndex(minutes: Long): Int {
        for (i in BASE_INTERVALS_MINUTES.indices.reversed()) {
            if (minutes >= BASE_INTERVALS_MINUTES[i]) return i
        }
        return 0
    }

    fun formatInterval(minutes: Long): String {
        return when {
            minutes < 60 -> "$minutes min"
            minutes < 1440 -> {
                val hours = minutes / 60
                val remMin = minutes % 60
                if (remMin == 0L) "$hours hr${if (hours > 1) "s" else ""}"
                else "${hours}h ${remMin}m"
            }
            else -> {
                val days = minutes / 1440
                "$days day${if (days > 1) "s" else ""}"
            }
        }
    }

    fun formatCountdown(diffMillis: Long, includeSeconds: Boolean = true): String {
        val totalSeconds = (diffMillis / 1000L).coerceAtLeast(0L)
        val totalMinutes = totalSeconds / 60L
        return when {
            totalMinutes < 60L -> {
                if (includeSeconds) {
                    if (totalMinutes < 1L) "${totalSeconds}s"
                    else "${totalMinutes}m ${totalSeconds % 60L}s"
                } else {
                    "${totalMinutes}m"
                }
            }
            totalMinutes < 1440L -> {
                val hours = totalMinutes / 60L
                val remMin = totalMinutes % 60L
                "${hours}h ${remMin}m"
            }
            else -> {
                val days = totalMinutes / 1440L
                val remHours = (totalMinutes % 1440L) / 60L
                val remMin = totalMinutes % 60L
                "${days}d ${remHours}h ${remMin}m"
            }
        }
    }

    enum class RecallOutcome {
        FULL_RECALL,
        IMPROVED_PARTIAL,
        STABLE_PARTIAL,
        REGRESSIVE
    }

    data class ReviewEvaluation(
        val newStageIndex: Int,
        val nextIntervalMinutes: Long,
        val deltaChars: Int,
        val outcome: RecallOutcome,
        val explanation: String
    )

    /**
     * Evaluates a recall attempt.
     *
     * @param recalledChars Characters recalled in this session
     * @param previousRecalled Characters recalled in previous session
     * @param totalChars Total length of password
     * @param currentIntervalMinutes Current interval in minutes
     * @param currentStageIndex Current stage index
     */
    fun evaluateRecall(
        recalledChars: Int,
        previousRecalled: Int,
        totalChars: Int,
        currentIntervalMinutes: Long,
        currentStageIndex: Int
    ): ReviewEvaluation {
        val clampedRecalled = recalledChars.coerceIn(0, totalChars)
        val delta = clampedRecalled - previousRecalled

        return when {
            // Full Recall: advance along unbounded spaced repetition curve
            clampedRecalled == totalChars -> {
                val nextStage = currentStageIndex + 1
                val nextInterval = getIntervalMinutes(nextStage)
                ReviewEvaluation(
                    newStageIndex = nextStage,
                    nextIntervalMinutes = nextInterval,
                    deltaChars = delta,
                    outcome = RecallOutcome.FULL_RECALL,
                    explanation = "Full recall! Advanced to ${formatInterval(nextInterval)} interval."
                )
            }

            // Lost Characters: sharp proportional decrease based on how many characters were lost
            clampedRecalled < previousRecalled -> {
                val ratio = if (previousRecalled > 0) {
                    clampedRecalled.toDouble() / previousRecalled.toDouble()
                } else 0.0

                // Proportional reduction: e.g. from 8 to 4 chars halves interval; 8 to 0 drops to 2m
                val calculated = (currentIntervalMinutes * ratio).toLong()
                val nextInterval = calculated.coerceIn(2L, currentIntervalMinutes.coerceAtLeast(2L))
                val nextStage = findNearestStageIndex(nextInterval)

                ReviewEvaluation(
                    newStageIndex = nextStage,
                    nextIntervalMinutes = nextInterval,
                    deltaChars = delta,
                    outcome = RecallOutcome.REGRESSIVE,
                    explanation = "Lost ${-delta} chars. Interval reduced to ${formatInterval(nextInterval)}."
                )
            }

            // Gained Characters (Partial): gentle decrease to reinforce newly learned characters
            clampedRecalled > previousRecalled -> {
                val gained = clampedRecalled - previousRecalled
                // Gentle reinforcement factor: larger gain lowers interval slightly more to cement them
                val factor = (1.0 - ((gained.toDouble() / totalChars.toDouble()) * 0.45)).coerceIn(0.55, 0.85)
                val calculated = (currentIntervalMinutes * factor).toLong()
                val nextInterval = calculated.coerceAtLeast(2L)
                val nextStage = findNearestStageIndex(nextInterval)

                ReviewEvaluation(
                    newStageIndex = nextStage,
                    nextIntervalMinutes = nextInterval,
                    deltaChars = delta,
                    outcome = RecallOutcome.IMPROVED_PARTIAL,
                    explanation = "Learned +$delta chars! Reinforced with ${formatInterval(nextInterval)} interval."
                )
            }

            // Maintained Characters (Partial): increase interval to space out repetition, capped at 1h
            else -> {
                // If already at or above 60 min, maintain cap; otherwise increase by 1.5x (at least +2m)
                val increased = (currentIntervalMinutes * 1.5).toLong().coerceAtLeast(currentIntervalMinutes + 2L)
                val nextInterval = increased.coerceAtMost(PARTIAL_MAINTAIN_CAP_MINUTES)
                val nextStage = findNearestStageIndex(nextInterval)

                ReviewEvaluation(
                    newStageIndex = nextStage,
                    nextIntervalMinutes = nextInterval,
                    deltaChars = 0,
                    outcome = RecallOutcome.STABLE_PARTIAL,
                    explanation = "Maintained $clampedRecalled chars! Interval increased to ${formatInterval(nextInterval)} (capped at 1h)."
                )
            }
        }
    }
}
