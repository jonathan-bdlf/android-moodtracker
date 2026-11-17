package fr.moodtracker.widget

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import fr.moodtracker.MainActivity
import fr.moodtracker.R
import fr.moodtracker.container
import fr.moodtracker.data.Mood
import fr.moodtracker.data.MoodEntry
import fr.moodtracker.data.moodOrNull
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import androidx.glance.color.ColorProvider as DayNightColorProvider

/** Home-screen widget: five faces, one tap sets today's mood. Uses the wallpaper colours on Android 12+. */
class MoodWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = context.container
        val today = LocalDate.now()
        val initialEntry = container.moods.get(today)
        val initialLock = container.settings.current().biometricLock
        // Created once per session: a new Flow on every recomposition would restart collection.
        val todayEntry = container.moods.observe(today)
        val lockEnabled = container.settings.settings.map { it.biometricLock }
        provideContent {
            val entry by todayEntry.collectAsState(initial = initialEntry)
            val locked by lockEnabled.collectAsState(initial = initialLock)
            GlanceTheme {
                WidgetContent(widgetDisplay(entry, locked))
            }
        }
    }
}

/** What the widget shows: a title (string resource) and the face to highlight. */
internal data class WidgetDisplay(@param:StringRes val titleRes: Int, val highlighted: Mood?)

/**
 * With the app lock on, the widget never reveals today's mood (anyone can see a home screen);
 * it only records a tap. Without the lock it shows the chosen mood.
 */
internal fun widgetDisplay(entry: MoodEntry?, locked: Boolean): WidgetDisplay {
    val mood = entry?.moodOrNull
    return when {
        mood == null -> WidgetDisplay(R.string.widget_prompt, null)
        locked -> WidgetDisplay(R.string.widget_logged_locked, null)
        else -> WidgetDisplay(R.string.widget_today_mood, mood)
    }
}

@Composable
private fun WidgetContent(display: WidgetDisplay) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val selected = display.highlighted
    val title = if (selected != null) {
        context.getString(display.titleRes, context.getString(selected.labelRes).lowercase(locale))
    } else {
        context.getString(display.titleRes)
    }
    // Tinted with today's mood when it may be shown, like the Today card in the app.
    val background = if (selected != null) {
        DayNightColorProvider(
            day = selected.color.copy(alpha = 0.30f).compositeOver(Color(0xFFFDF8FD)),
            night = selected.color.copy(alpha = 0.34f).compositeOver(Color(0xFF1D1B20)),
        )
    } else {
        GlanceTheme.colors.widgetBackground
    }
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(background)
            .cornerRadius(26.dp)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
            modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>()),
        )
        Spacer(GlanceModifier.height(6.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Mood.entries.forEach { mood ->
                val isSelected = mood == selected
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(48.dp)
                        .cornerRadius(24.dp)
                        .clickable(
                            actionRunCallback<SetMoodAction>(
                                actionParametersOf(SetMoodAction.MoodKey to mood.level),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(if (isSelected) mood.iconFilled else mood.icon),
                        contentDescription = context.getString(mood.labelRes),
                        modifier = GlanceModifier.size(if (isSelected) 40.dp else 34.dp),
                        colorFilter = ColorFilter.tint(
                            if (selected == null || isSelected) ColorProvider(mood.color)
                            else GlanceTheme.colors.onSurfaceVariant,
                        ),
                    )
                }
            }
        }
    }
}

/** Runs when a face is tapped on the widget. */
class SetMoodAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val mood = parameters[MoodKey]?.let(Mood::fromLevel) ?: return
        // The repository refreshes every widget instance after the write.
        context.container.moods.setMood(LocalDate.now(), mood)
    }

    companion object {
        val MoodKey = ActionParameters.Key<Int>("mood")
    }
}

class MoodWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MoodWidget()
}
