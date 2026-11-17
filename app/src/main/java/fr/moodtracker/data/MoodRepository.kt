package fr.moodtracker.data

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Single entry point for mood data. [onChanged] runs after every write (refreshes the widget,
 * clears the reminder); it receives the day that changed, or null for bulk imports.
 */
class MoodRepository(
    private val dao: MoodDao,
    private val onChanged: suspend (LocalDate?) -> Unit,
) {
    val entries: Flow<List<MoodEntry>> = dao.observeAll()

    fun observe(date: LocalDate): Flow<MoodEntry?> = dao.observe(date.toEpochDay())

    suspend fun get(date: LocalDate): MoodEntry? = dao.get(date.toEpochDay())

    suspend fun getAll(): List<MoodEntry> = dao.getAll()

    suspend fun save(date: LocalDate, mood: Mood, note: String) {
        val cleanNote = note.trim().take(MAX_NOTE_LENGTH)
        dao.upsert(MoodEntry(date.toEpochDay(), mood.level, cleanNote, System.currentTimeMillis()))
        notifyChanged(date)
    }

    /** Sets the mood of [date] and keeps any note already written (used by the widget). */
    suspend fun setMood(date: LocalDate, mood: Mood) {
        save(date, mood, dao.get(date.toEpochDay())?.note.orEmpty())
    }

    suspend fun delete(date: LocalDate) {
        dao.delete(date.toEpochDay())
        notifyChanged(date)
    }

    /** Adds or replaces the given days; days not in [entries] are left untouched. */
    suspend fun import(entries: List<MoodEntry>) {
        dao.upsertAll(entries)
        notifyChanged(null)
    }

    private suspend fun notifyChanged(date: LocalDate?) {
        runCatching { onChanged(date) }
    }
}
