package net.forkbox.passrecall

import android.content.Context
import androidx.core.content.UnusedAppRestrictionsConstants
import androidx.test.core.app.ApplicationProvider
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.notification.HibernationHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HibernationHelperTest {

    private fun makeCard(
        intervalMinutes: Long,
        stageIndex: Int = 0
    ) = PasswordCard(
        label = "Test",
        totalCharacters = 12,
        currentStageIndex = stageIndex,
        currentIntervalMinutes = intervalMinutes,
        nextReviewDue = System.currentTimeMillis() + intervalMinutes * 60_000L
    )

    @Test
    fun `hasCardExceedingDay triggers strictly above 1440 minutes regardless of stage`() {
        assertFalse(HibernationHelper.hasCardExceedingDay(emptyList()))

        // Stage 6 exact 24 hours (1,440m) does NOT exceed 1 full day
        assertFalse(
            HibernationHelper.hasCardExceedingDay(
                listOf(makeCard(intervalMinutes = 1440L, stageIndex = 6))
            )
        )

        // Partial recall drift: 1.5 days (2,160m) mapped to Stage 6 STILL triggers
        assertTrue(
            HibernationHelper.hasCardExceedingDay(
                listOf(makeCard(intervalMinutes = 2160L, stageIndex = 6))
            )
        )

        // Stage 7 (3 days = 4,320m) triggers even alongside shorter cards
        assertTrue(
            HibernationHelper.hasCardExceedingDay(
                listOf(
                    makeCard(intervalMinutes = 2L, stageIndex = 0),
                    makeCard(intervalMinutes = 4320L, stageIndex = 7)
                )
            )
        )

        // Regressed card drops below 1 day -> automatically stops triggering
        assertFalse(
            HibernationHelper.hasCardExceedingDay(
                listOf(makeCard(intervalMinutes = 720L, stageIndex = 5))
            )
        )
    }

    @Test
    fun `isStatusRestricted only matches active restriction constants`() {
        assertTrue(HibernationHelper.isStatusRestricted(UnusedAppRestrictionsConstants.API_30))
        assertTrue(HibernationHelper.isStatusRestricted(UnusedAppRestrictionsConstants.API_30_BACKPORT))
        assertTrue(HibernationHelper.isStatusRestricted(UnusedAppRestrictionsConstants.API_31))

        assertFalse(HibernationHelper.isStatusRestricted(UnusedAppRestrictionsConstants.DISABLED))
        assertFalse(HibernationHelper.isStatusRestricted(UnusedAppRestrictionsConstants.FEATURE_NOT_AVAILABLE))
        assertFalse(HibernationHelper.isStatusRestricted(UnusedAppRestrictionsConstants.ERROR))
    }

    @Test
    fun `createManageRestrictionsIntent builds non-null intent cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = HibernationHelper.createManageRestrictionsIntent(context)
        assertNotNull(intent)
    }

    @Test
    fun `getUnusedToggleLabel matches expected Android OS version strings`() {
        org.junit.Assert.assertEquals(
            "Manage app if unused",
            HibernationHelper.getUnusedToggleLabel(34)
        )
        org.junit.Assert.assertEquals(
            "Pause app activity if unused",
            HibernationHelper.getUnusedToggleLabel(33)
        )
        org.junit.Assert.assertEquals(
            "Remove permissions and free up space",
            HibernationHelper.getUnusedToggleLabel(31)
        )
        org.junit.Assert.assertEquals(
            "Remove permissions if app isn't used",
            HibernationHelper.getUnusedToggleLabel(30)
        )
    }
}
