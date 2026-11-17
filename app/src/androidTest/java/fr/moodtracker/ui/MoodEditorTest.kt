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

@RunWith(AndroidJUnit4::class)
class MoodEditorTest {
    @get:Rule
    val compose = createComposeRule()

    private val day = LocalDate.of(2026, 11, 17).toEpochDay()

    @Test
    fun saveIsDisabledUntilAMoodIsChosen() {
        var saved: Pair<Mood, String>? = null
        compose.setContent {
            MoodTheme { MoodEditor(entry = null, onSave = { mood, note -> saved = mood to note }, onDelete = {}) }
        }
        compose.onNodeWithText("Enregistrer").assertIsNotEnabled()
        compose.onNodeWithText("Bien").performClick()
        compose.onNodeWithText("Bien").assertIsSelected()
        compose.onNodeWithText("Bof").assertIsNotSelected()
        compose.onNodeWithText("Note du jour").performTextInput("Belle journée")
        compose.onNodeWithText("Enregistrer").assertIsEnabled().performClick()
        assertEquals(Mood.GOOD to "Belle journée", saved)
    }

    @Test
    fun anExistingEntryCanOnlyBeUpdatedOnceSomethingChanged() {
        var saved: Pair<Mood, String>? = null
        val entry = MoodEntry(day, Mood.MEH.level, "Note existante", 0L)
        compose.setContent {
            MoodTheme { MoodEditor(entry = entry, onSave = { mood, note -> saved = mood to note }, onDelete = {}) }
        }
        compose.onNodeWithText("Bof").assertIsSelected()
        compose.onNodeWithText("Note existante").assertExists()
        compose.onNodeWithText("Mettre à jour").assertIsNotEnabled()
        compose.onNodeWithText("Très bien").performClick()
        compose.onNodeWithText("Mettre à jour").assertIsEnabled().performClick()
        assertEquals(Mood.VERY_GOOD to "Note existante", saved)
    }

    @Test
    fun deletingAsksForConfirmationFirst() {
        var deleted = false
        val entry = MoodEntry(day, Mood.GOOD.level, "", 0L)
        compose.setContent {
            MoodTheme { MoodEditor(entry = entry, onSave = { _, _ -> }, onDelete = { deleted = true }) }
        }
        compose.onNodeWithText("Effacer").performClick()
        compose.onNodeWithText("Effacer cette journée ?").assertExists()
        assertTrue("must not delete before confirming", !deleted)
        compose.onNode(hasText("Effacer") and hasAnyAncestor(isDialog())).performClick()
        assertTrue(deleted)
    }

    @Test
    fun theNoteCannotExceedTheMaximumLength() {
        var saved: Pair<Mood, String>? = null
        compose.setContent {
            MoodTheme { MoodEditor(entry = null, onSave = { mood, note -> saved = mood to note }, onDelete = {}) }
        }
        compose.onNodeWithText("Mal").performClick()
        compose.onNodeWithText("Note du jour").performTextInput("n".repeat(MAX_NOTE_LENGTH + 50))
        compose.onNodeWithText("$MAX_NOTE_LENGTH / $MAX_NOTE_LENGTH").assertExists()
        compose.onNodeWithText("Enregistrer").performClick()
        assertEquals(MAX_NOTE_LENGTH, saved!!.second.length)
    }

    @Test
    fun cancellingTheDeleteDialogKeepsTheEntry() {
        var deleted = false
        val entry = MoodEntry(day, Mood.GOOD.level, "", 0L)
        compose.setContent {
            MoodTheme { MoodEditor(entry = entry, onSave = { _, _ -> }, onDelete = { deleted = true }) }
        }
        compose.onNodeWithText("Effacer").performClick()
        compose.onNodeWithText("Annuler").performClick()
        compose.onNodeWithText("Effacer cette journée ?").assertDoesNotExist()
        assertTrue(!deleted)
    }
}
