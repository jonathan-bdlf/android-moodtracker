package fr.moodtracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MoodStatsTest {
    private val today = LocalDate.of(2026, 11, 17)

    private fun entry(daysAgo: Long, mood: Mood) =
        MoodEntry(today.minusDays(daysAgo).toEpochDay(), mood.level, "", 0L)

    private fun days(vararg daysAgo: Long): Set<Long> =
        daysAgo.map { today.minusDays(it).toEpochDay() }.toSet()

    @Test
    fun `stats of no entry are empty`() {
        val stats = computeStats(emptyList())
        assertEquals(0, stats.count)
        assertNull(stats.average)
        assertEquals(Mood.entries.toSet(), stats.distribution.keys)
        assertEquals(0, stats.distribution.values.sum())
    }

    @Test
    fun `stats count, average and distribution`() {
        val stats = computeStats(
            listOf(entry(0, Mood.VERY_GOOD), entry(1, Mood.GOOD), entry(2, Mood.GOOD), entry(3, Mood.VERY_BAD)),
        )
        assertEquals(4, stats.count)
        assertEquals(3.5, stats.average!!, 1e-9)
        assertEquals(2, stats.distribution[Mood.GOOD])
        assertEquals(1, stats.distribution[Mood.VERY_GOOD])
        assertEquals(1, stats.distribution[Mood.VERY_BAD])
        assertEquals(0, stats.distribution[Mood.MEH])
    }

    @Test
    fun `entries with an unknown mood level are ignored`() {
        val stats = computeStats(listOf(entry(0, Mood.GOOD), MoodEntry(today.toEpochDay() - 5, 9, "", 0L)))
        assertEquals(1, stats.count)
        assertEquals(4.0, stats.average!!, 1e-9)
    }

    @Test
    fun `current streak counts consecutive days ending today`() {
        assertEquals(3, currentStreak(days(0, 1, 2, 4), today))
    }

    @Test
    fun `current streak still counts from yesterday when today is not logged yet`() {
        assertEquals(2, currentStreak(days(1, 2), today))
    }

    @Test
    fun `current streak is zero after a missed day`() {
        assertEquals(0, currentStreak(days(2, 3, 4), today))
        assertEquals(0, currentStreak(emptySet(), today))
    }

    @Test
    fun `best streak finds the longest run`() {
        assertEquals(0, bestStreak(emptySet()))
        assertEquals(1, bestStreak(days(5)))
        assertEquals(4, bestStreak(days(0, 1, 10, 11, 12, 13, 20)))
    }

    @Test
    fun `average is shown as the closest mood`() {
        assertEquals(Mood.GOOD, moodForAverage(3.8))
        assertEquals(Mood.VERY_BAD, moodForAverage(1.2))
        assertEquals(Mood.MEH, moodForAverage(2.6))
        assertEquals(Mood.VERY_GOOD, moodForAverage(5.0))
    }

    @Test
    fun `mood levels are 1 to 5 in order and round-trip`() {
        assertEquals(listOf(1, 2, 3, 4, 5), Mood.entries.map { it.level })
        Mood.entries.forEach { assertEquals(it, Mood.fromLevel(it.level)) }
        assertNull(Mood.fromLevel(0))
        assertNull(Mood.fromLevel(6))
    }
}
