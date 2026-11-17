package fr.moodtracker.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class MoodDaoTest {
    private lateinit var db: MoodDatabase
    private lateinit var dao: MoodDao
    private val day = LocalDate.of(2026, 11, 17).toEpochDay()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), MoodDatabase::class.java)
            .build()
        dao = db.moodDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun upsertInsertsThenReplacesTheSameDay() = runTest {
        dao.upsert(MoodEntry(day, 2, "first", 1L))
        dao.upsert(MoodEntry(day, 5, "second", 2L))
        val all = dao.getAll()
        assertEquals(1, all.size)
        assertEquals(MoodEntry(day, 5, "second", 2L), all.single())
    }

    @Test
    fun entriesComeBackSortedByDay() = runTest {
        dao.upsertAll(listOf(MoodEntry(day, 3, "", 0L), MoodEntry(day - 2, 1, "", 0L), MoodEntry(day - 1, 4, "", 0L)))
        assertEquals(listOf(day - 2, day - 1, day), dao.observeAll().first().map { it.epochDay })
    }

    @Test
    fun deleteRemovesOnlyThatDay() = runTest {
        dao.upsertAll(listOf(MoodEntry(day, 3, "", 0L), MoodEntry(day - 1, 4, "", 0L)))
        dao.delete(day)
        assertNull(dao.get(day))
        assertEquals(4, dao.get(day - 1)?.mood)
    }

    @Test
    fun observeEmitsNullForAnEmptyDay() = runTest {
        assertNull(dao.observe(day).first())
    }

    @Test
    fun notesWithQuotesAndSqlAreStoredVerbatim() = runTest {
        val note = "'); DROP TABLE entries; -- \"guillemets\" et émojis 😀"
        dao.upsert(MoodEntry(day, 3, note, 0L))
        assertEquals(note, dao.get(day)?.note)
        assertEquals(1, dao.getAll().size)
    }
}
