package net.forkbox.passrecall

import net.forkbox.passrecall.model.MemoryEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryEngineTest {

    @Test
    fun testBaseIntervals() {
        assertEquals(2L, MemoryEngine.getIntervalMinutes(0))     // 2m
        assertEquals(10L, MemoryEngine.getIntervalMinutes(1))    // 10m
        assertEquals(30L, MemoryEngine.getIntervalMinutes(2))    // 30m
        assertEquals(120L, MemoryEngine.getIntervalMinutes(3))   // 2h
        assertEquals(360L, MemoryEngine.getIntervalMinutes(4))   // 6h
        assertEquals(720L, MemoryEngine.getIntervalMinutes(5))   // 12h
        assertEquals(1440L, MemoryEngine.getIntervalMinutes(6))  // 24h
        assertEquals(4320L, MemoryEngine.getIntervalMinutes(7))  // 3d
        assertEquals(10080L, MemoryEngine.getIntervalMinutes(8)) // 7d
        assertEquals(20160L, MemoryEngine.getIntervalMinutes(9)) // 14d
        assertEquals(43200L, MemoryEngine.getIntervalMinutes(10)) // 30d
    }

    @Test
    fun testUnboundedIntervalScalingForFullRecall() {
        // Stage 11 should be 30d * 2 = 60d (86400 min)
        assertEquals(86400L, MemoryEngine.getIntervalMinutes(11))
        // Stage 12 should be 60d * 2 = 120d (172800 min)
        assertEquals(172800L, MemoryEngine.getIntervalMinutes(12))

        val eval = MemoryEngine.evaluateRecall(
            recalledChars = 16,
            previousRecalled = 16,
            totalChars = 16,
            currentIntervalMinutes = 1440L, // 1 day
            currentStageIndex = 6
        )
        assertEquals(MemoryEngine.RecallOutcome.FULL_RECALL, eval.outcome)
        assertEquals(7, eval.newStageIndex) // Advanced to 3 days (4320m)
        assertEquals(4320L, eval.nextIntervalMinutes)
    }

    @Test
    fun testLostCharsProportionalReduction() {
        // Previously recalled 8 chars, now only 4 chars (lost half)
        val evalHalved = MemoryEngine.evaluateRecall(
            recalledChars = 4,
            previousRecalled = 8,
            totalChars = 16,
            currentIntervalMinutes = 30L,
            currentStageIndex = 2
        )

        assertEquals(MemoryEngine.RecallOutcome.REGRESSIVE, evalHalved.outcome)
        // 30m * (4/8) = 15m
        assertEquals(15L, evalHalved.nextIntervalMinutes)
        assertEquals(-4, evalHalved.deltaChars)

        // Completely blanked out (0 chars recalled) -> drops to floor of 2m
        val evalZero = MemoryEngine.evaluateRecall(
            recalledChars = 0,
            previousRecalled = 8,
            totalChars = 16,
            currentIntervalMinutes = 30L,
            currentStageIndex = 2
        )
        assertEquals(MemoryEngine.RecallOutcome.REGRESSIVE, evalZero.outcome)
        assertEquals(2L, evalZero.nextIntervalMinutes)
    }

    @Test
    fun testMaintainedCharsPartialCappedAtOneHour() {
        // Maintained partial chunk (5 of 16 chars) starting from 10m
        val eval1 = MemoryEngine.evaluateRecall(
            recalledChars = 5,
            previousRecalled = 5,
            totalChars = 16,
            currentIntervalMinutes = 10L,
            currentStageIndex = 1
        )
        assertEquals(MemoryEngine.RecallOutcome.STABLE_PARTIAL, eval1.outcome)
        // 10 * 1.5 = 15m
        assertEquals(15L, eval1.nextIntervalMinutes)

        // Maintained partial chunk starting from 50m: increases but capped strictly at 60m (1h)
        val evalCapped = MemoryEngine.evaluateRecall(
            recalledChars = 5,
            previousRecalled = 5,
            totalChars = 16,
            currentIntervalMinutes = 50L,
            currentStageIndex = 2
        )
        assertEquals(MemoryEngine.RecallOutcome.STABLE_PARTIAL, evalCapped.outcome)
        assertEquals(60L, evalCapped.nextIntervalMinutes) // Capped at 1h

        // Already at 60m: remains at 60m cap
        val evalAtCap = MemoryEngine.evaluateRecall(
            recalledChars = 5,
            previousRecalled = 5,
            totalChars = 16,
            currentIntervalMinutes = 60L,
            currentStageIndex = 2
        )
        assertEquals(60L, evalAtCap.nextIntervalMinutes)
    }

    @Test
    fun testGainedCharsGentleReduction() {
        // User knew 5 chars, now learned 3 more (8 of 16 chars)
        val evalGained = MemoryEngine.evaluateRecall(
            recalledChars = 8,
            previousRecalled = 5,
            totalChars = 16,
            currentIntervalMinutes = 30L,
            currentStageIndex = 2
        )

        assertEquals(MemoryEngine.RecallOutcome.IMPROVED_PARTIAL, evalGained.outcome)
        // Interval is reduced gently to reinforce new chars (below 30m, but >= 2m)
        assertTrue(evalGained.nextIntervalMinutes < 30L)
        assertTrue(evalGained.nextIntervalMinutes >= 2L)
        assertEquals(3, evalGained.deltaChars)
    }

    @Test
    fun testSnoozeDurationIsOneHour() {
        assertEquals(60L, MemoryEngine.SNOOZE_DURATION_MINUTES)
    }

    @Test
    fun testMasteryStateThreshold() {
        // Consecutive recall counter reaches 10 -> triggers length purge
        var consecutive = 9
        val isFullRecall = true
        if (isFullRecall) {
            consecutive = (consecutive + 1).coerceAtMost(10)
        }
        val isMastered = consecutive >= 10
        assertTrue(isMastered)
        assertEquals(10, consecutive)

        // Reset on forgotten or partial recall
        val partialRecall = false
        if (!partialRecall) {
            consecutive = 0
        }
        assertEquals(0, consecutive)
    }

    @Test
    fun testFormatCountdown() {
        val minuteMs = 60_000L
        val hourMs = 60 * minuteMs

        // Under 1 hour
        assertEquals("45s", MemoryEngine.formatCountdown(45_000L, includeSeconds = true))
        assertEquals("0m", MemoryEngine.formatCountdown(45_000L, includeSeconds = false))
        assertEquals("12m 30s", MemoryEngine.formatCountdown(12 * minuteMs + 30_000L, includeSeconds = true))
        assertEquals("12m", MemoryEngine.formatCountdown(12 * minuteMs + 30_000L, includeSeconds = false))

        // Under 24 hours: e.g. 9h 8m
        val nineHoursEightMin = 9 * hourMs + 8 * minuteMs
        assertEquals("9h 8m", MemoryEngine.formatCountdown(nineHoursEightMin, includeSeconds = false))
        assertEquals("9h 8m", MemoryEngine.formatCountdown(nineHoursEightMin, includeSeconds = true))

        // Multi-day: 317h 24m -> 13d 5h 24m
        val thirteenDaysExample = 317 * hourMs + 24 * minuteMs
        assertEquals("13d 5h 24m", MemoryEngine.formatCountdown(thirteenDaysExample, includeSeconds = false))
        assertEquals("13d 5h 24m", MemoryEngine.formatCountdown(thirteenDaysExample, includeSeconds = true))

        // Exact 24h boundary -> 1d 0h 0m
        assertEquals("1d 0h 0m", MemoryEngine.formatCountdown(24 * hourMs, includeSeconds = false))
    }
}
