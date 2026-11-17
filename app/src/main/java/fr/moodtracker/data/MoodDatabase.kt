package fr.moodtracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [MoodEntry::class], version = 1, exportSchema = true)
abstract class MoodDatabase : RoomDatabase() {
    abstract fun moodDao(): MoodDao

    companion object {
        fun build(context: Context): MoodDatabase =
            Room.databaseBuilder(context, MoodDatabase::class.java, "moodtracker.db")
                // TRUNCATE rather than WAL: Android Auto Backup then always copies a complete database file.
                .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
                .build()
    }
}
