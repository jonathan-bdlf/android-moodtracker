package fr.moodtracker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.DayOfWeek

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** What happened the last time the daily reminder alarm fired (shown in Settings for diagnosis). */
enum class ReminderOutcome {
    SENT,
    SKIPPED_DAY_LOGGED,
    SKIPPED_NOTIFICATIONS_OFF;

    companion object {
        fun fromName(name: String?): ReminderOutcome? = entries.firstOrNull { it.name == name }
    }
}

data class Settings(
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val biometricLock: Boolean = false,
    val lastReminderAt: Long? = null,
    val lastReminderOutcome: ReminderOutcome? = null,
    /** First day of the calendar week chosen in Settings; null follows the app's language. */
    val weekStart: DayOfWeek? = null,
    /** Show sleep, steps and exercise from Health Connect on logged days. */
    val showHealth: Boolean = false,
)

/** Week starts the user can pick in Settings. */
val WeekStartChoices = listOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.dataStore

    private object Keys {
        val ReminderEnabled = booleanPreferencesKey("reminder_enabled")
        val ReminderHour = intPreferencesKey("reminder_hour")
        val ReminderMinute = intPreferencesKey("reminder_minute")
        val BiometricLock = booleanPreferencesKey("biometric_lock")
        val LastReminderAt = longPreferencesKey("last_reminder_at")
        val LastReminderOutcome = stringPreferencesKey("last_reminder_outcome")
        val WeekStart = stringPreferencesKey("week_start")
        val ShowHealth = booleanPreferencesKey("show_health")
    }

    val settings: Flow<Settings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val defaults = Settings()
            Settings(
                reminderEnabled = prefs[Keys.ReminderEnabled] ?: defaults.reminderEnabled,
                reminderHour = prefs[Keys.ReminderHour] ?: defaults.reminderHour,
                reminderMinute = prefs[Keys.ReminderMinute] ?: defaults.reminderMinute,
                biometricLock = prefs[Keys.BiometricLock] ?: defaults.biometricLock,
                lastReminderAt = prefs[Keys.LastReminderAt],
                lastReminderOutcome = ReminderOutcome.fromName(prefs[Keys.LastReminderOutcome]),
                weekStart = WeekStartChoices.firstOrNull { it.name == prefs[Keys.WeekStart] },
                showHealth = prefs[Keys.ShowHealth] ?: defaults.showHealth,
            )
        }

    suspend fun current(): Settings = settings.first()

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        store.edit { prefs ->
            prefs[Keys.ReminderEnabled] = enabled
            prefs[Keys.ReminderHour] = hour
            prefs[Keys.ReminderMinute] = minute
        }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        store.edit { it[Keys.BiometricLock] = enabled }
    }

    suspend fun setWeekStart(day: DayOfWeek) {
        require(day in WeekStartChoices) { "Unsupported week start: $day" }
        store.edit { it[Keys.WeekStart] = day.name }
    }

    suspend fun setShowHealth(show: Boolean) {
        store.edit { it[Keys.ShowHealth] = show }
    }

    suspend fun recordReminder(atMillis: Long, outcome: ReminderOutcome) {
        store.edit { prefs ->
            prefs[Keys.LastReminderAt] = atMillis
            prefs[Keys.LastReminderOutcome] = outcome.name
        }
    }
}
