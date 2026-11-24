package fr.moodtracker.reminder

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Longest time spent in a receiver. The work takes well under a second; the cap keeps the receiver far
 * below the system's broadcast time limit even if the database is slow to open.
 */
private const val RECEIVER_BUDGET_MS = 8_000L

/**
 * Fired by the daily alarm. The job runs to completion before onReceive returns, while the system still
 * treats the process as handling a broadcast. Handing it to a background coroutine (goAsync) left a gap
 * after onReceive returned in which an aggressive battery manager could freeze or stop a process started
 * just for this alarm, so the notification was never posted (observed on One UI 9, battery "Optimized").
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(RECEIVER_BUDGET_MS) { ReminderWork.fire(context) }
        }
    }
}

/** Alarms are cleared on reboot, and a clock change shifts them: re-arm in both cases. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(RECEIVER_BUDGET_MS) { ReminderScheduler.reschedule(context) }
        }
    }

    private companion object {
        // The exact-alarm action only exists on Android 12+; on older versions it is simply never sent.
        @SuppressLint("InlinedApi")
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}
