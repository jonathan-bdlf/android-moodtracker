package fr.moodtracker.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.moodtracker.R
import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import fr.moodtracker.data.OnMoodColor
import fr.moodtracker.data.currentStreak
import fr.moodtracker.data.moodOrNull
import fr.moodtracker.health.HealthDay
import fr.moodtracker.ui.components.MoodCard
import fr.moodtracker.ui.components.MoodEditor
import fr.moodtracker.ui.components.moodCardBrush
import fr.moodtracker.ui.components.rememberEnableNotifications
import fr.moodtracker.ui.components.rememberNotificationsEnabled
import fr.moodtracker.ui.currentLocale
import fr.moodtracker.ui.formatLong
import java.time.LocalDate
import java.time.format.TextStyle

@Composable
fun TodayScreen(
    today: LocalDate,
    entries: Map<Long, MoodEntry>,
    reminderEnabled: Boolean,
    contentPadding: PaddingValues,
    onSave: (Mood, String) -> Unit,
    onDelete: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    health: HealthDay? = null,
) {
    val entry = entries[today.toEpochDay()]
    val streak = remember(entries, today) { currentStreak(entries.keys, today) }
    val notificationsEnabled = rememberNotificationsEnabled()
    val enableNotifications = rememberEnableNotifications()
    var preview by remember(entry) { mutableStateOf(entry?.moodOrNull) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .consumeWindowInsets(contentPadding)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = today.formatLong(today, currentLocale()),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
        MoodCard(brush = moodCardBrush(preview)) {
            Text(
                text = stringResource(if (entry == null) R.string.today_question else R.string.today_logged),
                style = MaterialTheme.typography.titleLarge,
            )
            if (streak > 1) {
                Spacer(Modifier.height(10.dp))
                StreakBadge(streak)
            }
            Spacer(Modifier.height(16.dp))
            MoodEditor(
                entry = entry,
                onSave = onSave,
                onDelete = onDelete,
                health = health,
                onSelectionChange = { preview = it },
            )
        }
        if (reminderEnabled && !notificationsEnabled) {
            NotificationsOffCard(onEnable = enableNotifications)
        }
        MoodCard {
            LastDays(today = today, entries = entries, onDayClick = onDayClick)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun StreakBadge(streak: Int) {
    val resources = LocalContext.current.resources
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_local_fire_department),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = resources.getQuantityString(R.plurals.streak_badge, streak, streak),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun NotificationsOffCard(onEnable: () -> Unit) {
    MoodCard(contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 8.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_notifications),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.notifications_off_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.notifications_off_text), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onEnable, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.turn_on))
                }
            }
        }
    }
}

/** The last seven days, to spot and fill a forgotten day quickly. */
@Composable
private fun LastDays(today: LocalDate, entries: Map<Long, MoodEntry>, onDayClick: (LocalDate) -> Unit) {
    val locale = currentLocale()
    Text(stringResource(R.string.last_days), style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (offset in 6 downTo 0) {
            val day = today.minusDays(offset.toLong())
            val mood = entries[day.toEpochDay()]?.moodOrNull
            val isToday = offset == 0
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onDayClick(day) }
                    .padding(4.dp),
            ) {
                Text(
                    text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale).uppercase(locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(mood?.color ?: MaterialTheme.colorScheme.surfaceContainerHighest)
                        .then(
                            if (isToday) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isToday) FontWeight.Bold else null,
                        color = if (mood != null) OnMoodColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
