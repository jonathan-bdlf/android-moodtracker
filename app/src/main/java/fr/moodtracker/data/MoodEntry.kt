package fr.moodtracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Longest note kept for one day. Also protects the database: a single huge row would overflow
 * Android's 2 MB cursor window and make every query that loads it fail.
 */
const val MAX_NOTE_LENGTH = 5_000

/** One entry per day, keyed by [LocalDate.toEpochDay]. */
@Entity(tableName = "entries")
data class MoodEntry(
    @PrimaryKey val epochDay: Long,
    val mood: Int,
    val note: String,
    val updatedAt: Long,
)

val MoodEntry.date: LocalDate get() = LocalDate.ofEpochDay(epochDay)

val MoodEntry.moodOrNull: Mood? get() = Mood.fromLevel(mood)
