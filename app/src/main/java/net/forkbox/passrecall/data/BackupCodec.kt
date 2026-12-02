package net.forkbox.passrecall.data

import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.model.ReviewLog
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ImportMode {
    REPLACE_ALL,
    MERGE_OVERWRITE_MATCHING,
    MERGE_KEEP_EXISTING
}

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val cards: List<PasswordCard>,
    val reviewLogs: List<ReviewLog>,
    val migratedFromVersion: Int? = null,
    val renamedDuplicateCount: Int = 0
)

data class ImportResult(
    val addedCards: Int,
    val replacedCards: Int,
    val skippedCards: Int,
    val importedLogs: Int,
    val mode: ImportMode
)

sealed class BackupParseResult {
    data class Success(val payload: BackupPayload) : BackupParseResult()
    data class Error(val message: String) : BackupParseResult()
}

/**
 * Versioned JSON codec for zero-knowledge PassRecall backups.
 * Never exports or imports password plaintexts or hashes.
 */
object BackupCodec {
    const val FORMAT_ID = "net.forkbox.passrecall.backup"
    const val APP_NAME = "PassRecall"
    const val CURRENT_SCHEMA_VERSION = 2
    const val FILE_EXTENSION = ".passrecall.json"
    const val MAX_BACKUP_BYTES = 5 * 1024 * 1024 // 5 MB safety guard

    private val VALID_NOTIFICATION_STATES = setOf(
        PasswordCard.STATE_IDLE,
        PasswordCard.STATE_SCHEDULED,
        PasswordCard.STATE_DELIVERED,
        PasswordCard.STATE_DISMISSED,
        PasswordCard.STATE_SNOOZED
    )

    fun suggestedFileName(timestampMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US)
        return "passrecall-backup-${formatter.format(Date(timestampMillis))}$FILE_EXTENSION"
    }

    fun encode(
        cards: List<PasswordCard>,
        reviewLogs: List<ReviewLog>,
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject().apply {
            put("format", FORMAT_ID)
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("app", APP_NAME)
            put("exportedAt", exportedAt)
        }

        val cardsArray = JSONArray()
        for (card in cards) {
            val isDropped = card.isLengthDropped
            val safeTotal = if (isDropped) 0 else card.totalCharacters.coerceAtLeast(1)
            val safeRecalled = if (isDropped) 0 else card.lastRecalledChars.coerceIn(0, safeTotal)
            val safeConsecutive = if (isDropped) 10 else card.consecutiveFullRecalls.coerceIn(0, 10)

            cardsArray.put(JSONObject().apply {
                put("id", card.id)
                put("label", card.label.trim())
                put("totalCharacters", safeTotal)
                put("hint", card.hint.trim())
                put("lastRecalledChars", safeRecalled)
                put("currentStageIndex", card.currentStageIndex.coerceAtLeast(0))
                put("currentIntervalMinutes", card.currentIntervalMinutes.coerceAtLeast(1L))
                put("notificationState", card.notificationState)
                if (card.lastReviewedAt != null) {
                    put("lastReviewedAt", card.lastReviewedAt)
                } else {
                    put("lastReviewedAt", JSONObject.NULL)
                }
                put("nextReviewDue", card.nextReviewDue)
                put("isSpotlight", card.isSpotlight)
                put("createdAt", card.createdAt)
                put("consecutiveFullRecalls", safeConsecutive)
                put("isLengthDropped", isDropped)
            })
        }
        root.put("cards", cardsArray)

        val logsArray = JSONArray()
        for (log in reviewLogs) {
            logsArray.put(JSONObject().apply {
                put("id", log.id)
                put("cardId", log.cardId)
                put("cardLabel", log.cardLabel)
                put("recalledChars", log.recalledChars)
                put("totalChars", log.totalChars)
                put("deltaChars", log.deltaChars)
                put("outcomeName", log.outcomeName)
                put("reviewedAt", log.reviewedAt)
                put("previousStageIndex", log.previousStageIndex)
                put("newStageIndex", log.newStageIndex)
                put("scheduledNextDue", log.scheduledNextDue)
            })
        }
        root.put("reviewLogs", logsArray)

        return root.toString(2)
    }

    fun decode(rawJson: String): BackupParseResult {
        if (rawJson.isBlank()) {
            return BackupParseResult.Error("Backup file is empty.")
        }

        val root = try {
            JSONObject(rawJson)
        } catch (_: JSONException) {
            return BackupParseResult.Error("This file is not valid JSON.")
        }

        val format = root.optString("format", "")
        if (format != FORMAT_ID) {
            return BackupParseResult.Error("This file is not a PassRecall backup.")
        }

        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion <= 0) {
            return BackupParseResult.Error("Backup is missing a valid schema version.")
        }
        if (schemaVersion > CURRENT_SCHEMA_VERSION) {
            return BackupParseResult.Error(
                "Backup schema v$schemaVersion is newer than this version of PassRecall supports."
            )
        }

        val cardsArray = root.optJSONArray("cards")
            ?: return BackupParseResult.Error("Backup is missing the cards list.")

        val now = System.currentTimeMillis()
        val exportedAt = root.optLong("exportedAt", now)
        val parsedCards = mutableListOf<PasswordCard>()
        val seenLabels = HashSet<String>()

        for (i in 0 until cardsArray.length()) {
            val obj = cardsArray.optJSONObject(i)
                ?: return BackupParseResult.Error("Invalid card entry at index $i.")

            val label = obj.optString("label", "").trim()
            if (label.isBlank()) {
                return BackupParseResult.Error("Card at index $i is missing a label.")
            }
            if (schemaVersion >= 2 && !seenLabels.add(label)) {
                return BackupParseResult.Error("Backup contains duplicate target label \"$label\".")
            }

            if (!obj.has("nextReviewDue") || obj.isNull("nextReviewDue")) {
                return BackupParseResult.Error("Card \"$label\" is missing nextReviewDue.")
            }

            val isLengthDropped = obj.optBoolean("isLengthDropped", false)
            val rawTotal = obj.optInt("totalCharacters", -1)
            if (!isLengthDropped && rawTotal < 1) {
                return BackupParseResult.Error("Card \"$label\" has an invalid character count.")
            }

            val safeTotal = if (isLengthDropped) 0 else rawTotal.coerceIn(1, 512)
            val rawRecalled = obj.optInt("lastRecalledChars", 0)
            val safeRecalled = if (isLengthDropped) 0 else rawRecalled.coerceIn(0, safeTotal)
            val stageIndex = obj.optInt("currentStageIndex", 0).coerceAtLeast(0)
            val intervalMinutes = obj.optLong("currentIntervalMinutes", 2L).coerceAtLeast(1L)
            val rawState = obj.optString("notificationState", PasswordCard.STATE_SCHEDULED)
            val safeState = if (rawState in VALID_NOTIFICATION_STATES) rawState else PasswordCard.STATE_SCHEDULED
            val lastReviewedAt = if (obj.has("lastReviewedAt") && !obj.isNull("lastReviewedAt")) {
                obj.optLong("lastReviewedAt")
            } else {
                null
            }
            val nextReviewDue = obj.optLong("nextReviewDue")
            val isSpotlight = obj.optBoolean("isSpotlight", false)
            val createdAt = obj.optLong("createdAt", exportedAt)
            val consecutive = if (isLengthDropped) {
                10
            } else {
                obj.optInt("consecutiveFullRecalls", 0).coerceIn(0, 10)
            }

            parsedCards.add(
                PasswordCard(
                    id = obj.optLong("id", 0L),
                    label = label,
                    totalCharacters = safeTotal,
                    hint = obj.optString("hint", "").trim(),
                    lastRecalledChars = safeRecalled,
                    currentStageIndex = stageIndex,
                    currentIntervalMinutes = intervalMinutes,
                    notificationState = safeState,
                    lastReviewedAt = lastReviewedAt,
                    nextReviewDue = nextReviewDue,
                    isSpotlight = isSpotlight,
                    createdAt = createdAt,
                    consecutiveFullRecalls = consecutive,
                    isLengthDropped = isLengthDropped
                )
            )
        }

        val parsedLogs = mutableListOf<ReviewLog>()
        val logsArray = root.optJSONArray("reviewLogs")
        if (logsArray != null) {
            for (i in 0 until logsArray.length()) {
                val obj = logsArray.optJSONObject(i)
                    ?: return BackupParseResult.Error("Invalid review log entry at index $i.")
                val cardLabel = obj.optString("cardLabel", "").trim()
                if (cardLabel.isBlank()) {
                    return BackupParseResult.Error("Review log at index $i is missing a card label.")
                }

                parsedLogs.add(
                    ReviewLog(
                        id = 0L, // Always auto-generate local Room row ID on import
                        cardId = obj.optLong("cardId", 0L),
                        cardLabel = cardLabel,
                        recalledChars = obj.optInt("recalledChars", 0).coerceAtLeast(0),
                        totalChars = obj.optInt("totalChars", 0).coerceAtLeast(0),
                        deltaChars = obj.optInt("deltaChars", 0),
                        outcomeName = obj.optString("outcomeName", "FULL_RECALL"),
                        reviewedAt = obj.optLong("reviewedAt", exportedAt),
                        previousStageIndex = obj.optInt("previousStageIndex", 0).coerceAtLeast(0),
                        newStageIndex = obj.optInt("newStageIndex", 0).coerceAtLeast(0),
                        scheduledNextDue = obj.optLong("scheduledNextDue", exportedAt)
                    )
                )
            }
        }

        val payload = if (schemaVersion == 1) {
            migrateV1ToV2(
                exportedAt = exportedAt,
                cards = parsedCards,
                logs = parsedLogs
            )
        } else {
            BackupPayload(
                schemaVersion = schemaVersion,
                exportedAt = exportedAt,
                cards = parsedCards,
                reviewLogs = parsedLogs
            )
        }

        return BackupParseResult.Success(payload)
    }

    /**
     * Migrates schema v1 backups (which predated unique card labels) to schema v2
     * using the exact same deterministic renaming logic as DB MIGRATION_3_4 before
     * any import conflict resolution runs.
     */
    private fun migrateV1ToV2(
        exportedAt: Long,
        cards: List<PasswordCard>,
        logs: List<ReviewLog>
    ): BackupPayload {
        // Process in ascending positive card ID order (matching DB ORDER BY id ASC),
        // keeping original array order for cards without positive IDs.
        val processOrder = cards.indices.sortedWith(
            compareBy<Int>(
                { index -> cards[index].id.let { id -> if (id > 0L) id else Long.MAX_VALUE } },
                { index -> index }
            )
        )

        val dedupedByIndex = arrayOfNulls<PasswordCard>(cards.size)
        val seenLabels = HashSet<String>()
        val migratedLabelByCardId = mutableMapOf<Long, String>()
        val firstLabelByOriginalTrimmed = mutableMapOf<String, String>()
        var renamedCount = 0

        for (index in processOrder) {
            val card = cards[index]
            val originalTrimmed = card.label.trim()
            val uniqueLabel = LabelDeduplicator.nextUniqueLabel(originalTrimmed, seenLabels)
            if (uniqueLabel != originalTrimmed) {
                renamedCount++
            }
            dedupedByIndex[index] = card.copy(label = uniqueLabel)
            if (card.id > 0L) {
                migratedLabelByCardId[card.id] = uniqueLabel
            }
            if (originalTrimmed !in firstLabelByOriginalTrimmed) {
                firstLabelByOriginalTrimmed[originalTrimmed] = uniqueLabel
            }
        }

        val migratedCards = dedupedByIndex.map { it!! }
        val migratedLogs = logs.map { log ->
            val origLabel = log.cardLabel.trim()
            val updatedLabel = (if (log.cardId > 0L) migratedLabelByCardId[log.cardId] else null)
                ?: firstLabelByOriginalTrimmed[origLabel]
                ?: origLabel
            log.copy(cardLabel = updatedLabel)
        }

        return BackupPayload(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exportedAt = exportedAt,
            cards = migratedCards,
            reviewLogs = migratedLogs,
            migratedFromVersion = 1,
            renamedDuplicateCount = renamedCount
        )
    }
}
