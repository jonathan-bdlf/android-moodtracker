package fr.moodtracker.reminder

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderSchedulerTest {
    private val paris = ZoneId.of("Europe/Paris")

    private fun at(text: String): ZonedDateTime = ZonedDateTime.of(java.time.LocalDateTime.parse(text), paris)

    private fun trigger(hour: Int, minute: Int, now: String): ZonedDateTime =
        Instant.ofEpochMilli(ReminderScheduler.nextTrigger(hour, minute, at(now))).atZone(paris)

    @Test
    fun `reminder later today is scheduled today`() {
        assertEquals(at("2026-11-17T20:00"), trigger(20, 0, "2026-11-17T09:30"))
    }

    @Test
    fun `reminder already passed today is scheduled tomorrow`() {
        assertEquals(at("2026-11-18T20:00"), trigger(20, 0, "2026-11-17T21:56"))
    }

    @Test
    fun `reminder exactly now is scheduled tomorrow, so it does not fire twice`() {
        assertEquals(at("2026-11-18T20:00"), trigger(20, 0, "2026-11-17T20:00"))
    }

    @Test
    fun `reminder keeps local wall-clock time across a daylight saving change`() {
        // Clocks go back on 25 October 2026 in Paris: the reminder must stay at 20:00 local time.
        assertEquals(at("2026-10-25T20:00"), trigger(20, 0, "2026-10-24T21:00"))
        // Clocks go forward on 29 March 2026.
        assertEquals(at("2026-03-29T20:00"), trigger(20, 0, "2026-03-28T22:00"))
    }

    @Test
    fun `next reminder is today before the time and tomorrow after it`() {
        assertEquals(true, ReminderScheduler.nextReminderIsToday(22, 30, at("2026-11-24T13:20")))
        assertEquals(false, ReminderScheduler.nextReminderIsToday(13, 22, at("2026-11-24T13:22")))
        assertEquals(false, ReminderScheduler.nextReminderIsToday(8, 0, at("2026-11-24T23:59")))
    }

    @Test
    fun `stored reminder outcomes round-trip and unknown values are ignored`() {
        fr.moodtracker.data.ReminderOutcome.entries.forEach {
            assertEquals(it, fr.moodtracker.data.ReminderOutcome.fromName(it.name))
        }
        assertEquals(null, fr.moodtracker.data.ReminderOutcome.fromName("SOMETHING_ELSE"))
        assertEquals(null, fr.moodtracker.data.ReminderOutcome.fromName(null))
    }

    @Test
    fun `minutes are honoured`() {
        assertEquals(at("2026-11-17T07:45"), trigger(7, 45, "2026-11-17T07:44"))
    }
}
