package fr.moodtracker.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class HealthConnectTest {
    private val newYear = LocalDate.of(2027, 1, 1)

    @Test
    fun `a night counts for the day it ends on`() {
        val (start, end) = sleepWindow(newYear)
        assertEquals(LocalDateTime.of(2026, 12, 31, 18, 0), start)
        assertEquals(LocalDateTime.of(2027, 1, 1, 18, 0), end)
    }

    @Test
    fun `steps and exercise run from midnight to midnight`() {
        val (start, end) = dayWindow(newYear)
        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), start)
        assertEquals(LocalDateTime.of(2027, 1, 2, 0, 0), end)
    }

    /** Seen on a Galaxy phone: Health Connect's own total mixed both counters into 16,557 steps. */
    @Test
    fun `steps counted by two apps are neither added up nor mixed`() {
        val phone = List(127) { "phone" to if (it < 94) 43L else 42L }
        val watchApp = listOf("watch app" to 12_209L)
        assertEquals(12_209L, stepsOfBestSource(phone + watchApp))
        assertEquals(5_428L, stepsOfBestSource(phone))
    }

    @Test
    fun `no step record means no value`() {
        assertNull(stepsOfBestSource(emptyList()))
    }

    @Test
    fun `one kind of data is enough, but access to past data alone is not`() {
        assertTrue(HealthConnect.canRead(setOf("android.permission.health.READ_STEPS")))
        assertFalse(HealthConnect.canRead(setOf("android.permission.health.READ_HEALTH_DATA_HISTORY")))
        assertFalse(HealthConnect.canRead(emptySet()))
    }
}
