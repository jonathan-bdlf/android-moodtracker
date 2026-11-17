package fr.moodtracker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class Settings(
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val biometricLock: Boolean = false,
)

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.dataStore

    private object Keys {
        val ReminderEnabled = booleanPreferencesKey("reminder_enabled")
        val ReminderHour = intPreferencesKey("reminder_hour")
        val ReminderMinute = intPreferencesKey("reminder_minute")
        val BiometricLock = booleanPreferencesKey("biometric_lock")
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
}
