package fr.moodtracker.health

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.pm.PackageManager
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.datatypes.DataOrigin
import android.os.OutcomeReceiver
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import fr.moodtracker.MainActivity
import fr.moodtracker.R
import fr.moodtracker.container
import fr.moodtracker.data.Mood
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/** Reads sample records from the real Health Connect, built into Android 14+. */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 34)
class HealthConnectReadTest {
    // Health Connect only answers an app that is in the foreground.
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val client by lazy { HealthConnectClient.getOrCreate(context) }
    private val day = LocalDate.now().minusDays(2)
    private val recordTypes = listOf(SleepSessionRecord::class, StepsRecord::class, ExerciseSessionRecord::class)

    @Before
    fun startEmpty() = runBlocking {
        for (type in listOf("SLEEP", "STEPS", "EXERCISE")) {
            for (access in listOf("READ", "WRITE")) {
                instrumentation.uiAutomation.grantRuntimePermission(context.packageName, "android.permission.health.${access}_$type")
            }
        }
        countAppInTotals()
        context.container.settings.setBiometricLock(false)
        clear()
    }

    /**
     * Totals only count the apps in Health Connect's priority lists. Its permission screen adds an app
     * there, but a permission granted by a test does not: use the system API, with the shell's rights.
     */
    private fun countAppInTotals() {
        val manager = context.getSystemService(HealthConnectManager::class.java)
        val requestClass = Class.forName("android.health.connect.UpdateDataOriginPriorityOrderRequest")
        val categories = Class.forName("android.health.connect.HealthDataCategory")
        val update = HealthConnectManager::class.java.getMethod(
            "updateDataOriginPriorityOrder", requestClass, Executor::class.java, OutcomeReceiver::class.java,
        )
        val app = DataOrigin.Builder().setPackageName(context.packageName).build()
        instrumentation.uiAutomation.adoptShellPermissionIdentity("android.permission.MANAGE_HEALTH_DATA")
        try {
            for (category in listOf("ACTIVITY", "SLEEP")) {
                val request = requestClass.getConstructor(List::class.java, Int::class.javaPrimitiveType)
                    .newInstance(listOf(app), categories.getField(category).getInt(null))
                val done = CompletableFuture<Unit>()
                val receiver = object : OutcomeReceiver<Void?, HealthConnectException> {
                    override fun onResult(result: Void?) { done.complete(Unit) }
                    override fun onError(error: HealthConnectException) { done.completeExceptionally(error) }
                }
                update.invoke(manager, request, Executor { it.run() }, receiver)
                done.get(10, TimeUnit.SECONDS)
            }
        } finally {
            instrumentation.uiAutomation.dropShellPermissionIdentity()
        }
    }

    @After
    fun clear() = runBlocking {
        val window = TimeRangeFilter.between(day.minusDays(3).atStartOfDay(), day.plusDays(3).atStartOfDay())
        recordTypes.forEach { client.deleteRecords(it, window) }
        context.container.settings.setShowHealth(false)
        context.container.moods.delete(day)
    }

    private fun LocalDateTime.instant(): Instant = atZone(ZoneId.systemDefault()).toInstant()
    private fun LocalDateTime.offset() = ZoneId.systemDefault().rules.getOffset(this)

    private fun sleep(start: LocalDateTime, end: LocalDateTime): Record = SleepSessionRecord(
        startTime = start.instant(), startZoneOffset = start.offset(),
        endTime = end.instant(), endZoneOffset = end.offset(),
        metadata = Metadata.manualEntry(),
    )

    private fun steps(start: LocalDateTime, end: LocalDateTime, count: Long): Record = StepsRecord(
        startTime = start.instant(), startZoneOffset = start.offset(),
        endTime = end.instant(), endZoneOffset = end.offset(),
        count = count, metadata = Metadata.manualEntry(),
    )

    private fun exercise(start: LocalDateTime, end: LocalDateTime): Record = ExerciseSessionRecord(
        startTime = start.instant(), startZoneOffset = start.offset(),
        endTime = end.instant(), endZoneOffset = end.offset(),
        metadata = Metadata.manualEntry(), exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
    )

    private fun writeSamples() = runBlocking {
        client.insertRecords(
            listOf(
                sleep(day.minusDays(1).atTime(23, 10), day.atTime(6, 30)), // the night before: 7 h 20
                sleep(day.atTime(23, 0), day.plusDays(1).atTime(6, 0)), // the next night: counts for the next day
                steps(day.atTime(9, 0), day.atTime(10, 0), 8000),
                steps(day.atTime(20, 0), day.atTime(21, 0), 412),
                steps(day.plusDays(1).atTime(9, 0), day.plusDays(1).atTime(10, 0), 50),
                exercise(day.atTime(9, 0), day.atTime(9, 45)),
            ),
        )
    }

    @Test
    fun totalsCoverTheDayAndTheNightBefore() = runBlocking {
        writeSamples()
        assertEquals(HealthDay(sleepMinutes = 440, steps = 8412, exerciseMinutes = 45), HealthConnect.read(context, day))
        assertEquals(HealthDay(sleepMinutes = 420, steps = 50, exerciseMinutes = null), HealthConnect.read(context, day.plusDays(1)))
    }

    @Test
    fun allStepsOfABusyDayAreRead() = runBlocking {
        // More records than one page of results (1000).
        client.insertRecords(List(1_000) { steps(day.atStartOfDay().plusMinutes(it.toLong()), day.atStartOfDay().plusMinutes(it + 1L), 1) })
        client.insertRecords(List(200) { steps(day.atTime(20, 0).plusMinutes(it.toLong()), day.atTime(20, 1).plusMinutes(it.toLong()), 1) })
        assertEquals(1_200L, HealthConnect.read(context, day)?.steps)
    }

    @Test
    fun aDayWithoutRecordsHasNoValues() = runBlocking {
        assertEquals(HealthDay(), HealthConnect.read(context, day))
    }

    @Test
    fun aLoggedDayShowsTheDataOnlyOnceTurnedOn() {
        writeSamples()
        runBlocking { context.container.moods.save(day, Mood.GOOD, "") }
        val sleep = context.getString(R.string.duration_hours_minutes, 7, 20)
        // Opens the day's sheet from "Last few days".
        compose.onNodeWithText(day.dayOfMonth.toString()).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.update)).assertExists()
        compose.onNodeWithText(sleep).assertDoesNotExist()
        runBlocking { context.container.settings.setShowHealth(true) }
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(sleep).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** The link to the app's own page is reserved to the system and crashed the app. */
    @Test
    fun healthConnectOpensFromTheApp() {
        HealthConnect.open(context)
        instrumentation.uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
    }

    @Test
    fun theAppCannotUseTheInternet() {
        val requested = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            .requestedPermissions.orEmpty()
        assertFalse(Manifest.permission.INTERNET in requested)
    }
}
