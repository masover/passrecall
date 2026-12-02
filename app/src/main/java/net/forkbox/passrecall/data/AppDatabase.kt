package net.forkbox.passrecall.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.model.ReviewLog

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PasswordCard::class, ReviewLog::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun passwordCardDao(): PasswordCardDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS review_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        cardId INTEGER NOT NULL,
                        cardLabel TEXT NOT NULL,
                        recalledChars INTEGER NOT NULL,
                        totalChars INTEGER NOT NULL,
                        deltaChars INTEGER NOT NULL,
                        outcomeName TEXT NOT NULL,
                        reviewedAt INTEGER NOT NULL,
                        previousStageIndex INTEGER NOT NULL,
                        newStageIndex INTEGER NOT NULL,
                        scheduledNextDue INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE password_cards ADD COLUMN consecutiveFullRecalls INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE password_cards ADD COLUMN isLengthDropped INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val existingRows = mutableListOf<Pair<Long, String>>()
                db.query("SELECT id, label FROM password_cards ORDER BY id ASC").use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow("id")
                    val labelCol = cursor.getColumnIndexOrThrow("label")
                    while (cursor.moveToNext()) {
                        existingRows.add(cursor.getLong(idCol) to cursor.getString(labelCol))
                    }
                }

                val seenLabels = HashSet<String>()
                for ((id, rawLabel) in existingRows) {
                    val uniqueLabel = LabelDeduplicator.nextUniqueLabel(rawLabel, seenLabels)

                    if (uniqueLabel != rawLabel) {
                        db.execSQL(
                            "UPDATE password_cards SET label = ? WHERE id = ?",
                            arrayOf<Any>(uniqueLabel, id)
                        )
                        db.execSQL(
                            "UPDATE review_logs SET cardLabel = ? WHERE cardId = ?",
                            arrayOf<Any>(uniqueLabel, id)
                        )
                    }
                }

                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_password_cards_label ON password_cards (label)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "passrecall.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
