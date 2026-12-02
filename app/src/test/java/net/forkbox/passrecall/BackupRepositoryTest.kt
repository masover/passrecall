package net.forkbox.passrecall

import android.app.AlarmManager
import android.content.Context
import androidx.core.content.FileProvider
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import net.forkbox.passrecall.data.AppDatabase
import net.forkbox.passrecall.data.BackupCodec
import net.forkbox.passrecall.data.BackupParseResult
import net.forkbox.passrecall.data.BackupPayload
import net.forkbox.passrecall.data.ImportMode
import net.forkbox.passrecall.data.PasswordRepository
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.model.ReviewLog
import net.forkbox.passrecall.ui.viewmodel.PasswordRecallViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: PasswordRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = PasswordRepository(db.passwordCardDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun sampleCard(
        id: Long = 0L,
        label: String,
        totalChars: Int = 16,
        hint: String = "",
        stage: Int = 1,
        nextDue: Long = System.currentTimeMillis() + 600_000L,
        isSpotlight: Boolean = false
    ) = PasswordCard(
        id = id,
        label = label,
        totalCharacters = totalChars,
        hint = hint,
        lastRecalledChars = totalChars / 2,
        currentStageIndex = stage,
        currentIntervalMinutes = 10L,
        notificationState = PasswordCard.STATE_SCHEDULED,
        lastReviewedAt = System.currentTimeMillis() - 60_000L,
        nextReviewDue = nextDue,
        isSpotlight = isSpotlight,
        createdAt = System.currentTimeMillis() - 120_000L
    )

    private fun sampleLog(cardId: Long, label: String, reviewedAt: Long) = ReviewLog(
        id = 0L,
        cardId = cardId,
        cardLabel = label,
        recalledChars = 8,
        totalChars = 16,
        deltaChars = 2,
        outcomeName = "IMPROVED_PARTIAL",
        reviewedAt = reviewedAt,
        previousStageIndex = 0,
        newStageIndex = 1,
        scheduledNextDue = reviewedAt + 600_000L
    )

    @Test
    fun `replace all clears existing records remaps log card ids and schedules alarm`() = runBlocking {
        val dao = db.passwordCardDao()
        dao.insertCard(sampleCard(label = "Old Only", isSpotlight = true))
        dao.insertReviewLog(sampleLog(1L, "Old Only", 1_700_000_000_000L))

        val futureDue = System.currentTimeMillis() + 900_000L
        val payload = BackupPayload(
            schemaVersion = 2,
            exportedAt = System.currentTimeMillis(),
            cards = listOf(
                sampleCard(id = 77L, label = "Imported Alpha", nextDue = futureDue, isSpotlight = true),
                sampleCard(id = 88L, label = "Imported Beta", nextDue = futureDue + 60_000L, isSpotlight = false)
            ),
            reviewLogs = listOf(
                sampleLog(cardId = 77L, label = "Imported Alpha", reviewedAt = 1_700_000_100_000L)
            )
        )

        val result = repository.importBackup(payload, ImportMode.REPLACE_ALL)
        assertEquals(2, result.addedCards)
        assertEquals(1, result.importedLogs)

        val cards = dao.getAllCardsOnce()
        assertEquals(listOf("Imported Alpha", "Imported Beta"), cards.map { it.label })
        assertEquals(1, cards.count { it.isSpotlight })

        val alphaId = cards.first { it.label == "Imported Alpha" }.id
        val logs = dao.getAllReviewLogsOnce()
        assertEquals(1, logs.size)
        assertEquals(alphaId, logs.single().cardId)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)
        assertTrue(shadowAlarmManager.scheduledAlarms.isNotEmpty())
    }

    @Test
    fun `merge overwrite matching keeps non-overlapping cards and overwrites matching labels`() = runBlocking {
        val dao = db.passwordCardDao()
        val now = System.currentTimeMillis()
        dao.insertCard(sampleCard(label = "Keep Me", totalChars = 12, hint = "Untouched", isSpotlight = true, nextDue = now + 500_000L))
        dao.insertCard(sampleCard(label = "Email", totalChars = 14, hint = "Old hint", stage = 2, nextDue = now + 700_000L))

        val payload = BackupPayload(
            schemaVersion = 2,
            exportedAt = now,
            cards = listOf(
                // Exact trimmed match with "Email" overwrites; different case "email" is distinct
                sampleCard(id = 50L, label = " Email ", totalChars = 22, hint = "New backup hint", stage = 6, nextDue = now + 800_000L),
                sampleCard(id = 51L, label = "email", totalChars = 18, hint = "Distinct case", stage = 3, nextDue = now + 900_000L)
            ),
            reviewLogs = listOf(
                sampleLog(cardId = 50L, label = " Email ", reviewedAt = now - 5_000L),
                sampleLog(cardId = 51L, label = "email", reviewedAt = now - 3_000L)
            )
        )

        val result = repository.importBackup(payload, ImportMode.MERGE_OVERWRITE_MATCHING)
        assertEquals(1, result.addedCards)
        assertEquals(1, result.replacedCards)
        assertEquals(0, result.skippedCards)
        assertEquals(2, result.importedLogs)

        val cards = dao.getAllCardsOnce()
        assertEquals(3, cards.size)
        assertEquals(1, cards.count { it.isSpotlight })
        assertEquals("Untouched", cards.first { it.label == "Keep Me" }.hint)

        val overwrittenEmail = cards.first { it.label == "Email" }
        assertEquals(22, overwrittenEmail.totalCharacters)
        assertEquals("New backup hint", overwrittenEmail.hint)
        assertEquals(6, overwrittenEmail.currentStageIndex)

        val distinctCase = cards.first { it.label == "email" }
        assertEquals("Distinct case", distinctCase.hint)
    }

    @Test
    fun `merge keep existing skips matching labels and leaves their schedules untouched`() = runBlocking {
        val dao = db.passwordCardDao()
        val now = System.currentTimeMillis()
        dao.insertCard(sampleCard(label = "Email", totalChars = 14, hint = "Local schedule", stage = 4, isSpotlight = true, nextDue = now + 600_000L))

        val payload = BackupPayload(
            schemaVersion = 2,
            exportedAt = now,
            cards = listOf(
                sampleCard(id = 10L, label = " Email ", totalChars = 30, hint = "Backup version", stage = 9, nextDue = now + 900_000L),
                sampleCard(id = 11L, label = "SSH Key", totalChars = 24, hint = "Backup added", stage = 2, nextDue = now + 700_000L)
            ),
            reviewLogs = listOf(
                sampleLog(cardId = 10L, label = " Email ", reviewedAt = now - 10_000L),
                sampleLog(cardId = 11L, label = "SSH Key", reviewedAt = now - 5_000L)
            )
        )

        val result = repository.importBackup(payload, ImportMode.MERGE_KEEP_EXISTING)
        assertEquals(1, result.addedCards)
        assertEquals(0, result.replacedCards)
        assertEquals(1, result.skippedCards)
        assertEquals(1, result.importedLogs) // Only log for newly added "SSH Key"

        val cards = dao.getAllCardsOnce()
        assertEquals(2, cards.size)
        val localEmail = cards.first { it.label == "Email" }
        assertEquals("Local schedule", localEmail.hint)
        assertEquals(4, localEmail.currentStageIndex)

        val logs = dao.getAllReviewLogsOnce()
        assertEquals(1, logs.size)
        assertEquals("SSH Key", logs.single().cardLabel)
    }

    @Test
    fun `v1 backup with duplicates migrates labels before merge conflict resolution`() = runBlocking {
        val dao = db.passwordCardDao()
        val now = System.currentTimeMillis()
        dao.insertCard(sampleCard(label = "Bank", hint = "Local Bank", isSpotlight = true, nextDue = now + 600_000L))

        val v1Json = """
            {
              "format": "${BackupCodec.FORMAT_ID}",
              "schemaVersion": 1,
              "exportedAt": $now,
              "cards": [
                {
                  "id": 1,
                  "label": "Bank",
                  "totalCharacters": 16,
                  "hint": "Backup Bank 1",
                  "nextReviewDue": ${now + 700_000L}
                },
                {
                  "id": 2,
                  "label": "Bank",
                  "totalCharacters": 20,
                  "hint": "Backup Bank 2",
                  "nextReviewDue": ${now + 800_000L}
                }
              ],
              "reviewLogs": []
            }
        """.trimIndent()

        val payload = (BackupCodec.decode(v1Json) as BackupParseResult.Success).payload
        val result = repository.importBackup(payload, ImportMode.MERGE_KEEP_EXISTING)
        assertEquals(1, result.addedCards) // "Bank (2)" added cleanly
        assertEquals(1, result.skippedCards) // "Bank" skipped to keep local

        val cards = dao.getAllCardsOnce()
        assertEquals(setOf("Bank", "Bank (2)"), cards.map { it.label }.toSet())
        assertEquals("Local Bank", cards.first { it.label == "Bank" }.hint)
        assertEquals("Backup Bank 2", cards.first { it.label == "Bank (2)" }.hint)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `rejected backup sets importErrorMessage in ViewModel and clears on dismiss`() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val vm = PasswordRecallViewModel(repository)
            vm.openBackupDialog()
            vm.prepareImportFromJson("""{"not": "passrecall"}""")

            val errorState = withTimeout(5_000L) {
                vm.uiState.first { it.importErrorMessage != null }
            }
            assertTrue(errorState.importErrorMessage!!.contains("PassRecall"))
            assertTrue(errorState.isBackupDialogOpen)

            vm.dismissImportError()
            val clearedState = withTimeout(5_000L) {
                vm.uiState.first { it.importErrorMessage == null }
            }
            assertNull(clearedState.importErrorMessage)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `steady state enforces unique trimmed labels in repository and database`() = runBlocking {
        val emailId = repository.addCard("Email", 16, "First")
        repository.addCard("SSH Key", 20, "Second")

        // Duplicate trimmed label on add fails cleanly
        var addFailed = false
        try {
            repository.addCard(" Email ", 18, "Dup")
        } catch (e: IllegalArgumentException) {
            addFailed = true
        }
        assertTrue("Adding duplicate trimmed label should fail", addFailed)

        // Updating own card keeping same label succeeds
        repository.updateCardDetails(emailId, "Email", 18, "Updated hint")
        assertEquals("Updated hint", db.passwordCardDao().getCardById(emailId)?.hint)

        // Updating own card to collide with another card's label fails cleanly
        var renameFailed = false
        try {
            repository.updateCardDetails(emailId, " SSH Key ", 18, "Conflict")
        } catch (e: IllegalArgumentException) {
            renameFailed = true
        }
        assertTrue("Renaming to another card's label should fail", renameFailed)

        // Direct DAO insert bypassing repository still fails at SQLite UNIQUE index level
        var dbConstraintThrown = false
        try {
            db.passwordCardDao().insertCard(sampleCard(label = "Email"))
        } catch (_: android.database.sqlite.SQLiteConstraintException) {
            dbConstraintThrown = true
        }
        assertTrue("SQLite UNIQUE index must block duplicate labels", dbConstraintThrown)
    }

    @Test
    fun `stageBackupFileForShare creates valid file exposable via FileProvider`() = runBlocking {
        val dao = db.passwordCardDao()
        dao.insertCard(sampleCard(label = "ShareTest"))

        val file = repository.stageBackupFileForShare()
        assertTrue(file.exists())
        assertTrue(file.name.endsWith(".passrecall.json"))
        val content = file.readText()
        assertTrue(content.contains("net.forkbox.passrecall.backup"))
        assertTrue(content.contains("ShareTest"))

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        assertNotNull(uri)
        assertEquals("content", uri.scheme)
    }
}
