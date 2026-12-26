package fr.moodtracker.reminder

import android.content.Context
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
