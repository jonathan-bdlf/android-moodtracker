package fr.moodtracker.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import fr.moodtracker.R
import androidx.lifecycle.compose.LifecycleResumeEffect
import fr.moodtracker.data.Settings
import fr.moodtracker.reminder.ReminderScheduler
import fr.moodtracker.security.BiometricLock
import fr.moodtracker.ui.components.rememberEnableNotifications
import fr.moodtracker.ui.components.rememberNotificationsEnabled
import java.time.LocalDate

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
    onExport: (Uri) -> Unit,
    onImport: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val notificationsEnabled = rememberNotificationsEnabled()
    val enableNotifications = rememberEnableNotifications(onEnabled = { onReminderEnabledChange(true) })
    val lockAvailable = remember { BiometricLock.isAvailable(context) }
    // Refreshed on resume: the user comes back from the system "Alarms & reminders" screen.
    var exactAlarms by remember { mutableStateOf(ReminderScheduler.canScheduleExact(context)) }
    LifecycleResumeEffect(Unit) {
        exactAlarms = ReminderScheduler.canScheduleExact(context)
        onPauseOrDispose { }
    }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(onExport) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> pendingImport = uri }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Réglages") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Retour")
                    }
                },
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
                .padding(bottom = 24.dp),
        ) {
            SectionTitle("Rappel quotidien")
            ListItem(
                headlineContent = { Text("Rappel quotidien") },
                supportingContent = { Text("Une notification si ta journée n'est pas encore notée") },
                leadingContent = { Icon(painterResource(R.drawable.ic_notifications), contentDescription = null) },
                trailingContent = {
                    Switch(
                        checked = settings.reminderEnabled,
                        onCheckedChange = { checked ->
                            if (checked) enableNotifications() else onReminderEnabledChange(false)
                        },
                    )
                },
            )
            ListItem(
                headlineContent = { Text("Heure du rappel") },
                supportingContent = {
                    Text("%02d:%02d".format(settings.reminderHour, settings.reminderMinute))
                },
                leadingContent = { Icon(painterResource(R.drawable.ic_schedule), contentDescription = null) },
                modifier = Modifier.clickable(enabled = settings.reminderEnabled) { showTimePicker = true },
            )
            if (settings.reminderEnabled && !notificationsEnabled) {
                WarningCard(
                    text = "Les notifications sont bloquées pour Moodtracker : le rappel ne s'affichera pas.",
                    action = "Autoriser",
                    onAction = enableNotifications,
                )
            }
            if (settings.reminderEnabled && !exactAlarms) {
                ListItem(
                    headlineContent = { Text("Rappel à l'heure exacte") },
                    supportingContent = {
                        Text("Sans cette autorisation, Android peut décaler le rappel de quelques minutes")
                    },
                    leadingContent = { Icon(painterResource(R.drawable.ic_schedule), contentDescription = null) },
                    trailingContent = { TextButton(onClick = { ReminderScheduler.openExactAlarmSettings(context) }) { Text("Autoriser") } },
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionTitle("Confidentialité")
            ListItem(
                headlineContent = { Text("Verrouillage") },
                supportingContent = {
                    Text(
                        if (lockAvailable) {
                            "Empreinte, visage ou code du téléphone pour ouvrir l'app"
                        } else {
                            "Configure d'abord un code ou une empreinte dans les paramètres du téléphone"
                        },
                    )
                },
                leadingContent = { Icon(painterResource(R.drawable.ic_lock), contentDescription = null) },
                trailingContent = {
                    Switch(
                        checked = settings.biometricLock,
                        enabled = lockAvailable || settings.biometricLock,
                        onCheckedChange = { checked -> if (checked) onEnableLock() else onDisableLock() },
                    )
                },
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionTitle("Sauvegarde")
            InfoCard(
                "Sauvegarde automatique Google : tes données font partie de la sauvegarde Android de ton " +
                    "compte Google et sont restaurées quand tu réinstalles l'app ou changes de téléphone. " +
                    "Vérifie qu'elle est activée dans Paramètres > Google > Sauvegarde.",
            )
            ListItem(
                headlineContent = { Text("Exporter vers Google Drive") },
                supportingContent = {
                    Text("Fichier JSON non chiffré : choisis Drive ou un dossier privé dans le sélecteur")
                },
                leadingContent = { Icon(painterResource(R.drawable.ic_backup), contentDescription = null) },
                modifier = Modifier.clickable { exportLauncher.launch("moodtracker-${LocalDate.now()}.json") },
            )
            ListItem(
                headlineContent = { Text("Restaurer une sauvegarde") },
                supportingContent = { Text("Importe un fichier exporté depuis Drive ou le téléphone") },
                leadingContent = {
                    Icon(painterResource(R.drawable.ic_settings_backup_restore), contentDescription = null)
                },
                modifier = Modifier.clickable {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                },
            )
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
            title = { Text("Restaurer cette sauvegarde ?") },
            text = {
                Text(
                    "Les jours présents dans le fichier remplaceront ceux de l'app. " +
                        "Les autres jours ne sont pas modifiés.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    onImport(uri)
                }) { Text("Restaurer") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("Annuler") }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun InfoCard(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(painterResource(R.drawable.ic_info), contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun WarningCard(text: String, action: String, onAction: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 4.dp)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onAction, modifier = Modifier.align(Alignment.End)) { Text(action) }
        }
    }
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
        title = { Text("Heure du rappel") },
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}
