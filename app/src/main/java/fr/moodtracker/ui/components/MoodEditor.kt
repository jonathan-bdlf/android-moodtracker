package fr.moodtracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import fr.moodtracker.data.MAX_NOTE_LENGTH
import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import fr.moodtracker.data.moodOrNull
import fr.moodtracker.ui.formatLong
import fr.moodtracker.ui.relativeLabel
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Mood + note form for one day. Used on the Today tab and in the calendar's bottom sheet. */
@Composable
fun MoodEditor(
    entry: MoodEntry?,
    onSave: (Mood, String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val savedMood = entry?.moodOrNull
    val savedNote = entry?.note.orEmpty()
    var mood by rememberSaveable(entry) { mutableStateOf(savedMood) }
    var note by rememberSaveable(entry) { mutableStateOf(savedNote) }
    var confirmDelete by remember { mutableStateOf(false) }
    val dirty = mood != savedMood || note.trim() != savedNote
    val focusManager = LocalFocusManager.current

    Column(modifier) {
        MoodPicker(selected = mood, onSelect = { mood = it })
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(MAX_NOTE_LENGTH) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Note du jour") },
            placeholder = { Text("Ce qui a marqué ta journée, en quelques mots") },
            supportingText = if (note.length > MAX_NOTE_LENGTH - 500) {
                { Text("${note.length} / $MAX_NOTE_LENGTH") }
            } else {
                null
            },
            minLines = 3,
            maxLines = 8,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        if (mood == null && note.isNotBlank()) {
            Text(
                text = "Choisis une humeur pour enregistrer.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (entry != null) {
                TextButton(onClick = { confirmDelete = true }) { Text("Effacer") }
            }
            Button(
                onClick = {
                    focusManager.clearFocus()
                    mood?.let { onSave(it, note) }
                },
                enabled = mood != null && dirty,
            ) {
                Text(if (entry == null) "Enregistrer" else "Mettre à jour")
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Effacer cette journée ?") },
            text = { Text("L'humeur et la note de ce jour seront supprimées.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Effacer") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Annuler") }
            },
        )
    }
}

/** Bottom sheet to fill in or edit any past day from the calendar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayEditorSheet(
    date: LocalDate,
    today: LocalDate,
    entry: MoodEntry?,
    onSave: (Mood, String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val closeAfter: (() -> Unit) -> Unit = { action ->
        action()
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(date.relativeLabel(today), style = MaterialTheme.typography.headlineSmall)
            if (date == today || date == today.minusDays(1)) {
                Text(
                    text = date.formatLong(today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(20.dp))
            MoodEditor(
                entry = entry,
                onSave = { mood, note -> closeAfter { onSave(mood, note) } },
                onDelete = { closeAfter(onDelete) },
            )
        }
    }
}
