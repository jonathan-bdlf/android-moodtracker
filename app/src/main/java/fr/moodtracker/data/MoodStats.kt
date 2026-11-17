package fr.moodtracker.data

import java.time.LocalDate

data class MoodStats(
    val count: Int,
    val average: Double?,
    val distribution: Map<Mood, Int>,
)

fun computeStats(entries: Collection<MoodEntry>): MoodStats {
    val moods = entries.mapNotNull { it.moodOrNull }
    return MoodStats(
        count = moods.size,
        average = if (moods.isEmpty()) null else moods.map { it.level }.average(),
        distribution = Mood.entries.associateWith { mood -> moods.count { it == mood } },
    )
}

/**
 * Number of consecutive logged days ending today. If today is not logged yet the streak
 * still counts up to yesterday, so it does not drop to zero every morning.
 */
fun currentStreak(loggedDays: Set<Long>, today: LocalDate): Int {
    var day = today.toEpochDay()
    if (day !in loggedDays) day -= 1
    var streak = 0
    while (day in loggedDays) {
        streak++
        day--
    }
    return streak
}

fun bestStreak(loggedDays: Set<Long>): Int {
    var best = 0
    var run = 0
    var previous: Long? = null
    for (day in loggedDays.sorted()) {
        run = if (previous != null && day == previous + 1) run + 1 else 1
        best = maxOf(best, run)
        previous = day
    }
    return best
}

/** Closest mood to an average level, used to show the average as a face. */
fun moodForAverage(average: Double): Mood =
    Mood.entries.minBy { kotlin.math.abs(it.level - average) }
