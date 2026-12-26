package fr.moodtracker.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import fr.moodtracker.R
import fr.moodtracker.data.Settings
import fr.moodtracker.data.WeekStartChoices
import fr.moodtracker.health.HealthConnect
import fr.moodtracker.reminder.ReminderScheduler
import fr.moodtracker.security.BiometricLock
import fr.moodtracker.ui.components.MoodCard
import fr.moodtracker.ui.components.SectionTitle
import fr.moodtracker.ui.components.rememberEnableHealth
import fr.moodtracker.ui.components.rememberEnableNotifications
import fr.moodtracker.ui.components.rememberHealthAccess
import fr.moodtracker.ui.components.rememberNotificationsEnabled
import fr.moodtracker.ui.currentLocale
import fr.moodtracker.ui.effectiveWeekStart
import fr.moodtracker.ui.theme.MoodThemeValues
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.TextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: Settings,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderTimeChange: (hour: Int, minute: Int) -> Unit,
    onEnableLock: () -> Unit,
    onDisableLock: () -> Unit,
    onWeekStartChange: (DayOfWeek) -> Unit,
    onShowHealthChange: (Boolean) -> Unit,
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val background = MoodThemeValues.surfaces.background
    val notificationsEnabled = rememberNotificationsEnabled()
    val enableNotifications = rememberEnableNotifications(onEnabled = { onReminderEnabledChange(true) })
    val healthAccess = rememberHealthAccess()
    val enableHealth = rememberEnableHealth(onEnabled = { onShowHealthChange(true) })
    val lockAvailable = remember { BiometricLock.isAvailable(context) }
    // Refreshed on resume: the user comes back from the system "Alarms & reminders" screen.
    var exactAlarms by remember { mutableStateOf(ReminderScheduler.canScheduleExact(context)) }
    // Health Connect can be installed or updated meanwhile (Android 13 and lower).
    var healthAvailable by remember { mutableStateOf(HealthConnect.isAvailable(context)) }
    // Same for the "next reminder" day, which depends on the time.
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LifecycleResumeEffect(Unit) {
        exactAlarms = ReminderScheduler.canScheduleExact(context)
        now = ZonedDateTime.now()
        healthAvailable = HealthConnect.isAvailable(context)
        onPauseOrDispose { }
    }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(onExport) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> pendingImport = uri }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = background,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                    }
                },
                expandedHeight = LargeTitleHeight,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background, scrolledContainerColor = background),
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SectionTitle(stringResource(R.string.section_reminder))
            SettingsGroup {
                SettingsRow(
                    icon = R.drawable.ic_notifications,
                    title = stringResource(R.string.reminder_switch),
                    subtitle = stringResource(R.string.reminder_switch_desc),
                    trailing = {
                        Switch(
                            checked = settings.reminderEnabled,
                            onCheckedChange = { checked ->
                                if (checked) enableNotifications() else onReminderEnabledChange(false)
                            },
                        )
                    },
                )
                GroupDivider()
                SettingsRow(
                    icon = R.drawable.ic_schedule,
                    title = stringResource(R.string.reminder_time),
                    subtitle = "%02d:%02d".format(settings.reminderHour, settings.reminderMinute),
                    modifier = Modifier.clickable(enabled = settings.reminderEnabled) { showTimePicker = true },
                )
                if (settings.reminderEnabled && !exactAlarms) {
                    GroupDivider()
                    SettingsRow(
                        icon = R.drawable.ic_schedule,
                        title = stringResource(R.string.exact_alarm_title),
                        subtitle = stringResource(R.string.exact_alarm_desc),
                        trailing = {
                            TextButton(onClick = { ReminderScheduler.openExactAlarmSettings(context) }) {
                                Text(stringResource(R.string.allow))
                            }
                        },
                    )
                }
                if (settings.reminderEnabled) {
                    GroupDivider()
                    SettingsRow(
                        icon = R.drawable.ic_schedule,
                        title = stringResource(R.string.next_reminder),
                        subtitle = nextReminderText(settings, now),
                    )
                }
            }
            if (settings.reminderEnabled && !notificationsEnabled) {
                Spacer(Modifier.height(12.dp))
                MoodCard(
                    brush = SolidColor(MaterialTheme.colorScheme.errorContainer),
                    contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 8.dp, bottom = 4.dp),
                ) {
                    Text(stringResource(R.string.notifications_blocked), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = enableNotifications, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(R.string.allow))
                    }
                }
            }

            SectionTitle(stringResource(R.string.section_health))
            SettingsGroup {
                val title = stringResource(R.string.health_switch)
                SettingsRow(
                    icon = R.drawable.ic_exercise,
                    title = title,
                    subtitle = stringResource(if (healthAvailable) R.string.health_switch_desc else R.string.health_unavailable),
                    trailing = {
                        Switch(
                            // Off when access was revoked in Health Connect, so turning it on asks again.
                            checked = settings.showHealth && healthAccess,
                            enabled = healthAvailable,
                            onCheckedChange = { checked -> if (checked) enableHealth() else onShowHealthChange(false) },
                            modifier = Modifier.semantics { contentDescription = title },
                        )
                    },
                )
                if (healthAvailable) {
                    GroupDivider()
                    SettingsRow(
                        icon = R.drawable.ic_lock,
                        title = stringResource(R.string.health_permissions),
                        subtitle = stringResource(R.string.health_permissions_desc),
                        modifier = Modifier.clickable { HealthConnect.open(context) },
                    )
                }
            }

            SectionTitle(stringResource(R.string.section_privacy))
            SettingsGroup {
                SettingsRow(
                    icon = R.drawable.ic_lock,
                    title = stringResource(R.string.lock_title),
                    subtitle = stringResource(if (lockAvailable) R.string.lock_desc else R.string.lock_unavailable),
                    trailing = {
                        Switch(
                            checked = settings.biometricLock,
                            enabled = lockAvailable || settings.biometricLock,
                            onCheckedChange = { checked -> if (checked) onEnableLock() else onDisableLock() },
                        )
                    },
                )
            }

            SectionTitle(stringResource(R.string.section_calendar))
            SettingsGroup {
                val locale = currentLocale()
                val selected = effectiveWeekStart(settings.weekStart, locale)
                ListItem(
                    headlineContent = { Text(stringResource(R.string.week_starts_on)) },
                    supportingContent = {
                        SingleChoiceSegmentedButtonRow(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) {
                            WeekStartChoices.forEachIndexed { index, day ->
                                SegmentedButton(
                                    selected = selected == day,
                                    onClick = { onWeekStartChange(day) },
                                    shape = SegmentedButtonDefaults.itemShape(index, WeekStartChoices.size),
                                ) {
                                    Text(
                                        text = day.getDisplayName(TextStyle.FULL, locale)
                                            .replaceFirstChar { it.titlecase(locale) },
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    },
                    leadingContent = { Icon(painterResource(R.drawable.ic_calendar_month), contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }

            SectionTitle(stringResource(R.string.section_language))
            SettingsGroup {
                val locale = currentLocale()
                val language = locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // Android 13+: per-app language, chosen in the system screen (English or French).
                    SettingsRow(
                        icon = R.drawable.ic_language,
                        title = stringResource(R.string.language_title),
                        subtitle = language,
                        modifier = Modifier.clickable {
                            val intent = Intent(AndroidSettings.ACTION_APP_LOCALE_SETTINGS, "package:${context.packageName}".toUri())
                            context.startActivity(intent)
                        },
                    )
                } else {
                    SettingsRow(
                        icon = R.drawable.ic_language,
                        title = stringResource(R.string.language_title),
                        subtitle = stringResource(R.string.language_follows_phone),
                    )
                }
            }

            SectionTitle(stringResource(R.string.section_backup))
            SettingsGroup {
                SettingsRow(
                    icon = R.drawable.ic_info,
                    title = stringResource(R.string.section_backup),
                    subtitle = stringResource(R.string.backup_info),
                )
                GroupDivider()
                SettingsRow(
                    icon = R.drawable.ic_backup,
                    title = stringResource(R.string.export_title),
                    subtitle = stringResource(R.string.export_desc),
                    modifier = Modifier.clickable { exportLauncher.launch("moodtracker-${LocalDate.now()}.json") },
                )
                GroupDivider()
                SettingsRow(
                    icon = R.drawable.ic_settings_backup_restore,
                    title = stringResource(R.string.import_title),
                    subtitle = stringResource(R.string.import_desc),
                    modifier = Modifier.clickable {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                    },
                )
            }
        }
    }

    if (showTimePicker) {
        ReminderTimeDialog(
            initialHour = settings.reminderHour,
            initialMinute = settings.reminderMinute,
            onConfirm = { hour, minute ->
                showTimePicker = false
                onReminderTimeChange(hour, minute)
            },
            onDismiss = { showTimePicker = false },
        )
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.import_confirm_title)) },
            text = { Text(stringResource(R.string.import_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    onImport(uri)
                }) { Text(stringResource(R.string.restore)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun nextReminderText(settings: Settings, now: ZonedDateTime): String {
    val time = "%02d:%02d".format(settings.reminderHour, settings.reminderMinute)
    val today = ReminderScheduler.nextReminderIsToday(settings.reminderHour, settings.reminderMinute, now)
    return stringResource(if (today) R.string.next_reminder_today else R.string.next_reminder_tomorrow, time)
}

/** Height of the expanded One UI style title area. */
val LargeTitleHeight = 200.dp

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    MoodCard(contentPadding = PaddingValues(vertical = 6.dp), content = content)
}

@Composable
private fun SettingsRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = subtitle?.let { { Text(it) } },
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier,
    )
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(Modifier.padding(start = 56.dp, end = 20.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_time)) },
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
