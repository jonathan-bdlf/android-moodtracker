package fr.moodtracker.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.moodtracker.R
import fr.moodtracker.data.MoodEntry
import fr.moodtracker.data.OnMoodColor
import fr.moodtracker.data.date
import fr.moodtracker.data.moodOrNull
import fr.moodtracker.ui.components.MoodCard
import fr.moodtracker.ui.components.MoodLegend
import fr.moodtracker.ui.components.SectionTitle
import fr.moodtracker.ui.components.groupItemShape
import fr.moodtracker.ui.currentLocale
import fr.moodtracker.ui.dayIndexInWeek
import fr.moodtracker.ui.effectiveWeekStart
import fr.moodtracker.ui.formatLong
import fr.moodtracker.ui.formatMonth
import fr.moodtracker.ui.formatShort
import fr.moodtracker.ui.theme.MoodThemeValues
import fr.moodtracker.ui.weekdayInitials
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private const val SWIPE_THRESHOLD = 120f

@Composable
fun CalendarScreen(
    today: LocalDate,
    entries: Map<Long, MoodEntry>,
    contentPadding: PaddingValues,
    onDayClick: (LocalDate) -> Unit,
    weekStart: DayOfWeek? = null,
) {
    val locale = currentLocale()
    val firstDay = effectiveWeekStart(weekStart, locale)
    val currentMonth = YearMonth.from(today)
    var month by rememberSaveable { mutableStateOf(currentMonth) }
    val monthEntries = remember(entries, month) {
        entries.values
            .filter { YearMonth.from(it.date) == month }
            .sortedByDescending { it.epochDay }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
    ) {
        item {
            MoodCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { month = month.minusMonths(1) }) {
                        Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = stringResource(R.string.previous_month))
                    }
                    Text(
                        text = month.formatMonth(locale),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { month = month.plusMonths(1) }, enabled = month < currentMonth) {
                        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = stringResource(R.string.next_month))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    weekdayInitials(locale, firstDay).forEach { initial ->
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                var drag by remember { mutableFloatStateOf(0f) }
                AnimatedContent(
                    targetState = month,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally { width -> if (forward) width else -width } + fadeIn()) togetherWith
                            (slideOutHorizontally { width -> if (forward) -width else width } + fadeOut())
                    },
                    label = "month",
                    modifier = Modifier.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { drag = 0f },
                            onDragEnd = {
                                if (drag > SWIPE_THRESHOLD) {
                                    month = month.minusMonths(1)
                                } else if (drag < -SWIPE_THRESHOLD && month < YearMonth.now()) {
                                    month = month.plusMonths(1)
                                }
                                drag = 0f
                            },
                            onDragCancel = { drag = 0f },
                            onHorizontalDrag = { _, amount -> drag += amount },
                        )
                    },
                ) { shownMonth ->
                    MonthGrid(month = shownMonth, firstDay = firstDay, today = today, entries = entries, onDayClick = onDayClick)
                }
                Spacer(Modifier.height(12.dp))
                MoodLegend()
                if (month != currentMonth) {
                    TextButton(onClick = { month = currentMonth }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.back_to_current_month))
                    }
                }
            }
        }
        item { SectionTitle(stringResource(R.string.month_entries)) }
        if (monthEntries.isEmpty()) {
            item {
                MoodCard {
                    Text(
                        text = stringResource(R.string.month_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        itemsIndexed(monthEntries, key = { _, entry -> entry.epochDay }) { index, entry ->
            EntryRow(
                entry = entry,
                index = index,
                count = monthEntries.size,
                onClick = { onDayClick(entry.date) },
            )
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    firstDay: DayOfWeek,
    today: LocalDate,
    entries: Map<Long, MoodEntry>,
    onDayClick: (LocalDate) -> Unit,
) {
    val offset = dayIndexInWeek(month.atDay(1), firstDay)
    val length = month.lengthOfMonth()
    val rows = (offset + length + 6) / 7
    Column(Modifier.fillMaxWidth()) {
        repeat(rows) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { column ->
                    val day = row * 7 + column - offset + 1
                    if (day in 1..length) {
                        val date = month.atDay(day)
                        DayCell(
                            date = date,
                            entry = entries[date.toEpochDay()],
                            isToday = date == today,
                            isFuture = date.isAfter(today),
                            onClick = { onDayClick(date) },
                        )
                    } else {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(
    date: LocalDate,
    entry: MoodEntry?,
    isToday: Boolean,
    isFuture: Boolean,
    onClick: () -> Unit,
) {
    val mood = entry?.moodOrNull
    val colors = MaterialTheme.colorScheme
    val background = when {
        mood != null -> mood.color
        isFuture -> Color.Transparent
        else -> colors.surfaceContainerHigh
    }
    val description = stringResource(
        R.string.day_cell_description,
        date.formatLong(locale = currentLocale()),
        mood?.let { stringResource(it.labelRes) } ?: stringResource(R.string.day_not_logged),
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .padding(3.dp)
            .clip(CircleShape)
            .background(background)
            .then(if (isToday) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier)
            .clickable(enabled = !isFuture, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else null,
            color = when {
                mood != null -> OnMoodColor
                isFuture -> colors.onSurface.copy(alpha = 0.38f)
                else -> colors.onSurface
            },
        )
        if (entry != null && entry.note.isNotBlank()) {
            // Small dot: this day has a written note.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(4.dp)
                    .background(OnMoodColor.copy(alpha = 0.6f), CircleShape),
            )
        }
    }
}

/** One row of the month's grouped list (One UI style: one rounded block, inset dividers). */
@Composable
private fun EntryRow(entry: MoodEntry, index: Int, count: Int, onClick: () -> Unit) {
    val mood = entry.moodOrNull ?: return
    Column(
        Modifier
            .clip(groupItemShape(index, count))
            .background(MoodThemeValues.surfaces.card)
            .clickable(onClick = onClick),
    ) {
        if (index > 0) HorizontalDivider(Modifier.padding(start = 72.dp, end = 20.dp))
        ListItem(
            headlineContent = { Text(entry.date.formatShort(currentLocale())) },
            supportingContent = if (entry.note.isNotBlank()) {
                { Text(entry.note, maxLines = 3, overflow = TextOverflow.Ellipsis) }
            } else {
                null
            },
            leadingContent = {
                Icon(
                    painter = painterResource(mood.iconFilled),
                    contentDescription = null,
                    tint = mood.color,
                    modifier = Modifier.size(36.dp),
                )
            },
            trailingContent = {
                Text(
                    text = stringResource(mood.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
