package net.forkbox.passrecall.data

import android.content.Context
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.model.ReviewLog
import net.forkbox.passrecall.notification.AlarmScheduler
import net.forkbox.passrecall.notification.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class PasswordRepository(
    private val dao: PasswordCardDao,
    private val context: Context
) {

    companion object {
        const val MAX_HISTORY_ITEMS = 20
        const val ONE_WEEK_MILLIS = 7L * 24 * 60 * 60 * 1000L // 1 week
    }

    val allCards: Flow<List<PasswordCard>> = dao.getAllCards()
    val spotlightCard: Flow<PasswordCard?> = dao.getSpotlightCard()
    val recentLogs: Flow<List<ReviewLog>> = dao.getRecentReviewLogs(MAX_HISTORY_ITEMS).map { logs ->
        val cutoff = System.currentTimeMillis() - ONE_WEEK_MILLIS
        logs.filter { it.reviewedAt >= cutoff }
    }

    fun hasCompletedOnboarding(): Boolean {
        val prefs = context.getSharedPreferences("passrecall_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("has_completed_onboarding", false)
    }

    fun setCompletedOnboarding(completed: Boolean = true) {
        val prefs = context.getSharedPreferences("passrecall_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("has_completed_onboarding", completed).apply()
    }

    fun isHighContrastEnabled(): Boolean {
        val prefs = context.getSharedPreferences("passrecall_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("high_contrast_enabled", false)
    }

    fun setHighContrastEnabled(enabled: Boolean) {
        val prefs = context.getSharedPreferences("passrecall_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("high_contrast_enabled", enabled).apply()
    }

    suspend fun getCardById(id: Long): PasswordCard? = withContext(Dispatchers.IO) {
        dao.getCardById(id)
    }

    suspend fun getCardsDueBefore(currentTime: Long): List<PasswordCard> = withContext(Dispatchers.IO) {
        dao.getCardsDueBefore(currentTime)
    }

    suspend fun getEarliestDueCard(): PasswordCard? = withContext(Dispatchers.IO) {
        dao.getEarliestDueCard()
    }

    suspend fun addCard(
        label: String,
        totalChars: Int,
        hint: String
    ): Long = withContext(Dispatchers.IO) {
        val trimmedLabel = label.trim()
        require(trimmedLabel.isNotBlank()) { "Label is required." }
        if (dao.getCardByLabel(trimmedLabel) != null) {
            throw IllegalArgumentException("A target named \"$trimmedLabel\" already exists.")
        }

        val count = dao.countCards()
        val isFirst = count == 0
        val now = System.currentTimeMillis()
        val initialIntervalMinutes = MemoryEngine.getIntervalMinutes(0) // 2m
        val nextDue = now + (initialIntervalMinutes * 60 * 1000L)

        val card = PasswordCard(
            label = trimmedLabel,
            totalCharacters = totalChars.coerceAtLeast(1),
            hint = hint.trim(),
            lastRecalledChars = 0,
            currentStageIndex = 0,
            currentIntervalMinutes = initialIntervalMinutes,
            notificationState = PasswordCard.STATE_SCHEDULED,
            lastReviewedAt = null,
            nextReviewDue = nextDue,
            isSpotlight = isFirst,
            createdAt = now
        )

        val newId = dao.insertCard(card)
        updateAlarms()
        newId
    }

    suspend fun updateCardDetails(
        cardId: Long,
        label: String,
        totalChars: Int,
        hint: String
    ) = withContext(Dispatchers.IO) {
        val existing = dao.getCardById(cardId) ?: return@withContext
        val trimmedLabel = label.trim()
        require(trimmedLabel.isNotBlank()) { "Label is required." }
        val conflicting = dao.getCardByLabel(trimmedLabel)
        if (conflicting != null && conflicting.id != cardId) {
            throw IllegalArgumentException("A target named \"$trimmedLabel\" already exists.")
        }

        val updated = if (existing.isLengthDropped) {
            existing.copy(
                label = trimmedLabel,
                hint = hint.trim(),
                totalCharacters = 0,
                lastRecalledChars = 0
            )
        } else {
            val safeTotalChars = totalChars.coerceAtLeast(1)
            existing.copy(
                label = trimmedLabel,
                totalCharacters = safeTotalChars,
                hint = hint.trim(),
                lastRecalledChars = existing.lastRecalledChars.coerceAtMost(safeTotalChars)
            )
        }
        dao.updateCard(updated)
    }

    suspend fun deleteCard(card: PasswordCard) = withContext(Dispatchers.IO) {
        dao.deleteCard(card)
        if (card.isSpotlight) {
            val remaining = dao.getEarliestDueCard()
            if (remaining != null) {
                dao.setSpotlight(remaining.id)
            }
        }
        updateAlarms()
        vacuumDatabase()
    }

    suspend fun vacuumDatabase() = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getInstance(context)
            db.openHelper.writableDatabase.execSQL("VACUUM")
            val prefs = context.getSharedPreferences("passrecall_prefs", Context.MODE_PRIVATE)
            prefs.edit().putLong("last_vacuum_time_millis", System.currentTimeMillis()).apply()
        } catch (e: Exception) {
            android.util.Log.e("PasswordRepository", "VACUUM failed", e)
        }
    }

    suspend fun checkMonthlyVacuum() = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("passrecall_prefs", Context.MODE_PRIVATE)
        val lastVacuum = prefs.getLong("last_vacuum_time_millis", 0L)
        val now = System.currentTimeMillis()
        val oneMonthMillis = 30L * 24 * 60 * 60 * 1000L
        if (lastVacuum == 0L) {
            prefs.edit().putLong("last_vacuum_time_millis", now).apply()
        } else if (now - lastVacuum > oneMonthMillis) {
            vacuumDatabase()
        }
    }

    suspend fun setSpotlight(cardId: Long) = withContext(Dispatchers.IO) {
        dao.makeSpotlight(cardId)
        updateAlarms()
    }

    suspend fun dismissCardNotification(cardId: Long) = withContext(Dispatchers.IO) {
        dao.updateNotificationState(cardId, PasswordCard.STATE_DISMISSED)
        NotificationHelper.dismissNotification(context)
    }

    suspend fun snoozeCard(
        cardId: Long,
        snoozeMinutes: Long = MemoryEngine.SNOOZE_DURATION_MINUTES
    ) = withContext(Dispatchers.IO) {
        val card = dao.getCardById(cardId) ?: return@withContext
        val now = System.currentTimeMillis()
        val nextDue = now + (snoozeMinutes * 60 * 1000L)
        val updated = card.copy(
            nextReviewDue = nextDue,
            notificationState = PasswordCard.STATE_SNOOZED
        )
        dao.updateCard(updated)

        // Dismiss notification on snooze
        NotificationHelper.dismissNotification(context)
        updateAlarms()
    }

    suspend fun processReview(
        cardId: Long,
        recalledChars: Int
    ): MemoryEngine.ReviewEvaluation = withContext(Dispatchers.IO) {
        val card = dao.getCardById(cardId) ?: error("Card with id $cardId not found")
        val now = System.currentTimeMillis()

        // Hysteresis calculation with delta (gained, maintained, lost)
        val eval = MemoryEngine.evaluateRecall(
            recalledChars = recalledChars,
            previousRecalled = card.lastRecalledChars,
            totalChars = card.totalCharacters,
            currentIntervalMinutes = card.currentIntervalMinutes,
            currentStageIndex = card.currentStageIndex
        )

        val nextIntervalMillis = eval.nextIntervalMinutes * 60 * 1000L
        val nextDue = now + nextIntervalMillis

        val isFullRecall = recalledChars == card.totalCharacters
        val newConsecutive = if (isFullRecall) {
            (card.consecutiveFullRecalls + 1).coerceAtMost(10)
        } else {
            0
        }
        val dropLength = newConsecutive >= 10

        val updatedCard = if (dropLength) {
            // Mastered: Purge password length completely from database storage
            card.copy(
                totalCharacters = 0,
                lastRecalledChars = 0,
                currentStageIndex = eval.newStageIndex,
                currentIntervalMinutes = eval.nextIntervalMinutes,
                notificationState = PasswordCard.STATE_SCHEDULED,
                lastReviewedAt = now,
                nextReviewDue = nextDue,
                consecutiveFullRecalls = 10,
                isLengthDropped = true
            )
        } else {
            card.copy(
                lastRecalledChars = recalledChars.coerceIn(0, card.totalCharacters),
                currentStageIndex = eval.newStageIndex,
                currentIntervalMinutes = eval.nextIntervalMinutes,
                notificationState = PasswordCard.STATE_SCHEDULED,
                lastReviewedAt = now,
                nextReviewDue = nextDue,
                consecutiveFullRecalls = newConsecutive,
                isLengthDropped = false
            )
        }
        dao.updateCard(updatedCard)

        // Insert audit log
        val log = ReviewLog(
            cardId = card.id,
            cardLabel = card.label,
            recalledChars = recalledChars,
            totalChars = card.totalCharacters,
            deltaChars = eval.deltaChars,
            outcomeName = eval.outcome.name,
            reviewedAt = now,
            previousStageIndex = card.currentStageIndex,
            newStageIndex = eval.newStageIndex,
            scheduledNextDue = nextDue
        )
        dao.insertReviewLog(log)
        // Automatically prune audit logs older than 1 week AND prune beyond 20 records
        dao.pruneLogsOlderThan(now - ONE_WEEK_MILLIS)
        dao.pruneLogsBeyondLimit(MAX_HISTORY_ITEMS)

        // Dismiss active notification on completion of review
        NotificationHelper.dismissNotification(context)
        updateAlarms()

        eval
    }

    suspend fun processMasteredReview(
        cardId: Long,
        remembered: Boolean,
        newLengthIfForgotten: Int? = null
    ): MemoryEngine.ReviewEvaluation = withContext(Dispatchers.IO) {
        val card = dao.getCardById(cardId) ?: error("Card with id $cardId not found")
        val now = System.currentTimeMillis()

        if (remembered) {
            val nextStage = card.currentStageIndex + 1
            val nextIntervalMinutes = MemoryEngine.getIntervalMinutes(nextStage)
            val nextDue = now + (nextIntervalMinutes * 60 * 1000L)

            val updatedCard = card.copy(
                totalCharacters = 0,
                lastRecalledChars = 0,
                currentStageIndex = nextStage,
                currentIntervalMinutes = nextIntervalMinutes,
                notificationState = PasswordCard.STATE_SCHEDULED,
                lastReviewedAt = now,
                nextReviewDue = nextDue,
                consecutiveFullRecalls = 10,
                isLengthDropped = true
            )
            dao.updateCard(updatedCard)

            val log = ReviewLog(
                cardId = card.id,
                cardLabel = card.label,
                recalledChars = 0,
                totalChars = 0,
                deltaChars = 0,
                outcomeName = MemoryEngine.RecallOutcome.FULL_RECALL.name,
                reviewedAt = now,
                previousStageIndex = card.currentStageIndex,
                newStageIndex = nextStage,
                scheduledNextDue = nextDue
            )
            dao.insertReviewLog(log)
            dao.pruneLogsOlderThan(now - ONE_WEEK_MILLIS)
            dao.pruneLogsBeyondLimit(MAX_HISTORY_ITEMS)

            NotificationHelper.dismissNotification(context)
            updateAlarms()

            MemoryEngine.ReviewEvaluation(
                newStageIndex = nextStage,
                nextIntervalMinutes = nextIntervalMinutes,
                deltaChars = 0,
                outcome = MemoryEngine.RecallOutcome.FULL_RECALL,
                explanation = "Mastered recall! Advanced to ${MemoryEngine.formatInterval(nextIntervalMinutes)} interval."
            )
        } else {
            // Forgotten: restore length, reset to stage 0 (2m floor)
            val restoredChars = (newLengthIfForgotten ?: 16).coerceAtLeast(1)
            val initialInterval = MemoryEngine.getIntervalMinutes(0)
            val nextDue = now + (initialInterval * 60 * 1000L)

            val updatedCard = card.copy(
                totalCharacters = restoredChars,
                lastRecalledChars = 0,
                currentStageIndex = 0,
                currentIntervalMinutes = initialInterval,
                notificationState = PasswordCard.STATE_SCHEDULED,
                lastReviewedAt = now,
                nextReviewDue = nextDue,
                consecutiveFullRecalls = 0,
                isLengthDropped = false
            )
            dao.updateCard(updatedCard)

            val log = ReviewLog(
                cardId = card.id,
                cardLabel = card.label,
                recalledChars = 0,
                totalChars = restoredChars,
                deltaChars = 0,
                outcomeName = MemoryEngine.RecallOutcome.REGRESSIVE.name,
                reviewedAt = now,
                previousStageIndex = card.currentStageIndex,
                newStageIndex = 0,
                scheduledNextDue = nextDue
            )
            dao.insertReviewLog(log)
            dao.pruneLogsOlderThan(now - ONE_WEEK_MILLIS)
            dao.pruneLogsBeyondLimit(MAX_HISTORY_ITEMS)

            NotificationHelper.dismissNotification(context)
            updateAlarms()

            MemoryEngine.ReviewEvaluation(
                newStageIndex = 0,
                nextIntervalMinutes = initialInterval,
                deltaChars = 0,
                outcome = MemoryEngine.RecallOutcome.REGRESSIVE,
                explanation = "Password forgotten. Training baseline restored ($restoredChars chars, 2m interval)."
            )
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val cards = dao.getAllCardsOnce()
        val logs = dao.getAllReviewLogsOnce()
        BackupCodec.encode(cards = cards, reviewLogs = logs)
    }

    suspend fun stageBackupFileForShare(): java.io.File = withContext(Dispatchers.IO) {
        val json = exportBackupJson()
        val backupsDir = java.io.File(context.cacheDir, "backups").apply {
            mkdirs()
        }
        // Clean up older temporary backup files so cache stays tidy
        backupsDir.listFiles()?.forEach { file ->
            if (file.isFile) {
                file.delete()
            }
        }
        val targetFile = java.io.File(backupsDir, BackupCodec.suggestedFileName())
        targetFile.writeText(json, Charsets.UTF_8)
        targetFile
    }

    suspend fun importBackup(
        payload: BackupPayload,
        mode: ImportMode
    ): ImportResult = withContext(Dispatchers.IO) {
        val result = dao.applyBackupImport(payload, mode)
        NotificationHelper.dismissNotification(context)
        updateAlarms()
        result
    }

    private suspend fun updateAlarms() {
        val now = System.currentTimeMillis()
        val nextFuture = dao.getNextFutureDueCard(now)
        if (nextFuture != null) {
            AlarmScheduler.scheduleNextAlarm(context, nextFuture.nextReviewDue)
        } else {
            AlarmScheduler.cancelAlarm(context)
        }
    }
}
