package fr.moodtracker.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.moodtracker.R
import fr.moodtracker.ui.calendar.CalendarScreen
import fr.moodtracker.ui.components.DayEditorSheet
import fr.moodtracker.ui.components.rememberHealthDay
import fr.moodtracker.ui.settings.LargeTitleHeight
import fr.moodtracker.ui.settings.SettingsScreen
import fr.moodtracker.ui.stats.StatsScreen
import fr.moodtracker.ui.theme.MoodThemeValues
import fr.moodtracker.ui.today.TodayScreen
import java.time.LocalDate

private enum class Tab(
    @param:StringRes val label: Int,
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val selectedIcon: Int,
) {
    Today(R.string.tab_today, R.string.tab_today, R.drawable.ic_today, R.drawable.ic_today_fill),
    Calendar(R.string.tab_calendar, R.string.tab_calendar, R.drawable.ic_calendar_month, R.drawable.ic_calendar_month_fill),
    Stats(R.string.tab_stats, R.string.title_stats, R.drawable.ic_bar_chart, R.drawable.ic_bar_chart_fill),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodTrackerApp(
    onEnableLock: () -> Unit,
    viewModel: MoodViewModel = viewModel(),
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableStateOf(Tab.Today) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var editingDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    val resources by rememberUpdatedState(LocalContext.current.resources)
    val background = MoodThemeValues.surfaces.background

    // One title bar state per tab, so each tab remembers whether its big title is collapsed.
    val todayBar = rememberTopAppBarState()
    val calendarBar = rememberTopAppBarState()
    val statsBar = rememberTopAppBarState()
    val barState = when (tab) {
        Tab.Today -> todayBar
        Tab.Calendar -> calendarBar
        Tab.Stats -> statsBar
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(barState)

    // The app can stay open past midnight: refresh "today" whenever it comes back to the foreground.
    LifecycleResumeEffect(Unit) {
        today = LocalDate.now()
        onPauseOrDispose { }
    }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message -> snackbarHostState.showSnackbar(message(resources)) }
    }

    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(
            settings = settings,
            snackbarHostState = snackbarHostState,
            onBack = { showSettings = false },
            onReminderEnabledChange = viewModel::setReminderEnabled,
            onReminderTimeChange = viewModel::setReminderTime,
            onEnableLock = onEnableLock,
            onDisableLock = viewModel::disableBiometricLock,
            onWeekStartChange = viewModel::setWeekStart,
            onShowHealthChange = viewModel::setShowHealth,
            onExport = viewModel::exportTo,
            onImport = viewModel::importFrom,
        )
    } else {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = background,
            topBar = {
                LargeTopAppBar(
                    title = { Text(stringResource(tab.title)) },
                    actions = {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.settings))
                        }
                    },
                    expandedHeight = LargeTitleHeight,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = background, scrolledContainerColor = background),
                    scrollBehavior = scrollBehavior,
                )
            },
            bottomBar = {
                NavigationBar(containerColor = background) {
                    Tab.entries.forEach { item ->
                        val selected = tab == item
                        NavigationBarItem(
                            selected = selected,
                            onClick = { tab = item },
                            icon = {
                                Icon(
                                    painterResource(if (selected) item.selectedIcon else item.icon),
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(item.label)) },
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            val loaded = entries
            if (loaded == null) {
                Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Crossfade(targetState = tab, label = "tab") { current ->
                    when (current) {
                        Tab.Today -> TodayScreen(
                            today = today,
                            entries = loaded,
                            reminderEnabled = settings.reminderEnabled,
                            contentPadding = innerPadding,
                            onSave = { mood, note -> viewModel.save(today, mood, note) },
                            onDelete = { viewModel.delete(today) },
                            onDayClick = { day ->
                                if (day != today) editingDay = day.toEpochDay()
                            },
                            health = rememberHealthDay(today, shown = settings.showHealth && today.toEpochDay() in loaded),
                        )
                        Tab.Calendar -> CalendarScreen(
                            today = today,
                            entries = loaded,
                            contentPadding = innerPadding,
                            onDayClick = { day -> editingDay = day.toEpochDay() },
                            weekStart = settings.weekStart,
                        )
                        Tab.Stats -> StatsScreen(
                            today = today,
                            entries = loaded,
                            contentPadding = innerPadding,
                        )
                    }
                }
            }
        }
    }

    val day = editingDay
    if (day != null && entries != null) {
        val date = LocalDate.ofEpochDay(day)
        val entry = entries?.get(day)
        DayEditorSheet(
            date = date,
            today = today,
            entry = entry,
            health = rememberHealthDay(date, shown = settings.showHealth && entry != null),
            onSave = { mood, note -> viewModel.save(date, mood, note) },
            onDelete = { viewModel.delete(date) },
            onDismiss = { editingDay = null },
        )
    }
}
