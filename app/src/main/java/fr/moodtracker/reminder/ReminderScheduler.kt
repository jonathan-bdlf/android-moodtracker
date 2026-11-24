package fr.moodtracker.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.core.net.toUri
import fr.moodtracker.container
import fr.moodtracker.data.Settings
import java.time.Instant
import java.time.ZonedDateTime

/**
 * Schedules the daily reminder with AlarmManager. The alarm is re-armed each time it fires, at boot,
 * when the clock or time zone changes and when the exact-alarm permission changes.
 *
 * - Exact alarm (setExactAndAllowWhileIdle) when Android allows it: always before Android 12, granted
 *   by default on Android 12 and 13, and on Android 14+ once the user allows "Alarms & reminders".
 * - Otherwise a 10-minute window. A plain inexact alarm would let Android delay it by up to an hour.
 */
object ReminderScheduler {
    private const val REQUEST_CODE = 1001
    private const val FALLBACK_WINDOW_MS = 10 * 60 * 1000L

    fun schedule(context: Context, settings: Settings) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pendingIntent)
        if (!settings.reminderEnabled) return
        val trigger = nextTrigger(settings.reminderHour, settings.reminderMinute)
        if (canScheduleExact(context)) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pendingIntent)
        } else {
            alarmManager.setWindow(AlarmManager.RTC_WAKEUP, trigger, FALLBACK_WINDOW_MS, pendingIntent)
        }
    }

    suspend fun reschedule(context: Context) {
        schedule(context, context.container.settings.current())
    }

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /** Opens the system screen where the user allows exact alarms for this app (Android 12+). */
    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val intent = Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun nextTrigger(hour: Int, minute: Int, now: ZonedDateTime = ZonedDateTime.now()): Long {
        var trigger = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!trigger.isAfter(now)) trigger = trigger.plusDays(1)
        return trigger.toInstant().toEpochMilli()
    }

    /** Whether the next reminder is later today (otherwise it is tomorrow). */
    fun nextReminderIsToday(hour: Int, minute: Int, now: ZonedDateTime = ZonedDateTime.now()): Boolean =
        Instant.ofEpochMilli(nextTrigger(hour, minute, now)).atZone(now.zone).toLocalDate() == now.toLocalDate()
}
