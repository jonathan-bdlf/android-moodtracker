package fr.moodtracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import fr.moodtracker.R
import fr.moodtracker.data.MAX_NOTE_LENGTH
import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import fr.moodtracker.data.moodOrNull
import fr.moodtracker.health.HealthDay
import fr.moodtracker.ui.RelativeDay
import fr.moodtracker.ui.currentLocale
import fr.moodtracker.ui.formatLong
import fr.moodtracker.ui.relativeLabel
import fr.moodtracker.ui.theme.MoodThemeValues
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Mood + note form for one day. Used on the Today tab and in the calendar's bottom sheet.
 * [health] is shown once the day is logged.
 * [onSelectionChange] reports the mood currently picked (saved or not), to tint the card around it.
 */
@Composable
fun MoodEditor(
    entry: MoodEntry?,
    onSave: (Mood, String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    health: HealthDay? = null,
    onSelectionChange: (Mood?) -> Unit = {},
) {
    val savedMood = entry?.moodOrNull
    val savedNote = entry?.note.orEmpty()
    var mood by rememberSaveable(entry) { mutableStateOf(savedMood) }
    var note by rememberSaveable(entry) { mutableStateOf(savedNote) }
    var confirmDelete by remember { mutableStateOf(false) }
    val dirty = mood != savedMood || note.trim() != savedNote
    val focusManager = LocalFocusManager.current
    val currentOnSelectionChange by rememberUpdatedState(onSelectionChange)
    LaunchedEffect(mood) { currentOnSelectionChange(mood) }

    Column(modifier) {
        MoodPicker(selected = mood, onSelect = { mood = it })
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(MAX_NOTE_LENGTH) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.note_label)) },
            placeholder = { Text(stringResource(R.string.note_placeholder)) },
            supportingText = if (note.length > MAX_NOTE_LENGTH - 500) {
                { Text(stringResource(R.string.note_counter, note.length, MAX_NOTE_LENGTH)) }
            } else {
                null
            },
            shape = MaterialTheme.shapes.medium,
            minLines = 3,
            maxLines = 8,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        if (mood == null && note.isNotBlank()) {
            Text(
                text = stringResource(R.string.note_pick_mood),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (entry != null && health != null) {
            HealthSummary(health, Modifier.padding(top = 12.dp))
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (entry != null) {
                TextButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.delete)) }
            }
            Button(
                onClick = {
                    focusManager.clearFocus()
                    mood?.let { onSave(it, note) }
                },
                enabled = mood != null && dirty,
            ) {
                Text(stringResource(if (entry == null) R.string.save else R.string.update))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** "Today", "Yesterday" or the full date, in the app's language. */
@Composable
fun dayTitle(date: LocalDate, today: LocalDate): String {
    val locale = currentLocale()
    return when (date.relativeLabel(today)) {
        RelativeDay.TODAY -> stringResource(R.string.relative_today)
        RelativeDay.YESTERDAY -> stringResource(R.string.relative_yesterday)
        RelativeDay.OTHER -> date.formatLong(today, locale)
    }
}

/** Bottom sheet to fill in or edit any past day from the calendar, tinted with the chosen mood. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayEditorSheet(
    date: LocalDate,
    today: LocalDate,
    entry: MoodEntry?,
    health: HealthDay?,
    onSave: (Mood, String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var preview by remember(entry) { mutableStateOf(entry?.moodOrNull) }
    val closeAfter: (() -> Unit) -> Unit = { action ->
        action()
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MoodThemeValues.surfaces.card,
    ) {
        Column(
            Modifier
                .background(moodCardBrush(preview))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 24.dp),
        ) {
            Text(dayTitle(date, today), style = MaterialTheme.typography.headlineSmall)
            if (date.relativeLabel(today) != RelativeDay.OTHER) {
                Text(
                    text = date.formatLong(today, currentLocale()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(20.dp))
            MoodEditor(
                entry = entry,
                onSave = { mood, note -> closeAfter { onSave(mood, note) } },
                onDelete = { closeAfter(onDelete) },
                health = health,
                onSelectionChange = { preview = it },
            )
        }
    }
}
