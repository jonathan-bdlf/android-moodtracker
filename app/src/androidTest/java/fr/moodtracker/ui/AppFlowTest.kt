package fr.moodtracker.ui

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import fr.moodtracker.MainActivity
import fr.moodtracker.container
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
        waitForText("Comment te sens-tu aujourd'hui ?")
        compose.onNodeWithText("Très bien").performClick()
        compose.onNodeWithText("Enregistrer").performClick()
        waitForText("Ta journée est notée")

        compose.onNodeWithText("Calendrier").performClick()
        val todayCell = "${today.formatLong()}, Très bien"
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithContentDescription(todayCell).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(todayCell).assertExists()

        compose.onNodeWithText("Stats").performClick()
        waitForText("Jours notés")
        compose.onNodeWithText("Répartition").assertExists()
    }
}
