package fr.moodtracker

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import fr.moodtracker.data.MoodDatabase
import fr.moodtracker.data.MoodRepository
import fr.moodtracker.data.SettingsRepository
import fr.moodtracker.reminder.Notifications
import fr.moodtracker.reminder.ReminderScheduler
import fr.moodtracker.widget.MoodWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

class MoodApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.createChannel(this)
        container.appScope.launch { ReminderScheduler.reschedule(this@MoodApp) }
    }
}

/** Manual dependency container, created once per process. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database = MoodDatabase.build(appContext)

    val settings = SettingsRepository(appContext)

    val moods = MoodRepository(database.moodDao()) { changedDay ->
        if (changedDay == LocalDate.now()) Notifications.cancelReminder(appContext)
        MoodWidget().updateAll(appContext)
    }
}

val Context.container: AppContainer
    get() = (applicationContext as MoodApp).container
