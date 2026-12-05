package net.forkbox.passrecall

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import net.forkbox.passrecall.ui.components.OnboardingDialog
import net.forkbox.passrecall.ui.theme.MyApplicationTheme
import net.forkbox.passrecall.ui.theme.PassRecallColors
import net.forkbox.passrecall.ui.theme.PassRecallTheme
import net.forkbox.passrecall.ui.viewmodel.PasswordRecallViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HighContrastModeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: PasswordRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("passrecall_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = PasswordRepository(db.passwordCardDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `repository and viewmodel persist high-contrast preference across instances`() = runBlocking {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        try {
            val viewModel = PasswordRecallViewModel(repository)
            assertFalse(viewModel.uiState.value.isHighContrast)

            viewModel.setHighContrast(true)
            val enabledState = withTimeout(5_000L) {
                viewModel.uiState.first { it.isHighContrast }
            }
            assertTrue(enabledState.isHighContrast)
            assertTrue(repository.isHighContrastEnabled())

            val recreatedViewModel = PasswordRecallViewModel(repository)
            assertTrue(recreatedViewModel.uiState.value.isHighContrast)

            recreatedViewModel.toggleHighContrast()
            val disabledState = withTimeout(5_000L) {
                recreatedViewModel.uiState.first { !it.isHighContrast }
            }
            assertFalse(disabledState.isHighContrast)
            assertFalse(repository.isHighContrastEnabled())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `theme resolves crisp light and dark high-contrast palettes following device dark mode`() {
        var lightPalette: PassRecallColors? = null
        var darkPalette: PassRecallColors? = null
        var standardPalette: PassRecallColors? = null

        composeTestRule.setContent {
            MyApplicationTheme(highContrast = false, darkTheme = true) {
                standardPalette = PassRecallTheme.colors
            }
            MyApplicationTheme(highContrast = true, darkTheme = false) {
                lightPalette = PassRecallTheme.colors
            }
            MyApplicationTheme(highContrast = true, darkTheme = true) {
                darkPalette = PassRecallTheme.colors
            }
        }
        composeTestRule.waitForIdle()

        assertNotNull(standardPalette)
        assertFalse(standardPalette!!.isHighContrast)
        assertEquals(Color(0xFFFFFFFF), standardPalette!!.contrastToggleContent)
        assertEquals(Color(0xFFE6ECF5), standardPalette!!.contrastToggleBorder)
        assertEquals(Color(0xFF0B1018), standardPalette!!.contrastToggleContainer)

        assertNotNull(lightPalette)
        assertTrue(lightPalette!!.isHighContrast)
        assertTrue(lightPalette!!.isLightAppearance)
        assertEquals(Color(0xFFFFFFFF), lightPalette!!.obsidianBg)
        assertEquals(Color(0xFFFFFFFF), lightPalette!!.slateSurface)
        assertEquals(Color(0xFF000000), lightPalette!!.textPrimary)
        assertEquals(Color(0xFF000000), lightPalette!!.borderOutline)

        assertNotNull(darkPalette)
        assertTrue(darkPalette!!.isHighContrast)
        assertFalse(darkPalette!!.isLightAppearance)
        assertEquals(Color(0xFF000000), darkPalette!!.obsidianBg)
        assertEquals(Color(0xFF000000), darkPalette!!.slateSurface)
        assertEquals(Color(0xFFFFFFFF), darkPalette!!.textPrimary)
    }

    @Test
    fun `welcome screen shows High-Contrast Mode toggle and invokes callback`() {
        val observedToggles = mutableListOf<Boolean>()

        composeTestRule.setContent {
            MyApplicationTheme(highContrast = false, darkTheme = false) {
                OnboardingDialog(
                    onGetStarted = {},
                    onDismiss = {},
                    isHighContrast = false,
                    onToggleHighContrast = { observedToggles.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("High-Contrast Mode").assertIsDisplayed()
        composeTestRule.onNodeWithText("Follows device light/dark mode").assertIsDisplayed()
        composeTestRule.onNodeWithText("e-paper friendly", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("onboarding_high_contrast_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_high_contrast_switch").assertIsOff()

        composeTestRule.onNodeWithTag("onboarding_high_contrast_switch").performClick()
        assertEquals(listOf(true), observedToggles)
    }

    @Test
    fun `top bar toggle switches High-Contrast Mode in PassRecallApp`() {
        repository.setCompletedOnboarding(true)
        val viewModel = PasswordRecallViewModel(repository)
        var activeColors: PassRecallColors? = null

        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            MyApplicationTheme(highContrast = uiState.isHighContrast, darkTheme = false) {
                activeColors = PassRecallTheme.colors
                PassRecallApp(viewModel = viewModel, uiState = uiState)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("top_bar_contrast_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("top_bar_contrast_toggle").assertIsOff()
        assertFalse(activeColors!!.isHighContrast)

        composeTestRule.onNodeWithTag("top_bar_contrast_toggle").performClick()
        assertTrue(repository.isHighContrastEnabled())
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.mainClock.advanceTimeBy(50L)
            viewModel.uiState.value.isHighContrast && activeColors?.isHighContrast == true
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("top_bar_contrast_toggle").assertIsOn()
        assertTrue(viewModel.uiState.value.isHighContrast)
        assertTrue(activeColors!!.isHighContrast)
        assertTrue(activeColors!!.isLightAppearance)
    }
}
