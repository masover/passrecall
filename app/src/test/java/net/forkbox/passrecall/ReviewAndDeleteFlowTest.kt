package net.forkbox.passrecall

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import net.forkbox.passrecall.data.PasswordRepository
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.ui.components.AddEditCardDialog
import net.forkbox.passrecall.ui.components.ReviewDialog
import net.forkbox.passrecall.ui.components.SecondaryCardsSection
import net.forkbox.passrecall.ui.theme.MyApplicationTheme
import net.forkbox.passrecall.ui.viewmodel.PasswordRecallViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReviewAndDeleteFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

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
        id: Long = 10L,
        label: String = "Primary Email",
        totalChars: Int = 16,
        lastRecalled: Int = 0,
        nextDue: Long = System.currentTimeMillis() + 300_000L,
        isLengthDropped: Boolean = false
    ) = PasswordCard(
        id = id,
        label = label,
        totalCharacters = totalChars,
        hint = "4 words",
        lastRecalledChars = lastRecalled,
        currentStageIndex = if (isLengthDropped) 10 else 0,
        currentIntervalMinutes = if (isLengthDropped) 43200L else 2L,
        notificationState = PasswordCard.STATE_SCHEDULED,
        lastReviewedAt = System.currentTimeMillis() - 60_000L,
        nextReviewDue = nextDue,
        isSpotlight = false,
        createdAt = System.currentTimeMillis() - 120_000L,
        consecutiveFullRecalls = if (isLengthDropped) 10 else 0,
        isLengthDropped = isLengthDropped
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `viewmodel delete confirmation guards deletion until confirmed`() = runBlocking {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        try {
            val insertedId = repository.addCard("Vault Key", 20, "diceware")
            val inserted = repository.getCardById(insertedId)!!
            val viewModel = PasswordRecallViewModel(repository)

            viewModel.openEditCard(inserted)
            viewModel.requestDeleteCard(inserted)

            val pendingState = withTimeout(5_000L) {
                viewModel.uiState.first { it.cardPendingDelete?.id == inserted.id }
            }
            assertEquals(inserted.id, pendingState.cardPendingDelete?.id)
            assertEquals(1, db.passwordCardDao().getAllCardsOnce().size)

            // Canceling keeps the card intact
            viewModel.dismissDeleteDialog()
            val dismissedState = withTimeout(5_000L) {
                viewModel.uiState.first { it.cardPendingDelete == null }
            }
            assertNull(dismissedState.cardPendingDelete)
            assertEquals(1, db.passwordCardDao().getAllCardsOnce().size)

            // Confirming removes the card and closes the edit sheet
            viewModel.requestDeleteCard(inserted)
            viewModel.confirmDeleteCard()
            val deletedState = withTimeout(5_000L) {
                viewModel.uiState.first { it.allCards.isEmpty() && it.cardPendingDelete == null }
            }
            assertFalse(deletedState.isAddEditOpen)
            assertNull(deletedState.cardToEdit)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `upcoming row opens edit on tap and keeps muted review early button without inline delete`() {
        val card = sampleCard(id = 42L, label = "SSH Key")
        var editClicks = 0
        var reviewClicks = 0

        composeTestRule.setContent {
            MyApplicationTheme {
                SecondaryCardsSection(
                    cards = listOf(card),
                    onReviewCard = { reviewClicks++ },
                    onEditCard = { editClicks++ },
                    onDeleteCard = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("delete_card_42").assertDoesNotExist()
        composeTestRule.onNodeWithTag("edit_card_42").assertDoesNotExist()

        composeTestRule.onNodeWithTag("secondary_card_42").performClick()
        assertEquals(1, editClicks)

        composeTestRule.onNodeWithTag("review_early_42").performClick()
        assertEquals(1, reviewClicks)
    }

    @Test
    fun `edit sheet exposes Review Early and Delete Target actions`() {
        val card = sampleCard(id = 7L, label = "Laptop Disk")
        var reviewed = false
        var deleteRequested = false

        composeTestRule.setContent {
            MyApplicationTheme {
                AddEditCardDialog(
                    cardToEdit = card,
                    onSave = { _, _, _, _ -> },
                    onDismiss = {},
                    onReviewEarly = { reviewed = true },
                    onDelete = { deleteRequested = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Review Early").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete Target").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("edit_sheet_review_early_button").performScrollTo().performClick()
        assertTrue(reviewed)

        composeTestRule.onNodeWithTag("edit_sheet_delete_button").performScrollTo().performClick()
        assertTrue(deleteRequested)
    }

    @Test
    fun `standard review shows persistent question neutral zero state and live early-to-due transition`() {
        val card = sampleCard(
            id = 99L,
            label = "Router Admin",
            lastRecalled = 0,
            nextDue = System.currentTimeMillis() + 1_200L
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                ReviewDialog(
                    card = card,
                    onConfirmReview = {},
                    onSnooze = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("EARLY REVIEW").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("early_review_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("How many characters do you remember?").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Try to remember this password, then drag the slider below.").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("No characters recalled yet").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Confirm 0 Characters").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Stable Chunk (0 delta)").assertDoesNotExist()

        // Wait past nextReviewDue and verify the open sheet switches dynamically to normal Due Now state
        Thread.sleep(1_600L)
        composeTestRule.mainClock.advanceTimeBy(1_600L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("REVIEW · DUE NOW").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("early_review_banner").assertDoesNotExist()
        composeTestRule.onNodeWithTag("due_now_banner").assertDoesNotExist()
    }

    @Test
    fun `mastered review leads with question prompt and omits zero-knowledge mode text`() {
        val card = sampleCard(
            id = 55L,
            label = "Vault Master",
            lastRecalled = 16,
            isLengthDropped = true
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                ReviewDialog(
                    card = card,
                    onConfirmReview = {},
                    onConfirmMasteredReview = { _, _ -> },
                    onSnooze = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Do you still remember this password?").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("I Remembered (Pass)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Steady-State Recall").assertDoesNotExist()
    }
}
