package fr.moodtracker.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.moodtracker.R
import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import fr.moodtracker.data.Settings
import fr.moodtracker.health.HealthDay
import fr.moodtracker.ui.components.MoodEditor
import fr.moodtracker.ui.settings.SettingsScreen
import fr.moodtracker.ui.theme.MoodTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.text.NumberFormat
import java.time.LocalDate

/** Health data under the note, and its switch in Settings. */
@RunWith(AndroidJUnit4::class)
class HealthSummaryTest {
    @get:Rule
    val compose = createComposeRule()

    private val res = InstrumentationRegistry.getInstrumentation().targetContext.resources
    private fun text(id: Int) = res.getString(id)

    private val entry = MoodEntry(LocalDate.of(2026, 12, 22).toEpochDay(), Mood.GOOD.level, "", 0L)

    private fun showEditor(entry: MoodEntry?, health: HealthDay?) = compose.setContent {
        MoodTheme { MoodEditor(entry = entry, onSave = { _, _ -> }, onDelete = {}, health = health) }
    }

    private fun assertNoDataCount(count: Int) =
        compose.onAllNodesWithContentDescription(text(R.string.health_no_data), useUnmergedTree = true).assertCountEquals(count)

    @Test
    fun aLoggedDayShowsItsHealthData() {
        showEditor(entry, HealthDay(sleepMinutes = 425, steps = 8412, exerciseMinutes = 45))
        compose.onNodeWithText(res.getString(R.string.duration_hours_minutes, 7, 5)).assertExists()
        val steps = NumberFormat.getIntegerInstance(res.configuration.locales[0]).format(8412)
        compose.onNodeWithText(steps).assertExists()
        compose.onNodeWithText(res.getString(R.string.duration_minutes, 45)).assertExists()
        assertNoDataCount(0)
    }

    @Test
    fun missingValuesAreShownAsNoData() {
        showEditor(entry, HealthDay(steps = 3906))
        compose.onNodeWithText(text(R.string.health_sleep)).assertExists()
        compose.onNodeWithText(text(R.string.health_exercise)).assertExists()
        assertNoDataCount(2)
    }

    @Test
    fun aDayNotLoggedYetShowsNoHealthData() {
        showEditor(entry = null, health = HealthDay(steps = 3906))
        compose.onNodeWithText(text(R.string.health_steps)).assertDoesNotExist()
    }

    @Test
    fun withoutAccessNothingIsAdded() {
        showEditor(entry, health = null)
        compose.onNodeWithText(text(R.string.health_steps)).assertDoesNotExist()
    }

    @Test
    fun healthDataIsOffByDefault() {
        compose.setContent {
            MoodTheme {
                SettingsScreen(
                    settings = Settings(),
                    snackbarHostState = SnackbarHostState(),
                    onBack = {},
                    onReminderEnabledChange = {},
                    onReminderTimeChange = { _, _ -> },
                    onEnableLock = {},
                    onDisableLock = {},
                    onWeekStartChange = {},
                    onShowHealthChange = {},
                    onExport = {},
                    onImport = {},
                )
            }
        }
        compose.onNodeWithContentDescription(text(R.string.health_switch)).assertIsOff()
    }
}
