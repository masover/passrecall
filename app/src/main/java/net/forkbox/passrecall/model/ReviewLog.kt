package net.forkbox.passrecall.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Audit log of user review sessions for retention tracking.
 */
@Entity(tableName = "review_logs")
data class ReviewLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val cardId: Long,
    val cardLabel: String,
    val recalledChars: Int,
    val totalChars: Int,
    val deltaChars: Int,
    val outcomeName: String,
    val reviewedAt: Long,
    val previousStageIndex: Int,
    val newStageIndex: Int,
    val scheduledNextDue: Long
)
