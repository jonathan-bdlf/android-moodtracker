package fr.moodtracker.widget

import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetDisplayTest {
    private val goodDay = MoodEntry(20_000, Mood.GOOD.level, "note privée", 0L)

    @Test
    fun `without the lock the widget shows today's mood`() {
        val display = widgetDisplay(goodDay, locked = false)
        assertEquals("Aujourd'hui : bien", display.title)
        assertEquals(Mood.GOOD, display.highlighted)
    }

    @Test
    fun `with the lock the widget never reveals the mood`() {
        val display = widgetDisplay(goodDay, locked = true)
        assertEquals("Journée notée", display.title)
        assertNull(display.highlighted)
        Mood.entries.forEach { assertFalse(display.title.contains(it.label, ignoreCase = true)) }
    }

    @Test
    fun `an empty day asks the question, locked or not`() {
        assertEquals(widgetDisplay(null, locked = false), widgetDisplay(null, locked = true))
        assertNull(widgetDisplay(null, locked = false).highlighted)
    }
}
