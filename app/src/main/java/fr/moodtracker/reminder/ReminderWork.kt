package fr.moodtracker.reminder

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.core.net.toUri
import fr.moodtracker.container
import fr.moodtracker.data.ReminderOutcome
import java.time.ZonedDateTime

/** The job done when the daily alarm fires. */
object ReminderWork {
    /**
     * Posts the reminder if today is not logged yet, re-arms tomorrow's alarm and records the outcome.
     * The notification comes first: it is the part that must not be lost if the process stops early.
     */
    suspend fun fire(context: Context, now: ZonedDateTime = ZonedDateTime.now()): ReminderOutcome {
        val container = context.container
        val outcome = when {
            container.moods.get(now.toLocalDate()) != null -> ReminderOutcome.SKIPPED_DAY_LOGGED
            !Notifications.areEnabled(context) -> ReminderOutcome.SKIPPED_NOTIFICATIONS_OFF
            else -> {
                Notifications.showReminder(context)
                ReminderOutcome.SENT
            }
        }
        ReminderScheduler.reschedule(context)
        container.settings.recordReminder(now.toInstant().toEpochMilli(), outcome)
        return outcome
    }
}

/**
 * Battery restrictions. Phones such as Samsung (One UI) in the default "Optimized" battery mode may freeze
 * or stop an app in the background, which can swallow the reminder; "Unrestricted" exempts the app.
 */
object BatteryRestrictions {
    fun isUnrestricted(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    /** App info screen, where One UI and stock Android show the app's Battery setting. */
    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
