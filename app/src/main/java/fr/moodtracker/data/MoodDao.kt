package fr.moodtracker.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodDao {
    @Query("SELECT * FROM entries ORDER BY epochDay")
    fun observeAll(): Flow<List<MoodEntry>>

    @Query("SELECT * FROM entries WHERE epochDay = :epochDay")
    fun observe(epochDay: Long): Flow<MoodEntry?>

    @Query("SELECT * FROM entries WHERE epochDay = :epochDay")
    suspend fun get(epochDay: Long): MoodEntry?

    @Query("SELECT * FROM entries ORDER BY epochDay")
    suspend fun getAll(): List<MoodEntry>

    @Upsert
    suspend fun upsert(entry: MoodEntry)

    @Upsert
    suspend fun upsertAll(entries: List<MoodEntry>)

    @Query("DELETE FROM entries WHERE epochDay = :epochDay")
    suspend fun delete(epochDay: Long)
}
