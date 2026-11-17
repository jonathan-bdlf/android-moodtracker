package fr.moodtracker.ui

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.moodtracker.MainActivity
import fr.moodtracker.R
import fr.moodtracker.container
import fr.moodtracker.data.Mood
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** End to end on the real app: log today, see it in the calendar and the stats. */
@RunWith(AndroidJUnit4::class)
class AppFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val today = LocalDate.now()
    private val res get() = compose.activity.resources
    private fun text(id: Int) = res.getString(id)

    @Before
    fun startWithAnEmptyToday() = runBlocking {
        val container = compose.activity.container
        container.settings.setBiometricLock(false)
        container.moods.delete(today)
    }

    @After
    fun cleanUp() = runBlocking {
        compose.activity.container.moods.delete(today)
    }

    private fun waitForText(text: String) =
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }

    @Test
    fun logTodayThenFindItInCalendarAndStats() {
        val veryGood = res.getString(Mood.VERY_GOOD.labelRes)
        waitForText(text(R.string.today_question))
        compose.onNodeWithText(veryGood).performClick()
        compose.onNodeWithText(text(R.string.save)).performClick()
        waitForText(text(R.string.today_logged))

        compose.onNodeWithText(text(R.string.tab_calendar)).performClick()
        val locale = res.configuration.locales[0]
        val todayCell = res.getString(R.string.day_cell_description, today.formatLong(locale = locale), veryGood)
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithContentDescription(todayCell).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(todayCell).assertExists()

        compose.onNodeWithText(text(R.string.tab_stats)).performClick()
        waitForText(text(R.string.stat_days_logged))
        compose.onNodeWithText(text(R.string.breakdown)).assertExists()
    }
}
