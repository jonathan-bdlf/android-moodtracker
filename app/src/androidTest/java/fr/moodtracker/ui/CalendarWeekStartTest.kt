package fr.moodtracker.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.moodtracker.R
import fr.moodtracker.container
import fr.moodtracker.ui.calendar.CalendarScreen
import fr.moodtracker.ui.theme.MoodTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate

/** November 1st 2026 is a Sunday: its place in the grid shows which day the week starts on. */
@RunWith(AndroidJUnit4::class)
class CalendarWeekStartTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val res = context.resources
    private val today = LocalDate.of(2026, 11, 17)

    private fun cell(date: LocalDate): DpRect {
        val locale = res.configuration.locales[0]
        val description = res.getString(
            R.string.day_cell_description,
            date.formatLong(locale = locale),
            res.getString(R.string.day_not_logged),
        )
        return compose.onNodeWithContentDescription(description).getUnclippedBoundsInRoot()
    }

    private fun showCalendar(weekStart: DayOfWeek) {
        compose.setContent {
            MoodTheme {
                CalendarScreen(
                    today = today,
                    entries = emptyMap(),
                    contentPadding = PaddingValues(0.dp),
                    onDayClick = {},
                    weekStart = weekStart,
                )
            }
        }
    }

    @Test
    fun sundayStartPutsSundayFirstInItsRow() {
        showCalendar(DayOfWeek.SUNDAY)
        val first = cell(LocalDate.of(2026, 11, 1))
        val second = cell(LocalDate.of(2026, 11, 2))
        assertEquals("same row", first.top, second.top)
        assertTrue("Monday right after Sunday", second.left > first.left)
    }

    @Test
    fun mondayStartPutsSundayLastAndMondayOnTheNextRow() {
        showCalendar(DayOfWeek.MONDAY)
        val first = cell(LocalDate.of(2026, 11, 1))
        val second = cell(LocalDate.of(2026, 11, 2))
        assertTrue("Monday starts a new row", second.top > first.top)
        assertTrue("Monday is in the first column", second.left < first.left)
    }

    @Test
    fun theChoiceIsSavedAndOnlyMondayOrSundayAreAccepted() = runBlocking {
        val settings = context.container.settings
        settings.setWeekStart(DayOfWeek.SUNDAY)
        assertEquals(DayOfWeek.SUNDAY, settings.current().weekStart)
        settings.setWeekStart(DayOfWeek.MONDAY)
        assertEquals(DayOfWeek.MONDAY, settings.current().weekStart)
        assertThrows(IllegalArgumentException::class.java) { runBlocking { settings.setWeekStart(DayOfWeek.WEDNESDAY) } }
        Unit
    }
}
