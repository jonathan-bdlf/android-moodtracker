package fr.moodtracker.ui

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val French = Locale.FRENCH
private val dayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", French)
private val dayYearFormat = DateTimeFormatter.ofPattern("EEEE d MMMM uuuu", French)
private val shortDayFormat = DateTimeFormatter.ofPattern("EEE d MMM", French)
private val monthFormat = DateTimeFormatter.ofPattern("MMMM uuuu", French)

/** "Lundi 17 novembre" (the year is added when it is not the current one). */
fun LocalDate.formatLong(today: LocalDate = LocalDate.now()): String =
    (if (year == today.year) dayFormat else dayYearFormat).format(this).capitalizeFirst()

/** "Lun. 17 nov." */
fun LocalDate.formatShort(): String = shortDayFormat.format(this).capitalizeFirst()

/** "Novembre 2026" */
fun YearMonth.formatMonth(): String = monthFormat.format(this).capitalizeFirst()

fun LocalDate.relativeLabel(today: LocalDate): String = when (this) {
    today -> "Aujourd'hui"
    today.minusDays(1) -> "Hier"
    else -> formatLong(today)
}

private fun String.capitalizeFirst(): String =
    replaceFirstChar { if (it.isLowerCase()) it.titlecase(French) else it.toString() }

val WeekdayInitials = listOf("L", "M", "M", "J", "V", "S", "D")
val MonthInitials = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
