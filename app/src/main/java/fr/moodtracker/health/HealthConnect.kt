package fr.moodtracker.health

import android.content.Context
import android.content.Intent
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Health data of one day; null where Health Connect has nothing or may not be read. */
data class HealthDay(
    val sleepMinutes: Long? = null,
    val steps: Long? = null,
    val exerciseMinutes: Long? = null,
)

/** A night belongs to the day it ends on, so a day's sleep runs from 6 pm the day before to 6 pm. */
private val SleepDayStart: LocalTime = LocalTime.of(18, 0)

internal fun sleepWindow(day: LocalDate): Pair<LocalDateTime, LocalDateTime> =
    day.minusDays(1).atTime(SleepDayStart) to day.atTime(SleepDayStart)

internal fun dayWindow(day: LocalDate): Pair<LocalDateTime, LocalDateTime> =
    day.atStartOfDay() to day.plusDays(1).atStartOfDay()

/**
 * Day total from (source app, steps) records. Several apps often count the same steps: the phone in short
 * slices, a watch's app in one record for the day. Keep the fullest count, never mix or add them up.
 */
internal fun stepsOfBestSource(records: List<Pair<String, Long>>): Long? =
    records.groupBy({ it.first }, { it.second }).values.maxOfOrNull { it.sum() }

/** Read-only access to Health Connect. Nothing read here is stored. */
object HealthConnect {
    private val SleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
    private val StepsPermission = HealthPermission.getReadPermission(StepsRecord::class)
    private val ExercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    private val DataPermissions = setOf(SleepPermission, StepsPermission, ExercisePermission)

    fun isAvailable(context: Context): Boolean =
        HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    /** Past data is optional: without it, days over 30 days before the first grant cannot be read. */
    fun permissionsToRequest(context: Context): Set<String> {
        val history = HealthConnectClient.getOrCreate(context).features
            .getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY)
        return if (history == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE) {
            DataPermissions + HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY
        } else {
            DataPermissions
        }
    }

    /** Whether [granted] lets the app read at least one kind of data. */
    fun canRead(granted: Set<String>): Boolean = granted.any { it in DataPermissions }

    suspend fun canRead(context: Context): Boolean = canRead(grantedPermissions(context))

    /** Totals for [day], or null when no kind of data may be read. */
    suspend fun read(context: Context, day: LocalDate): HealthDay? {
        val granted = grantedPermissions(context)
        if (!canRead(granted)) return null

        suspend fun <T : Any> total(
            metric: AggregateMetric<T>,
            permission: String,
            window: Pair<LocalDateTime, LocalDateTime>,
        ): T? {
            if (permission !in granted) return null
            return orNull {
                // Totals count overlapping sessions from several apps only once.
                val request = AggregateRequest(setOf(metric), TimeRangeFilter.between(window.first, window.second))
                HealthConnectClient.getOrCreate(context).aggregate(request)[metric]
            }
        }

        return HealthDay(
            sleepMinutes = total(SleepSessionRecord.SLEEP_DURATION_TOTAL, SleepPermission, sleepWindow(day))
                ?.toMinutes().positiveOrNull(),
            steps = if (StepsPermission in granted) orNull { readSteps(context, day) }.positiveOrNull() else null,
            exerciseMinutes = total(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL, ExercisePermission, dayWindow(day))
                ?.toMinutes().positiveOrNull(),
        )
    }

    /** Read record by record: Health Connect's own total mixes the sources, see [stepsOfBestSource]. */
    private suspend fun readSteps(context: Context, day: LocalDate): Long? {
        val client = HealthConnectClient.getOrCreate(context)
        val (start, end) = dayWindow(day)
        val zone = ZoneId.systemDefault()
        val window = TimeRangeFilter.between(start.atZone(zone).toInstant(), end.atZone(zone).toInstant())
        val records = mutableListOf<Pair<String, Long>>()
        var page: String? = null
        do {
            val response = client.readRecords(ReadRecordsRequest(StepsRecord::class, window, pageToken = page))
            response.records.mapTo(records) { it.metadata.dataOrigin.packageName to it.count }
            page = response.pageToken
        } while (!page.isNullOrEmpty())
        return stepsOfBestSource(records)
    }

    /** Opens Health Connect, where access is managed. Android keeps the direct link to an app's page for itself. */
    fun open(context: Context) {
        val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private suspend fun grantedPermissions(context: Context): Set<String> {
        if (!isAvailable(context)) return emptySet()
        return orNull { HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions() }.orEmpty()
    }

    /** Health Connect can fail at any time (service stopped, permission just revoked, date too old): no data then. */
    private suspend fun <T> orNull(block: suspend () -> T?): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun Long?.positiveOrNull(): Long? = this?.takeIf { it > 0 }
}
