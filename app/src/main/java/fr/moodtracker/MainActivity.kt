package fr.moodtracker

import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.glance.appwidget.updateAll
import fr.moodtracker.widget.MoodWidget
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import fr.moodtracker.data.Settings
import fr.moodtracker.security.BiometricLock
import fr.moodtracker.ui.LockScreen
import fr.moodtracker.ui.MoodTrackerApp
import fr.moodtracker.ui.theme.MoodTheme
import kotlinx.coroutines.launch

/**
 * Lock state lives in a ViewModel: it survives rotation, but not process death, so a restored
 * process always starts locked.
 */
class LockViewModel : ViewModel() {
    var unlocked by mutableStateOf(false)
    var backgroundedAt = 0L
}

// FragmentActivity (a ComponentActivity) is required by BiometricPrompt.
class MainActivity : FragmentActivity() {
    private val lock by lazy { ViewModelProvider(this)[LockViewModel::class.java] }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val settings by container.settings.settings
                .collectAsStateWithLifecycle(initialValue = null as Settings?)
            MoodTheme {
                val current = settings
                val lockEnabled = current?.biometricLock == true
                // With the lock on, keep the journal out of the recent-apps thumbnail (Android 13+).
                LaunchedEffect(lockEnabled) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        setRecentsScreenshotEnabled(!lockEnabled)
                    }
                }
                when {
                    current == null -> Surface(Modifier.fillMaxSize()) {}
                    current.biometricLock && !lock.unlocked -> LockScreen(onUnlock = ::unlock)
                    else -> MoodTrackerApp(onEnableLock = ::enableLock)
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) lock.backgroundedAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        // Lock again after a real trip to the background; short hops (file picker, permission
        // dialog, the biometric prompt itself) stay under the grace period.
        val away = lock.backgroundedAt
        if (away != 0L && SystemClock.elapsedRealtime() - away > LOCK_GRACE_MS) lock.unlocked = false
        lock.backgroundedAt = 0L
    }

    private fun unlock() {
        BiometricLock.authenticate(this) { lock.unlocked = true }
    }

    /** Turning the lock on asks for authentication first, so nobody locks themselves out by mistake. */
    private fun enableLock() {
        BiometricLock.authenticate(this) {
            lock.unlocked = true
            lifecycleScope.launch {
                container.settings.setBiometricLock(true)
                MoodWidget().updateAll(this@MainActivity) // hide today's mood on the widget
            }
        }
    }

    private companion object {
        const val LOCK_GRACE_MS = 30_000L
    }
}
