package net.forkbox.passrecall.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Metadata entity for a password target.
 * Passwords, hashes, or plaintexts are NEVER stored or requested.
 */
@Entity(
    tableName = "password_cards",
    indices = [Index(value = ["label"], unique = true)]
)
data class PasswordCard(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val label: String,
    val totalCharacters: Int,
    val hint: String = "",
    val lastRecalledChars: Int = 0,
    val currentStageIndex: Int = 0,
    val currentIntervalMinutes: Long = 2L,
    val notificationState: String = STATE_SCHEDULED,
    val lastReviewedAt: Long? = null,
    val nextReviewDue: Long,
    val isSpotlight: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val consecutiveFullRecalls: Int = 0,
    val isLengthDropped: Boolean = false
) {
    companion object {
        const val STATE_IDLE = "IDLE"
        const val STATE_SCHEDULED = "SCHEDULED"
        const val STATE_DELIVERED = "DELIVERED"
        const val STATE_DISMISSED = "DISMISSED"
        const val STATE_SNOOZED = "SNOOZED"
    }
}
