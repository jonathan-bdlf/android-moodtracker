package fr.moodtracker.ui

import android.app.Application
import android.content.res.Resources
import android.net.Uri
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.moodtracker.R
import fr.moodtracker.container
import fr.moodtracker.data.BackupCodec
import fr.moodtracker.data.BackupFormatException
import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import fr.moodtracker.data.Settings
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
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Text resolved by the screen with its own Resources, so it always uses the language currently
 * shown (the per-app language can change while the ViewModel lives on).
 */
typealias UiText = (Resources) -> String

class MoodViewModel(application: Application) : AndroidViewModel(application) {
    private val container = application.container

    /** All entries keyed by epoch day; null until the database has answered once. */
    val entries: StateFlow<Map<Long, MoodEntry>?> = container.moods.entries
        .map { list -> list.associateBy { it.epochDay } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<Settings> = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())

    private val messageChannel = Channel<UiText>(Channel.BUFFERED)

    /** One-off messages shown in a snackbar. */
    val messages: Flow<UiText> = messageChannel.receiveAsFlow()

    fun save(date: LocalDate, mood: Mood, note: String) {
        viewModelScope.launch {
            container.moods.save(date, mood, note)
            messageChannel.send { it.getString(R.string.msg_saved) }
        }
    }

    fun delete(date: LocalDate) {
        viewModelScope.launch {
            container.moods.delete(date)
            messageChannel.send { it.getString(R.string.msg_deleted) }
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

    fun setWeekStart(day: DayOfWeek) {
        viewModelScope.launch { container.settings.setWeekStart(day) }
    }

    fun setShowHealth(show: Boolean) {
        viewModelScope.launch { container.settings.setShowHealth(show) }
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
                        ?: throw CannotOpenFileException()
                    stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
            }
            messageChannel.send(
                result.fold(
                    onSuccess = { { res -> res.getString(R.string.msg_exported) } },
                    onFailure = { error -> { res -> res.getString(R.string.msg_export_failed, errorText(res, error)) } },
                ),
            )
        }
    }

    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                val text = withContext(Dispatchers.IO) {
                    val stream = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: throw CannotOpenFileException()
                    stream.use(BackupCodec::readText)
                }
                val restored = BackupCodec.decode(text)
                container.moods.import(restored)
                restored.size
            }
            messageChannel.send(
                result.fold(
                    onSuccess = { count -> { res -> res.getQuantityString(R.plurals.msg_restored, count, count) } },
                    onFailure = { error -> { res -> res.getString(R.string.msg_restore_failed, errorText(res, error)) } },
                ),
            )
        }
    }

    private class CannotOpenFileException : Exception()

    private fun errorText(res: Resources, error: Throwable): String = when (error) {
        is BackupFormatException -> backupErrorText(res, error)
        is CannotOpenFileException -> res.getString(R.string.error_open_file)
        else -> error.localizedMessage ?: error.javaClass.simpleName
    }
}

/** Translated message for a refused backup file. */
fun backupErrorText(res: Resources, error: BackupFormatException): String = when (error.reason) {
    BackupFormatException.Reason.NOT_JSON -> res.getString(R.string.backup_error_not_json)
    BackupFormatException.Reason.NOT_A_BACKUP -> res.getString(R.string.backup_error_not_backup)
    BackupFormatException.Reason.NEWER_VERSION -> res.getString(R.string.backup_error_newer_version)
    BackupFormatException.Reason.NO_ENTRIES -> res.getString(R.string.backup_error_no_entries)
    BackupFormatException.Reason.TOO_MANY_ENTRIES -> res.getString(R.string.backup_error_too_many)
    BackupFormatException.Reason.BAD_ENTRY -> res.getString(R.string.backup_error_bad_entry, error.detail)
    BackupFormatException.Reason.BAD_MOOD -> res.getString(R.string.backup_error_bad_mood, error.detail)
    BackupFormatException.Reason.BAD_DATE -> res.getString(R.string.backup_error_bad_date, error.detail)
    BackupFormatException.Reason.DATE_OUT_OF_RANGE -> res.getString(R.string.backup_error_date_range, error.detail)
    BackupFormatException.Reason.NOTE_TOO_LONG -> res.getString(R.string.backup_error_note_too_long, error.detail)
    BackupFormatException.Reason.FILE_TOO_LARGE -> res.getString(R.string.backup_error_too_large)
}
