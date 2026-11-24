package fr.moodtracker.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** The app's current language (per-app language on Android 13+, otherwise the phone's). */
@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalConfiguration.current.locales.get(0) ?: Locale.ROOT

private fun isFrench(locale: Locale) = locale.language == Locale.FRENCH.language

/** "Mardi 17 novembre" / "Tuesday, November 17" (the year is added when it is not the current one). */
fun LocalDate.formatLong(today: LocalDate = LocalDate.now(), locale: Locale = Locale.getDefault()): String {
    val withYear = year != today.year
    val pattern = when {
        isFrench(locale) -> if (withYear) "EEEE d MMMM uuuu" else "EEEE d MMMM"
        else -> if (withYear) "EEEE, MMMM d, uuuu" else "EEEE, MMMM d"
    }
    return DateTimeFormatter.ofPattern(pattern, locale).format(this).capitalizeFirst(locale)
}

/** "Mar. 17 nov." / "Tue, Nov 17" */
fun LocalDate.formatShort(locale: Locale = Locale.getDefault()): String {
    val pattern = if (isFrench(locale)) "EEE d MMM" else "EEE, MMM d"
    return DateTimeFormatter.ofPattern(pattern, locale).format(this).capitalizeFirst(locale)
}

/** "Novembre 2026" / "November 2026" */
fun YearMonth.formatMonth(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern("MMMM uuuu", locale).format(this).capitalizeFirst(locale)

enum class RelativeDay { TODAY, YESTERDAY, OTHER }

/** Whether [this] is today, yesterday or another day; the UI picks the translated word. */
fun LocalDate.relativeLabel(today: LocalDate): RelativeDay = when (this) {
    today -> RelativeDay.TODAY
    today.minusDays(1) -> RelativeDay.YESTERDAY
    else -> RelativeDay.OTHER
}

/** First day of the week for the locale: Monday in France, Sunday in the US. */
fun firstDayOfWeek(locale: Locale): DayOfWeek = WeekFields.of(locale).firstDayOfWeek

/** The week start chosen in Settings, or the language's usual one when none was chosen. */
fun effectiveWeekStart(choice: DayOfWeek?, locale: Locale): DayOfWeek = choice ?: firstDayOfWeek(locale)

/** One-letter weekday names in calendar order, starting on [firstDay] ("L M M J V S D", "S M T W T F S"). */
fun weekdayInitials(locale: Locale, firstDay: DayOfWeek = firstDayOfWeek(locale)): List<String> =
    (0L until 7L).map { firstDay.plus(it).getDisplayName(TextStyle.NARROW, locale).uppercase(locale) }

/** One-letter month names, January to December. */
fun monthInitials(locale: Locale): List<String> =
    Month.entries.map { it.getDisplayName(TextStyle.NARROW, locale).uppercase(locale) }

/** Index (0 to 6) of [date] in a week that starts on [firstDay]. */
fun dayIndexInWeek(date: LocalDate, firstDay: DayOfWeek): Int = (date.dayOfWeek.value - firstDay.value + 7) % 7

private fun String.capitalizeFirst(locale: Locale): String =
    replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
