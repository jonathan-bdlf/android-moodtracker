package fr.moodtracker.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.moodtracker.R
import fr.moodtracker.data.MAX_NOTE_LENGTH
import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import fr.moodtracker.ui.components.MoodEditor
import fr.moodtracker.ui.theme.MoodTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Texts come from the app's resources, so the test passes whatever the device language. */
@RunWith(AndroidJUnit4::class)
class MoodEditorTest {
    @get:Rule
    val compose = createComposeRule()

    private val res = InstrumentationRegistry.getInstrumentation().targetContext.resources
    private fun text(id: Int) = res.getString(id)
    private fun label(mood: Mood) = res.getString(mood.labelRes)

    private val day = LocalDate.of(2026, 11, 17).toEpochDay()

    @Test
    fun saveIsDisabledUntilAMoodIsChosen() {
        var saved: Pair<Mood, String>? = null
        compose.setContent {
            MoodTheme { MoodEditor(entry = null, onSave = { mood, note -> saved = mood to note }, onDelete = {}) }
        }
        compose.onNodeWithText(text(R.string.save)).assertIsNotEnabled()
        compose.onNodeWithText(label(Mood.GOOD)).performClick()
        compose.onNodeWithText(label(Mood.GOOD)).assertIsSelected()
        compose.onNodeWithText(label(Mood.MEH)).assertIsNotSelected()
        compose.onNodeWithText(text(R.string.note_label)).performTextInput("Belle journée")
        compose.onNodeWithText(text(R.string.save)).assertIsEnabled().performClick()
        assertEquals(Mood.GOOD to "Belle journée", saved)
    }

    @Test
    fun anExistingEntryCanOnlyBeUpdatedOnceSomethingChanged() {
        var saved: Pair<Mood, String>? = null
        val entry = MoodEntry(day, Mood.MEH.level, "Note existante", 0L)
        compose.setContent {
            MoodTheme { MoodEditor(entry = entry, onSave = { mood, note -> saved = mood to note }, onDelete = {}) }
        }
        compose.onNodeWithText(label(Mood.MEH)).assertIsSelected()
        compose.onNodeWithText("Note existante").assertExists()
        compose.onNodeWithText(text(R.string.update)).assertIsNotEnabled()
        compose.onNodeWithText(label(Mood.VERY_GOOD)).performClick()
        compose.onNodeWithText(text(R.string.update)).assertIsEnabled().performClick()
        assertEquals(Mood.VERY_GOOD to "Note existante", saved)
    }

    @Test
    fun deletingAsksForConfirmationFirst() {
        var deleted = false
        val entry = MoodEntry(day, Mood.GOOD.level, "", 0L)
        compose.setContent {
            MoodTheme { MoodEditor(entry = entry, onSave = { _, _ -> }, onDelete = { deleted = true }) }
        }
        compose.onNodeWithText(text(R.string.delete)).performClick()
        compose.onNodeWithText(text(R.string.delete_title)).assertExists()
        assertTrue("must not delete before confirming", !deleted)
        compose.onNode(hasText(text(R.string.delete)) and hasAnyAncestor(isDialog())).performClick()
        assertTrue(deleted)
    }

    @Test
    fun theNoteCannotExceedTheMaximumLength() {
        var saved: Pair<Mood, String>? = null
        compose.setContent {
            MoodTheme { MoodEditor(entry = null, onSave = { mood, note -> saved = mood to note }, onDelete = {}) }
        }
        compose.onNodeWithText(label(Mood.BAD)).performClick()
        compose.onNodeWithText(text(R.string.note_label)).performTextInput("n".repeat(MAX_NOTE_LENGTH + 50))
        compose.onNodeWithText(res.getString(R.string.note_counter, MAX_NOTE_LENGTH, MAX_NOTE_LENGTH)).assertExists()
        compose.onNodeWithText(text(R.string.save)).performClick()
        assertEquals(MAX_NOTE_LENGTH, saved!!.second.length)
    }

    @Test
    fun cancellingTheDeleteDialogKeepsTheEntry() {
        var deleted = false
        val entry = MoodEntry(day, Mood.GOOD.level, "", 0L)
        compose.setContent {
            MoodTheme { MoodEditor(entry = entry, onSave = { _, _ -> }, onDelete = { deleted = true }) }
        }
        compose.onNodeWithText(text(R.string.delete)).performClick()
        compose.onNodeWithText(text(R.string.cancel)).performClick()
        compose.onNodeWithText(text(R.string.delete_title)).assertDoesNotExist()
        assertTrue(!deleted)
    }

    @Test
    fun choosingAMoodReportsItForTheCardTint() {
        val reported = mutableListOf<Mood?>()
        compose.setContent {
            MoodTheme { MoodEditor(entry = null, onSave = { _, _ -> }, onDelete = {}, onSelectionChange = { reported += it }) }
        }
        compose.onNodeWithText(label(Mood.VERY_BAD)).performClick()
        compose.waitForIdle()
        assertEquals(listOf(null, Mood.VERY_BAD), reported)
    }
}
