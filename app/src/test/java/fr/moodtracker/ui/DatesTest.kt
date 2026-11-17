package fr.moodtracker.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DatesTest {
    private val today = LocalDate.of(2026, 11, 17)

    @Test
    fun `long date is French and capitalised, without the current year`() {
        assertEquals("Mardi 17 novembre", today.formatLong(today))
    }

    @Test
    fun `long date shows the year when it is not the current one`() {
        assertEquals("Mercredi 31 décembre 2025", LocalDate.of(2025, 12, 31).formatLong(today))
    }

    @Test
    fun `month title`() {
        assertEquals("Novembre 2026", YearMonth.of(2026, 11).formatMonth())
        assertEquals("Février 2027", YearMonth.of(2027, 2).formatMonth())
    }

    @Test
    fun `relative labels for today and yesterday`() {
        assertEquals("Aujourd'hui", today.relativeLabel(today))
        assertEquals("Hier", today.minusDays(1).relativeLabel(today))
        assertEquals("Dimanche 15 novembre", today.minusDays(2).relativeLabel(today))
    }

    @Test
    fun `week starts on Monday and months have twelve initials`() {
        assertEquals(7, WeekdayInitials.size)
        assertEquals("L", WeekdayInitials.first())
        assertEquals("D", WeekdayInitials.last())
        assertEquals(12, MonthInitials.size)
    }
}
