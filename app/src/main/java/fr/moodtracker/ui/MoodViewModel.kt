package fr.moodtracker.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.moodtracker.container
import fr.moodtracker.data.BackupCodec
import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import fr.moodtracker.data.Settings
import androidx.glance.appwidget.updateAll
import fr.moodtracker.reminder.ReminderScheduler
import fr.moodtracker.widget.MoodWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class MoodViewModel(application: Application) : AndroidViewModel(application) {
    private val container = application.container

    /** All entries keyed by epoch day; null until the database has answered once. */
    val entries: StateFlow<Map<Long, MoodEntry>?> = container.moods.entries
        .map { list -> list.associateBy { it.epochDay } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<Settings> = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())

    private val messageChannel = Channel<String>(Channel.BUFFERED)

    /** One-off messages shown in a snackbar. */
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    fun save(date: LocalDate, mood: Mood, note: String) {
        viewModelScope.launch {
            container.moods.save(date, mood, note)
            messageChannel.send("Journée enregistrée")
        }
    }

    fun delete(date: LocalDate) {
        viewModelScope.launch {
            container.moods.delete(date)
            messageChannel.send("Entrée effacée")
        }
    }

    fun setReminderEnabled(enabled: Boolean) = updateReminder { it.copy(reminderEnabled = enabled) }

    fun setReminderTime(hour: Int, minute: Int) =
        updateReminder { it.copy(reminderHour = hour, reminderMinute = minute) }

    private fun updateReminder(transform: (Settings) -> Settings) {
        viewModelScope.launch {
            val updated = transform(container.settings.current())
            container.settings.setReminder(updated.reminderEnabled, updated.reminderHour, updated.reminderMinute)
            ReminderScheduler.schedule(getApplication(), updated)
        }
    }

    fun disableBiometricLock() {
        viewModelScope.launch {
            container.settings.setBiometricLock(false)
            MoodWidget().updateAll(getApplication()) // the widget may show today's mood again
        }
    }

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                val json = BackupCodec.encode(container.moods.getAll())
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    // "wt" truncates: with plain "w" some providers keep the old tail of an overwritten
                    // file, which would leave invalid JSON. Fall back to "w" where "wt" is unsupported.
                    val stream = runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
                        ?: resolver.openOutputStream(uri, "w")
                        ?: error("Impossible d'ouvrir le fichier.")
                    stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
            }
            messageChannel.send(
                result.fold(
                    onSuccess = { "Sauvegarde exportée" },
                    onFailure = { "Échec de l'export : ${it.message}" },
                ),
            )
        }
    }

    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                val text = withContext(Dispatchers.IO) {
                    val stream = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: error("Impossible d'ouvrir le fichier.")
                    stream.use(BackupCodec::readText)
                }
                val restored = BackupCodec.decode(text)
                container.moods.import(restored)
                restored.size
            }
            messageChannel.send(
                result.fold(
                    onSuccess = { count -> if (count == 1) "1 jour restauré" else "$count jours restaurés" },
                    onFailure = { "Échec de la restauration : ${it.message}" },
                ),
            )
        }
    }
}
