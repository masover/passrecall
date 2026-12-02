package net.forkbox.passrecall.notification

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.PackageManagerCompat
import androidx.core.content.UnusedAppRestrictionsConstants
import net.forkbox.passrecall.model.PasswordCard

/**
 * Queries Android's App Hibernation ("Pause app activity if unused") state and builds
 * the settings intent to exempt PassRecall when intervals exceed 1 full day.
 */
object HibernationHelper {

    const val INTERVAL_THRESHOLD_MINUTES = 1440L // 24 hours

    /**
     * Triggers when ANY active card has an interval strictly greater than 1 full day (> 1,440m),
     * evaluated by interval duration rather than stage index so partial-recall drifts (e.g. 1.5 days)
     * still qualify and regressions <= 1 day clear the state automatically.
     */
    fun hasCardExceedingDay(cards: List<PasswordCard>): Boolean {
        return cards.any { it.currentIntervalMinutes > INTERVAL_THRESHOLD_MINUTES }
    }

    fun isStatusRestricted(status: Int): Boolean {
        return status == UnusedAppRestrictionsConstants.API_30 ||
            status == UnusedAppRestrictionsConstants.API_30_BACKPORT ||
            status == UnusedAppRestrictionsConstants.API_31
    }

    fun checkHibernationRestricted(context: Context, onResult: (Boolean) -> Unit) {
        try {
            val future = PackageManagerCompat.getUnusedAppRestrictionsStatus(context)
            future.addListener(
                {
                    val restricted = try {
                        isStatusRestricted(future.get())
                    } catch (_: Exception) {
                        false
                    }
                    onResult(restricted)
                },
                ContextCompat.getMainExecutor(context)
            )
        } catch (_: Exception) {
            onResult(false)
        }
    }

    /**
     * Must be launched with ActivityResultContracts.StartActivityForResult / startActivityForResult
     * per AndroidX IntentCompat.createManageUnusedAppRestrictionsIntent requirements.
     */
    fun createManageRestrictionsIntent(context: Context): Intent {
        return try {
            IntentCompat.createManageUnusedAppRestrictionsIntent(context, context.packageName)
        } catch (_: Exception) {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
    }

    /**
     * Returns the OS-version-appropriate label for the unused-app toggle in App Info.
     */
    fun getUnusedToggleLabel(sdkInt: Int = Build.VERSION.SDK_INT): String = when {
        sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> "Manage app if unused"
        sdkInt == Build.VERSION_CODES.TIRAMISU -> "Pause app activity if unused"
        sdkInt >= Build.VERSION_CODES.S -> "Remove permissions and free up space"
        else -> "Remove permissions if app isn't used"
    }
}
