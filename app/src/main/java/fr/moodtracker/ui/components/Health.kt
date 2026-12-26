package fr.moodtracker.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import fr.moodtracker.R
import fr.moodtracker.health.HealthConnect
import fr.moodtracker.health.HealthDay
import fr.moodtracker.ui.currentLocale
import java.text.NumberFormat
import java.time.LocalDate

/** Sleep, steps and exercise of a logged day, side by side; a dash where there is no data. */
@Composable
fun HealthSummary(health: HealthDay, modifier: Modifier = Modifier) {
    val steps = health.steps?.let { NumberFormat.getIntegerInstance(currentLocale()).format(it) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f), MaterialTheme.shapes.medium)
            .padding(vertical = 12.dp)
            .height(IntrinsicSize.Min),
    ) {
        val cell = Modifier.weight(1f)
        HealthValue(health.sleepMinutes?.let { durationText(it) }, R.string.health_sleep, R.drawable.ic_bedtime, cell)
        VerticalDivider()
        HealthValue(steps, R.string.health_steps, R.drawable.ic_steps, cell)
        VerticalDivider()
        HealthValue(health.exerciseMinutes?.let { durationText(it) }, R.string.health_exercise, R.drawable.ic_exercise, cell)
    }
}

@Composable
private fun HealthValue(value: String?, @StringRes label: Int, @DrawableRes icon: Int, modifier: Modifier) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val noData = stringResource(R.string.health_no_data)
    Column(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value ?: "–",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            color = if (value == null) secondary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = if (value == null) Modifier.semantics { contentDescription = noData } else Modifier,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = secondary, modifier = Modifier.size(16.dp))
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.labelMedium,
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** "45 min" or "7 h 05". */
@Composable
private fun durationText(minutes: Long): String =
    if (minutes < 60) {
        stringResource(R.string.duration_minutes, minutes)
    } else {
        stringResource(R.string.duration_hours_minutes, minutes / 60, minutes % 60)
    }

/**
 * Health data of [date] while [shown], read again each time the app comes back to the foreground.
 * Null when hidden, not read yet, or when Health Connect gives no access.
 */
@Composable
fun rememberHealthDay(date: LocalDate, shown: Boolean): HealthDay? {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var health by remember(date, shown) { mutableStateOf<HealthDay?>(null) }
    LaunchedEffect(date, shown, lifecycle) {
        if (shown) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { health = HealthConnect.read(context, date) }
    }
    return health
}

/** Whether the app may read health data (assumed until checked), refreshed each time it comes back to the foreground. */
@Composable
fun rememberHealthAccess(): Boolean {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var granted by remember { mutableStateOf(true) }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { granted = HealthConnect.canRead(context) }
    }
    return granted
}

/**
 * Returns an action that asks for access to health data, or opens Health Connect when Android will
 * no longer show the permission dialog. Requires [HealthConnect.isAvailable].
 */
@Composable
fun rememberEnableHealth(onEnabled: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnEnabled by rememberUpdatedState(onEnabled)
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        if (HealthConnect.canRead(granted)) {
            currentOnEnabled()
        } else if (!context.canAskAgain(HealthConnect.permissionsToRequest(context).first())) {
            HealthConnect.open(context)
        }
    }
    return { launcher.launch(HealthConnect.permissionsToRequest(context)) }
}
