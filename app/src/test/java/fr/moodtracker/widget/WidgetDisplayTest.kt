package fr.moodtracker.widget

import fr.moodtracker.R
import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetDisplayTest {
    private val goodDay = MoodEntry(20_000, Mood.GOOD.level, "note privée", 0L)

    @Test
    fun `without the lock the widget shows today's mood`() {
        val display = widgetDisplay(goodDay, locked = false)
        assertEquals(R.string.widget_today_mood, display.titleRes)
        assertEquals(Mood.GOOD, display.highlighted)
    }

    @Test
    fun `with the lock the widget never reveals the mood`() {
        val display = widgetDisplay(goodDay, locked = true)
        assertEquals(R.string.widget_logged_locked, display.titleRes)
        assertNull(display.highlighted)
    }

    @Test
    fun `an empty day asks the question, locked or not`() {
        assertEquals(widgetDisplay(null, locked = false), widgetDisplay(null, locked = true))
        assertEquals(R.string.widget_prompt, widgetDisplay(null, locked = false).titleRes)
        assertNull(widgetDisplay(null, locked = false).highlighted)
    }
}
