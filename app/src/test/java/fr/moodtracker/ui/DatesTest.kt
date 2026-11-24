package fr.moodtracker.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

class DatesTest {
    private val today = LocalDate.of(2026, 11, 17)
    private val fr = Locale.FRANCE
    private val us = Locale.US

    @Test
    fun `long date in French is capitalised, without the current year`() {
        assertEquals("Mardi 17 novembre", today.formatLong(today, fr))
    }

    @Test
    fun `long date in English uses the English order`() {
        assertEquals("Tuesday, November 17", today.formatLong(today, us))
    }

    @Test
    fun `long date shows the year when it is not the current one`() {
        val newYearsEve = LocalDate.of(2025, 12, 31)
        assertEquals("Mercredi 31 décembre 2025", newYearsEve.formatLong(today, fr))
        assertEquals("Wednesday, December 31, 2025", newYearsEve.formatLong(today, us))
    }

    @Test
    fun `short date`() {
        assertEquals("Tue, Nov 17", today.formatShort(us))
        assertEquals(true, today.formatShort(fr).startsWith("Mar"))
    }

    @Test
    fun `month title in both languages`() {
        assertEquals("Novembre 2026", YearMonth.of(2026, 11).formatMonth(fr))
        assertEquals("November 2026", YearMonth.of(2026, 11).formatMonth(us))
        assertEquals("Février 2027", YearMonth.of(2027, 2).formatMonth(fr))
    }

    @Test
    fun `relative day`() {
        assertEquals(RelativeDay.TODAY, today.relativeLabel(today))
        assertEquals(RelativeDay.YESTERDAY, today.minusDays(1).relativeLabel(today))
        assertEquals(RelativeDay.OTHER, today.minusDays(2).relativeLabel(today))
        assertEquals(RelativeDay.OTHER, today.plusDays(1).relativeLabel(today))
    }

    @Test
    fun `week starts on Monday in France and Sunday in the US`() {
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(fr))
        assertEquals(DayOfWeek.SUNDAY, firstDayOfWeek(us))
        assertEquals(listOf("L", "M", "M", "J", "V", "S", "D"), weekdayInitials(fr))
        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), weekdayInitials(us))
    }

    @Test
    fun `week start chosen in settings overrides the language`() {
        assertEquals(DayOfWeek.MONDAY, effectiveWeekStart(null, fr))
        assertEquals(DayOfWeek.SUNDAY, effectiveWeekStart(null, us))
        assertEquals(DayOfWeek.SUNDAY, effectiveWeekStart(DayOfWeek.SUNDAY, fr))
        assertEquals(DayOfWeek.MONDAY, effectiveWeekStart(DayOfWeek.MONDAY, us))
    }

    @Test
    fun `weekday initials follow the chosen first day`() {
        assertEquals(listOf("D", "L", "M", "M", "J", "V", "S"), weekdayInitials(fr, DayOfWeek.SUNDAY))
        assertEquals(listOf("M", "T", "W", "T", "F", "S", "S"), weekdayInitials(us, DayOfWeek.MONDAY))
    }

    @Test
    fun `calendar column of a day depends on the first day of the week`() {
        val sundayFirstOfNovember = LocalDate.of(2026, 11, 1)
        assertEquals(6, dayIndexInWeek(sundayFirstOfNovember, DayOfWeek.MONDAY))
        assertEquals(0, dayIndexInWeek(sundayFirstOfNovember, DayOfWeek.SUNDAY))
        assertEquals(0, dayIndexInWeek(LocalDate.of(2026, 11, 2), DayOfWeek.MONDAY))
    }

    @Test
    fun `month initials`() {
        assertEquals(12, monthInitials(fr).size)
        assertEquals("J", monthInitials(fr).first())
        assertEquals("D", monthInitials(fr).last())
        assertEquals("D", monthInitials(us).last())
    }
}
