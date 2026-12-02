package net.forkbox.passrecall

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Reference example only — NOT active.
 *
 * Instrumented tests (`androidTest`) require a physical Android device or emulator with ADB.
 * To activate:
 * 1. Rename this file and class to match the feature under test.
 * 2. Remove `@Ignore` below, then run `gradle :app:connectedDebugAndroidTest` on a device/emulator.
 */
@Ignore("Example template only — not wired into active test runs")
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
  @Test
  fun useAppContext() {
    // Context of the app under test.
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)
  }
}
