package fr.moodtracker.ui.stats

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.moodtracker.R
import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import fr.moodtracker.data.MoodStats
import fr.moodtracker.data.bestStreak
import fr.moodtracker.data.computeStats
import fr.moodtracker.data.currentStreak
import fr.moodtracker.data.date
import fr.moodtracker.data.moodForAverage
import fr.moodtracker.data.moodOrNull
import fr.moodtracker.ui.components.MoodCard
import fr.moodtracker.ui.components.MoodLegend
import fr.moodtracker.ui.components.moodCardBrush
import fr.moodtracker.ui.currentLocale
import fr.moodtracker.ui.monthInitials
import fr.moodtracker.ui.theme.MoodThemeValues
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

private enum class StatsPeriod(val labelRes: Int) {
    Days30(R.string.period_30_days),
    Year(R.string.period_year),
    All(R.string.period_all),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    today: LocalDate,
    entries: Map<Long, MoodEntry>,
    contentPadding: PaddingValues,
) {
    val resources = LocalContext.current.resources
    val locale = currentLocale()
    var period by rememberSaveable { mutableStateOf(StatsPeriod.Days30) }
    var pixelsYear by rememberSaveable { mutableIntStateOf(today.year) }

    val filtered = remember(entries, period, today) {
        val all = entries.values
        when (period) {
            StatsPeriod.Days30 -> {
                val range = today.minusDays(29).toEpochDay()..today.toEpochDay()
                all.filter { it.epochDay in range }
            }
            StatsPeriod.Year -> all.filter { it.date.year == today.year }
            StatsPeriod.All -> all.toList()
        }
    }
    val stats = remember(filtered) { computeStats(filtered) }
    val streak = remember(entries, today) { currentStreak(entries.keys, today) }
    val best = remember(entries) { bestStreak(entries.keys) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                StatsPeriod.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = period == item,
                        onClick = { period = item },
                        shape = SegmentedButtonDefaults.itemShape(index, StatsPeriod.entries.size),
                    ) { Text(stringResource(item.labelRes), maxLines = 1) }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    title = stringResource(R.string.stat_days_logged),
                    value = stats.count.toString(),
                    subtitle = if (period == StatsPeriod.Days30) stringResource(R.string.stat_out_of_30) else null,
                    icon = R.drawable.ic_calendar_month,
                    modifier = Modifier.weight(1f),
                )
                val average = stats.average
                if (average == null) {
                    StatCard(title = stringResource(R.string.stat_average), value = "-", modifier = Modifier.weight(1f))
                } else {
                    val mood = moodForAverage(average)
                    StatCard(
                        title = stringResource(R.string.stat_average),
                        value = String.format(locale, "%.1f", average),
                        subtitle = stringResource(mood.labelRes),
                        icon = mood.iconFilled,
                        iconTint = mood.color,
                        brush = moodCardBrush(mood),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    title = stringResource(R.string.stat_current_streak),
                    value = streak.toString(),
                    subtitle = resources.getQuantityString(R.plurals.streak_unit, streak),
                    icon = R.drawable.ic_local_fire_department,
                    iconTint = Mood.BAD.color,
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    title = stringResource(R.string.stat_best_streak),
                    value = best.toString(),
                    subtitle = resources.getQuantityString(R.plurals.days_unit, best),
                    icon = R.drawable.ic_local_fire_department,
                    iconTint = Mood.VERY_BAD.color,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item { DistributionCard(stats) }
        item {
            YearInPixelsCard(
                year = pixelsYear,
                today = today,
                entries = entries,
                onYearChange = { pixelsYear = it },
            )
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes icon: Int? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    brush: Brush? = null,
) {
    MoodCard(modifier = modifier, brush = brush, contentPadding = PaddingValues(18.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
        Text(
            text = subtitle.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun DistributionCard(stats: MoodStats) {
    MoodCard {
        Text(stringResource(R.string.breakdown), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        if (stats.count == 0) {
            Text(
                text = stringResource(R.string.no_data_period),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Mood.entries.reversed().forEach { mood ->
                val count = stats.distribution[mood] ?: 0
                val fraction by animateFloatAsState(count.toFloat() / stats.count, label = "share")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    Icon(
                        painter = painterResource(mood.iconFilled),
                        contentDescription = null,
                        tint = mood.color,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(mood.labelRes), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(76.dp))
                    Box(
                        Modifier
                            .weight(1f)
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .clip(CircleShape)
                                .background(mood.color),
                        )
                    }
                    Text(
                        text = stringResource(R.string.percent, (count * 100f / stats.count).roundToInt()),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(48.dp),
                    )
                }
            }
        }
    }
}

/** One small square per day of the year, coloured by mood: 12 columns (months) x 31 rows (days). */
@Composable
private fun YearInPixelsCard(
    year: Int,
    today: LocalDate,
    entries: Map<Long, MoodEntry>,
    onYearChange: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val emptyDay = colors.surfaceContainerHighest
    val futureDay = if (MoodThemeValues.surfaces.isDark) colors.surfaceContainerHigh else colors.surfaceContainer
    val dayLabelStyle = TextStyle(fontSize = 8.sp, lineHeight = 9.sp, color = colors.onSurfaceVariant)
    MoodCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.year_in_pixels), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { onYearChange(year - 1) }) {
                Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = stringResource(R.string.previous_year))
            }
            Text(year.toString(), style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = { onYearChange(year + 1) }, enabled = year < today.year) {
                Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = stringResource(R.string.next_year))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row {
            Spacer(Modifier.width(18.dp))
            monthInitials(currentLocale()).forEach { initial ->
                Text(
                    text = initial,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        for (day in 1..31) {
            Row(Modifier.height(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (day == 1 || day % 5 == 0) day.toString() else "",
                    style = dayLabelStyle,
                    modifier = Modifier.width(18.dp),
                )
                for (month in 1..12) {
                    val yearMonth = YearMonth.of(year, month)
                    val color = if (day > yearMonth.lengthOfMonth()) {
                        Color.Transparent
                    } else {
                        val date = yearMonth.atDay(day)
                        entries[date.toEpochDay()]?.moodOrNull?.color
                            ?: if (date.isAfter(today)) futureDay else emptyDay
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(1.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(color),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        MoodLegend()
    }
}
