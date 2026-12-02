package net.forkbox.passrecall

import net.forkbox.passrecall.data.BackupCodec
import net.forkbox.passrecall.data.BackupParseResult
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.model.ReviewLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupCodecTest {

    @Test
    fun `encode and decode round trip preserves cards logs and mastered state`() {
        val normalCard = PasswordCard(
            id = 42L,
            label = "Vault Master Key",
            totalCharacters = 20,
            hint = "4 diceware words",
            lastRecalledChars = 16,
            currentStageIndex = 4,
            currentIntervalMinutes = 360L,
            notificationState = PasswordCard.STATE_SCHEDULED,
            lastReviewedAt = 1_700_000_000_000L,
            nextReviewDue = 1_700_021_600_000L,
            isSpotlight = true,
            createdAt = 1_699_000_000_000L,
            consecutiveFullRecalls = 3,
            isLengthDropped = false
        )
        val masteredCard = PasswordCard(
            id = 99L,
            label = "LUKS Disk",
            totalCharacters = 0,
            hint = "Root partition",
            lastRecalledChars = 0,
            currentStageIndex = 11,
            currentIntervalMinutes = 86400L,
            notificationState = PasswordCard.STATE_SCHEDULED,
            lastReviewedAt = 1_700_000_100_000L,
            nextReviewDue = 1_705_184_100_000L,
            isSpotlight = false,
            createdAt = 1_695_000_000_000L,
            consecutiveFullRecalls = 10,
            isLengthDropped = true
        )
        val log = ReviewLog(
            id = 7L,
            cardId = 42L,
            cardLabel = "Vault Master Key",
            recalledChars = 16,
            totalChars = 20,
            deltaChars = 4,
            outcomeName = "IMPROVED_PARTIAL",
            reviewedAt = 1_700_000_000_000L,
            previousStageIndex = 3,
            newStageIndex = 4,
            scheduledNextDue = 1_700_021_600_000L
        )

        val json = BackupCodec.encode(
            cards = listOf(normalCard, masteredCard),
            reviewLogs = listOf(log),
            exportedAt = 1_700_050_000_000L
        )

        val result = BackupCodec.decode(json)
        assertTrue(result is BackupParseResult.Success)
        val payload = (result as BackupParseResult.Success).payload
        assertEquals(2, payload.schemaVersion)
        assertEquals(null, payload.migratedFromVersion)
        assertEquals(0, payload.renamedDuplicateCount)
        assertEquals(1_700_050_000_000L, payload.exportedAt)
        assertEquals(2, payload.cards.size)
        assertEquals(1, payload.reviewLogs.size)

        assertEquals(normalCard, payload.cards[0])
        assertEquals(masteredCard, payload.cards[1])
        assertEquals(42L, payload.reviewLogs[0].cardId)
        assertEquals("Vault Master Key", payload.reviewLogs[0].cardLabel)
        assertEquals(0L, payload.reviewLogs[0].id) // Room ID reset on import
    }

    @Test
    fun `decode rejects unrelated json without PassRecall format marker`() {
        val randomJson = """
            {
              "name": "some-other-app",
              "version": "1.0.0",
              "cards": []
            }
        """.trimIndent()

        val result = BackupCodec.decode(randomJson)
        assertTrue(result is BackupParseResult.Error)
        assertTrue((result as BackupParseResult.Error).message.contains("PassRecall"))
    }

    @Test
    fun `decode rejects newer unsupported schema versions and malformed json`() {
        val futureBackup = """
            {
              "format": "${BackupCodec.FORMAT_ID}",
              "schemaVersion": 999,
              "cards": []
            }
        """.trimIndent()
        assertTrue(BackupCodec.decode(futureBackup) is BackupParseResult.Error)
        assertTrue(BackupCodec.decode("{ not valid json") is BackupParseResult.Error)
        assertTrue(BackupCodec.decode("   ") is BackupParseResult.Error)
    }

    @Test
    fun `decode enforces purged zero length on mastered cards`() {
        val tamperedMasteredJson = """
            {
              "format": "${BackupCodec.FORMAT_ID}",
              "schemaVersion": 1,
              "exportedAt": 1700000000000,
              "cards": [
                {
                  "id": 1,
                  "label": "Bank",
                  "totalCharacters": 24,
                  "lastRecalledChars": 24,
                  "currentStageIndex": 10,
                  "currentIntervalMinutes": 43200,
                  "nextReviewDue": 1700500000000,
                  "consecutiveFullRecalls": 4,
                  "isLengthDropped": true
                }
              ],
              "reviewLogs": []
            }
        """.trimIndent()

        val result = BackupCodec.decode(tamperedMasteredJson) as BackupParseResult.Success
        val card = result.payload.cards.single()
        assertEquals(0, card.totalCharacters)
        assertEquals(0, card.lastRecalledChars)
        assertEquals(10, card.consecutiveFullRecalls)
        assertTrue(card.isLengthDropped)
    }

    @Test
    fun `decode rejects duplicate card labels in schema v2 backup`() {
        val dupBackupJson = """
            {
              "format": "${BackupCodec.FORMAT_ID}",
              "schemaVersion": 2,
              "exportedAt": 1700000000000,
              "cards": [
                {
                  "id": 1,
                  "label": "Email",
                  "totalCharacters": 16,
                  "nextReviewDue": 1700500000000
                },
                {
                  "id": 2,
                  "label": " Email ",
                  "totalCharacters": 18,
                  "nextReviewDue": 1700600000000
                }
              ],
              "reviewLogs": []
            }
        """.trimIndent()

        val result = BackupCodec.decode(dupBackupJson)
        assertTrue(result is BackupParseResult.Error)
        assertTrue((result as BackupParseResult.Error).message.contains("duplicate"))
    }

    @Test
    fun `decode migrates schema v1 backup with duplicate labels and updates matching review logs`() {
        val v1Json = """
            {
              "format": "${BackupCodec.FORMAT_ID}",
              "schemaVersion": 1,
              "exportedAt": 1700000000000,
              "cards": [
                {
                  "id": 4,
                  "label": "Bank",
                  "totalCharacters": 20,
                  "nextReviewDue": 1700100000000
                },
                {
                  "id": 2,
                  "label": "Bank (2)",
                  "totalCharacters": 16,
                  "nextReviewDue": 1700200000000
                },
                {
                  "id": 3,
                  "label": " Bank ",
                  "totalCharacters": 18,
                  "nextReviewDue": 1700300000000
                },
                {
                  "id": 1,
                  "label": "Bank",
                  "totalCharacters": 14,
                  "nextReviewDue": 1700400000000
                }
              ],
              "reviewLogs": [
                {
                  "cardId": 3,
                  "cardLabel": " Bank ",
                  "recalledChars": 10,
                  "totalChars": 18,
                  "deltaChars": 10,
                  "outcomeName": "IMPROVED_PARTIAL",
                  "reviewedAt": 1699990000000,
                  "previousStageIndex": 0,
                  "newStageIndex": 1,
                  "scheduledNextDue": 1700300000000
                },
                {
                  "cardId": 4,
                  "cardLabel": "Bank",
                  "recalledChars": 20,
                  "totalChars": 20,
                  "deltaChars": 4,
                  "outcomeName": "FULL_RECALL",
                  "reviewedAt": 1699995000000,
                  "previousStageIndex": 1,
                  "newStageIndex": 2,
                  "scheduledNextDue": 1700100000000
                },
                {
                  "cardId": 999,
                  "cardLabel": "Deleted Card",
                  "recalledChars": 5,
                  "totalChars": 10,
                  "deltaChars": 0,
                  "outcomeName": "REGRESSIVE",
                  "reviewedAt": 1699980000000,
                  "previousStageIndex": 1,
                  "newStageIndex": 0,
                  "scheduledNextDue": 1699980120000
                }
              ]
            }
        """.trimIndent()

        val result = BackupCodec.decode(v1Json)
        assertTrue(result is BackupParseResult.Success)
        val payload = (result as BackupParseResult.Success).payload
        assertEquals(2, payload.schemaVersion)
        assertEquals(1, payload.migratedFromVersion)
        assertEquals(2, payload.renamedDuplicateCount)

        val labelById = payload.cards.associate { it.id to it.label }
        assertEquals("Bank", labelById[1L])
        assertEquals("Bank (2)", labelById[2L])
        assertEquals("Bank (3)", labelById[3L])
        assertEquals("Bank (4)", labelById[4L])

        assertEquals("Bank (3)", payload.reviewLogs[0].cardLabel)
        assertEquals("Bank (4)", payload.reviewLogs[1].cardLabel)
        assertEquals("Deleted Card", payload.reviewLogs[2].cardLabel)
    }

    @Test
    fun `suggested filename uses passrecall json compound extension`() {
        val name = BackupCodec.suggestedFileName(1_700_000_000_000L)
        assertTrue(name.startsWith("passrecall-backup-"))
        assertTrue(name.endsWith(".passrecall.json"))
    }
}
