package net.forkbox.passrecall

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import net.forkbox.passrecall.data.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseMigrationTest {

    @Test
    fun `migration 3 to 4 renames duplicate labels updates logs and enforces unique index`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_3_4.db"
        context.deleteDatabase(dbName)

        // Create a real v3 SQLite database with duplicate labels and an existing "Bank (2)" collision
        val helper = object : SQLiteOpenHelper(context, dbName, null, 3) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `password_cards` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `label` TEXT NOT NULL,
                        `totalCharacters` INTEGER NOT NULL,
                        `hint` TEXT NOT NULL,
                        `lastRecalledChars` INTEGER NOT NULL,
                        `currentStageIndex` INTEGER NOT NULL,
                        `currentIntervalMinutes` INTEGER NOT NULL,
                        `notificationState` TEXT NOT NULL,
                        `lastReviewedAt` INTEGER,
                        `nextReviewDue` INTEGER NOT NULL,
                        `isSpotlight` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `consecutiveFullRecalls` INTEGER NOT NULL,
                        `isLengthDropped` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `review_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `cardId` INTEGER NOT NULL,
                        `cardLabel` TEXT NOT NULL,
                        `recalledChars` INTEGER NOT NULL,
                        `totalChars` INTEGER NOT NULL,
                        `deltaChars` INTEGER NOT NULL,
                        `outcomeName` TEXT NOT NULL,
                        `reviewedAt` INTEGER NOT NULL,
                        `previousStageIndex` INTEGER NOT NULL,
                        `newStageIndex` INTEGER NOT NULL,
                        `scheduledNextDue` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val rawDb = helper.writableDatabase
        rawDb.execSQL("INSERT INTO password_cards VALUES (1, 'Bank', 16, '', 0, 0, 2, 'SCHEDULED', NULL, 1000, 1, 100, 0, 0)")
        rawDb.execSQL("INSERT INTO password_cards VALUES (2, 'Bank (2)', 16, '', 0, 0, 2, 'SCHEDULED', NULL, 2000, 0, 100, 0, 0)")
        rawDb.execSQL("INSERT INTO password_cards VALUES (3, ' Bank ', 18, '', 0, 0, 2, 'SCHEDULED', NULL, 3000, 0, 100, 0, 0)")
        rawDb.execSQL("INSERT INTO password_cards VALUES (4, 'Bank', 20, '', 0, 0, 2, 'SCHEDULED', NULL, 4000, 0, 100, 0, 0)")
        rawDb.execSQL("INSERT INTO review_logs VALUES (1, 3, ' Bank ', 10, 18, 10, 'IMPROVED_PARTIAL', 500, 0, 1, 3000)")
        rawDb.execSQL("INSERT INTO review_logs VALUES (2, 4, 'Bank', 10, 20, 10, 'IMPROVED_PARTIAL', 600, 0, 1, 4000)")
        rawDb.close()
        helper.close()

        // Open via Room v4 with MIGRATION_3_4 (this also validates exact Room schema & index name!)
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4
            )
            .allowMainThreadQueries()
            .build()

        try {
            val dao = migratedDb.passwordCardDao()
            val cards = dao.getAllCardsOnce().sortedBy { it.id }
            assertEquals(listOf("Bank", "Bank (2)", "Bank (3)", "Bank (4)"), cards.map { it.label })

            val logs = dao.getAllReviewLogsOnce().sortedBy { it.id }
            assertEquals("Bank (3)", logs[0].cardLabel)
            assertEquals("Bank (4)", logs[1].cardLabel)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
