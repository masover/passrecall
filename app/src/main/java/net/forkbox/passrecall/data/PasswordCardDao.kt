package net.forkbox.passrecall.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.model.ReviewLog
import kotlinx.coroutines.flow.Flow

@Dao
interface PasswordCardDao {

    @Query("SELECT * FROM password_cards ORDER BY nextReviewDue ASC")
    fun getAllCards(): Flow<List<PasswordCard>>

    @Query("SELECT * FROM password_cards WHERE id = :id LIMIT 1")
    suspend fun getCardById(id: Long): PasswordCard?

    @Query("SELECT * FROM password_cards WHERE isSpotlight = 1 LIMIT 1")
    fun getSpotlightCard(): Flow<PasswordCard?>

    @Query("SELECT * FROM password_cards ORDER BY nextReviewDue ASC LIMIT 1")
    suspend fun getEarliestDueCard(): PasswordCard?

    @Query("SELECT * FROM password_cards WHERE nextReviewDue > :currentTime ORDER BY nextReviewDue ASC LIMIT 1")
    suspend fun getNextFutureDueCard(currentTime: Long): PasswordCard?

    @Query("SELECT * FROM password_cards WHERE nextReviewDue <= :currentTime ORDER BY nextReviewDue ASC")
    suspend fun getCardsDueBefore(currentTime: Long): List<PasswordCard>

    @Query("SELECT * FROM password_cards WHERE label = :label LIMIT 1")
    suspend fun getCardByLabel(label: String): PasswordCard?

    @Query("SELECT COUNT(*) FROM password_cards")
    suspend fun countCards(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCard(card: PasswordCard): Long

    @Update
    suspend fun updateCard(card: PasswordCard)

    @Delete
    suspend fun deleteCard(card: PasswordCard)

    @Query("UPDATE password_cards SET isSpotlight = 0")
    suspend fun clearSpotlight()

    @Query("UPDATE password_cards SET isSpotlight = 1 WHERE id = :cardId")
    suspend fun setSpotlight(cardId: Long)

    @Transaction
    suspend fun makeSpotlight(cardId: Long) {
        clearSpotlight()
        setSpotlight(cardId)
    }

    @Query("UPDATE password_cards SET notificationState = :state WHERE id = :cardId")
    suspend fun updateNotificationState(cardId: Long, state: String)

    @Query("UPDATE password_cards SET notificationState = :state WHERE nextReviewDue <= :currentTime AND notificationState != :state")
    suspend fun markDueCardsAsDelivered(currentTime: Long, state: String = PasswordCard.STATE_DELIVERED)

    @Query("UPDATE password_cards SET notificationState = :state WHERE notificationState = :fromState")
    suspend fun updateStateTransitions(fromState: String, state: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewLog(log: ReviewLog)

    @Query("SELECT * FROM password_cards ORDER BY nextReviewDue ASC")
    suspend fun getAllCardsOnce(): List<PasswordCard>

    @Query("SELECT * FROM review_logs ORDER BY reviewedAt DESC")
    suspend fun getAllReviewLogsOnce(): List<ReviewLog>

    @Query("DELETE FROM password_cards")
    suspend fun deleteAllCards()

    @Query("DELETE FROM review_logs")
    suspend fun deleteAllReviewLogs()

    @Query("SELECT * FROM review_logs ORDER BY reviewedAt DESC LIMIT :limit")
    fun getRecentReviewLogs(limit: Int = 50): Flow<List<ReviewLog>>

    @Query("DELETE FROM review_logs WHERE reviewedAt < :cutoffTimestamp")
    suspend fun pruneLogsOlderThan(cutoffTimestamp: Long)

    @Query("DELETE FROM review_logs WHERE id NOT IN (SELECT id FROM review_logs ORDER BY reviewedAt DESC LIMIT :limit)")
    suspend fun pruneLogsBeyondLimit(limit: Int = 20)

    @Transaction
    suspend fun applyBackupImport(
        payload: BackupPayload,
        mode: ImportMode
    ): ImportResult {
        data class LogDedupKey(
            val labelNorm: String,
            val reviewedAt: Long,
            val recalledChars: Int,
            val outcomeName: String
        )

        var addedCards = 0
        var replacedCards = 0
        var skippedCards = 0
        var importedLogs = 0

        when (mode) {
            ImportMode.REPLACE_ALL -> {
                deleteAllCards()
                deleteAllReviewLogs()

                var spotlightAssigned = false
                val idMap = mutableMapOf<Long, Long>()
                val labelIdMap = mutableMapOf<String, Long>()

                for (card in payload.cards) {
                    val trimmedLabel = card.label.trim()
                    val grantSpotlight = !spotlightAssigned && card.isSpotlight
                    if (grantSpotlight) spotlightAssigned = true
                    val newId = insertCard(
                        card.copy(
                            id = 0L,
                            label = trimmedLabel,
                            isSpotlight = grantSpotlight
                        )
                    )
                    if (card.id != 0L) idMap[card.id] = newId
                    labelIdMap[trimmedLabel] = newId
                    addedCards++
                }

                for (log in payload.reviewLogs) {
                    val trimmedLabel = log.cardLabel.trim()
                    val mappedCardId = idMap[log.cardId] ?: labelIdMap[trimmedLabel] ?: log.cardId
                    insertReviewLog(log.copy(id = 0L, cardId = mappedCardId, cardLabel = trimmedLabel))
                    importedLogs++
                }
            }

            ImportMode.MERGE_OVERWRITE_MATCHING -> {
                val existingCards = getAllCardsOnce()
                val existingByLabel = existingCards.associateBy { it.label.trim() }.toMutableMap()
                val seenLogKeys = getAllReviewLogsOnce().mapTo(mutableSetOf()) {
                    LogDedupKey(
                        labelNorm = it.cardLabel.trim(),
                        reviewedAt = it.reviewedAt,
                        recalledChars = it.recalledChars,
                        outcomeName = it.outcomeName
                    )
                }

                var spotlightAssigned = existingCards.any { it.isSpotlight }
                val idMap = mutableMapOf<Long, Long>()
                val labelIdMap = mutableMapOf<String, Long>()

                for (card in payload.cards) {
                    val trimmedLabel = card.label.trim()
                    val existing = existingByLabel[trimmedLabel]
                    if (existing != null) {
                        val keepSpotlight = existing.isSpotlight || (!spotlightAssigned && card.isSpotlight)
                        if (keepSpotlight) spotlightAssigned = true
                        val updated = card.copy(
                            id = existing.id,
                            label = trimmedLabel,
                            isSpotlight = keepSpotlight
                        )
                        updateCard(updated)
                        existingByLabel[trimmedLabel] = updated
                        if (card.id != 0L) idMap[card.id] = existing.id
                        labelIdMap[trimmedLabel] = existing.id
                        replacedCards++
                    } else {
                        val grantSpotlight = !spotlightAssigned && card.isSpotlight
                        if (grantSpotlight) spotlightAssigned = true
                        val newId = insertCard(
                            card.copy(
                                id = 0L,
                                label = trimmedLabel,
                                isSpotlight = grantSpotlight
                            )
                        )
                        val inserted = card.copy(
                            id = newId,
                            label = trimmedLabel,
                            isSpotlight = grantSpotlight
                        )
                        existingByLabel[trimmedLabel] = inserted
                        if (card.id != 0L) idMap[card.id] = newId
                        labelIdMap[trimmedLabel] = newId
                        addedCards++
                    }
                }

                for (log in payload.reviewLogs) {
                    val trimmedLabel = log.cardLabel.trim()
                    val mappedCardId = idMap[log.cardId] ?: labelIdMap[trimmedLabel] ?: log.cardId
                    val key = LogDedupKey(
                        labelNorm = trimmedLabel,
                        reviewedAt = log.reviewedAt,
                        recalledChars = log.recalledChars,
                        outcomeName = log.outcomeName
                    )
                    if (seenLogKeys.add(key)) {
                        insertReviewLog(log.copy(id = 0L, cardId = mappedCardId, cardLabel = trimmedLabel))
                        importedLogs++
                    }
                }
            }

            ImportMode.MERGE_KEEP_EXISTING -> {
                val existingCards = getAllCardsOnce()
                val existingLabels = existingCards.mapTo(mutableSetOf()) { it.label.trim() }
                val seenLogKeys = getAllReviewLogsOnce().mapTo(mutableSetOf()) {
                    LogDedupKey(
                        labelNorm = it.cardLabel.trim(),
                        reviewedAt = it.reviewedAt,
                        recalledChars = it.recalledChars,
                        outcomeName = it.outcomeName
                    )
                }

                var spotlightAssigned = existingCards.any { it.isSpotlight }
                val addedIdMap = mutableMapOf<Long, Long>()
                val addedLabelIdMap = mutableMapOf<String, Long>()

                for (card in payload.cards) {
                    val trimmedLabel = card.label.trim()
                    if (trimmedLabel in existingLabels) {
                        skippedCards++
                    } else {
                        existingLabels.add(trimmedLabel)
                        val grantSpotlight = !spotlightAssigned && card.isSpotlight
                        if (grantSpotlight) spotlightAssigned = true
                        val newId = insertCard(
                            card.copy(
                                id = 0L,
                                label = trimmedLabel,
                                isSpotlight = grantSpotlight
                            )
                        )
                        if (card.id != 0L) addedIdMap[card.id] = newId
                        addedLabelIdMap[trimmedLabel] = newId
                        addedCards++
                    }
                }

                for (log in payload.reviewLogs) {
                    val trimmedLabel = log.cardLabel.trim()
                    val mappedCardId = addedIdMap[log.cardId] ?: addedLabelIdMap[trimmedLabel]
                    if (mappedCardId != null) {
                        val key = LogDedupKey(
                            labelNorm = trimmedLabel,
                            reviewedAt = log.reviewedAt,
                            recalledChars = log.recalledChars,
                            outcomeName = log.outcomeName
                        )
                        if (seenLogKeys.add(key)) {
                            insertReviewLog(log.copy(id = 0L, cardId = mappedCardId, cardLabel = trimmedLabel))
                            importedLogs++
                        }
                    }
                }
            }
        }

        val finalCards = getAllCardsOnce()
        if (finalCards.isNotEmpty() && finalCards.none { it.isSpotlight }) {
            setSpotlight(finalCards.first().id)
        }

        return ImportResult(
            addedCards = addedCards,
            replacedCards = replacedCards,
            skippedCards = skippedCards,
            importedLogs = importedLogs,
            mode = mode
        )
    }
}
