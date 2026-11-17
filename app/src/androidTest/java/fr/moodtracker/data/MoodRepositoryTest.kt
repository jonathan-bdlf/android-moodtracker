package fr.moodtracker.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class MoodRepositoryTest {
    private lateinit var db: MoodDatabase
    private lateinit var repository: MoodRepository
    private val changes = mutableListOf<LocalDate?>()
    private val day = LocalDate.of(2026, 11, 17)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MoodDatabase::class.java)
            .build()
        repository = MoodRepository(db.moodDao()) { changes += it }
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun saveTrimsTheNoteAndReportsTheChangedDay() = runTest {
        repository.save(day, Mood.GOOD, "  belle journée \n")
        val saved = repository.get(day)!!
        assertEquals(Mood.GOOD.level, saved.mood)
        assertEquals("belle journée", saved.note)
        assertEquals(listOf<LocalDate?>(day), changes)
    }

    @Test
    fun saveCapsTheNoteLength() = runTest {
        repository.save(day, Mood.GOOD, "x".repeat(MAX_NOTE_LENGTH + 100))
        assertEquals(MAX_NOTE_LENGTH, repository.get(day)!!.note.length)
    }

    @Test
    fun setMoodFromTheWidgetKeepsTheExistingNote() = runTest {
        repository.save(day, Mood.BAD, "note écrite dans l'app")
        repository.setMood(day, Mood.VERY_GOOD)
        val saved = repository.get(day)!!
        assertEquals(Mood.VERY_GOOD.level, saved.mood)
        assertEquals("note écrite dans l'app", saved.note)
    }

    @Test
    fun deleteRemovesTheDay() = runTest {
        repository.save(day, Mood.MEH, "")
        repository.delete(day)
        assertNull(repository.get(day))
        assertEquals(listOf<LocalDate?>(day, day), changes)
    }

    @Test
    fun importAddsAndReplacesWithoutTouchingOtherDays() = runTest {
        repository.save(day, Mood.MEH, "garde")
        repository.save(day.minusDays(1), Mood.BAD, "remplacé")
        repository.import(listOf(MoodEntry(day.minusDays(1).toEpochDay(), 5, "importé", 0L)))
        assertEquals("garde", repository.get(day)?.note)
        assertEquals("importé", repository.get(day.minusDays(1))?.note)
        assertNull(changes.last())
    }

    @Test
    fun aFailingChangeListenerDoesNotBreakTheWrite() = runTest {
        val failing = MoodRepository(db.moodDao()) { error("widget update failed") }
        failing.save(day, Mood.GOOD, "")
        assertEquals(Mood.GOOD.level, failing.get(day)?.mood)
    }
}
