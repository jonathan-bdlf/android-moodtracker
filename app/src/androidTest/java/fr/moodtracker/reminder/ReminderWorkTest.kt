package fr.moodtracker.reminder

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.moodtracker.container
import fr.moodtracker.data.Mood
import fr.moodtracker.data.ReminderOutcome
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * The daily reminder job on a real device. Uses the app's own database and settings:
 * run on an emulator, never on a phone with real data.
 */
@RunWith(AndroidJUnit4::class)
class ReminderWorkTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val container get() = context.container
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val today = LocalDate.now()

    @Before
    fun setUp() = runBlocking {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        container.moods.delete(today)
        notificationManager.cancelAll()
        // Sentinel, so each test sees the outcome it produced itself.
        container.settings.recordReminder(0L, ReminderOutcome.SKIPPED_NOTIFICATIONS_OFF)
    }

    @After
    fun tearDown() = runBlocking {
        container.moods.delete(today)
        notificationManager.cancelAll()
    }

    private fun reminderShown(timeoutMs: Long = 3_000): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (notificationManager.activeNotifications.any { it.id == 1 }) return true
            Thread.sleep(50)
        }
        return false
    }

    @Test
    fun anEmptyDayGetsTheReminderAndTheOutcomeIsRecorded() = runBlocking {
        assertEquals(ReminderOutcome.SENT, ReminderWork.fire(context))
        assertTrue(reminderShown())
        val settings = container.settings.current()
        assertEquals(ReminderOutcome.SENT, settings.lastReminderOutcome)
        assertTrue((settings.lastReminderAt ?: 0L) > 0L)
    }

    @Test
    fun aLoggedDayIsSkipped() = runBlocking {
        container.moods.save(today, Mood.GOOD, "")
        assertEquals(ReminderOutcome.SKIPPED_DAY_LOGGED, ReminderWork.fire(context))
        assertFalse(reminderShown(timeoutMs = 1_000))
        assertEquals(ReminderOutcome.SKIPPED_DAY_LOGGED, container.settings.current().lastReminderOutcome)
    }

    /**
     * Regression test for the reminder lost on One UI: the whole job must be done when onReceive returns,
     * because the system may freeze or stop a background-started process right after that point.
     */
    @Test
    fun theAlarmReceiverFinishesTheJobBeforeReturning() {
        ReminderReceiver().onReceive(context, Intent(context, ReminderReceiver::class.java))
        // No waiting: the outcome is recorded after the notification, so it proves both already happened.
        val settings = runBlocking { container.settings.current() }
        assertEquals(ReminderOutcome.SENT, settings.lastReminderOutcome)
        assertTrue((settings.lastReminderAt ?: 0L) > 0L)
        assertTrue(reminderShown())
    }
}
