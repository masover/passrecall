package net.forkbox.passrecall

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Reference example only — NOT wired up or run by the test suite.
 *
 * Kept as a template for Android-context Robolectric tests. To activate:
 * 1. Rename this file and class to match the component under test.
 * 2. Remove `@Ignore` below and the `Example*Test*` exclusion in `app/build.gradle.kts` (`testOptions.unitTests.all`).
 */
@Ignore("Example template only — not wired into the active test suite")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PassRecall", appName)
    }
}
