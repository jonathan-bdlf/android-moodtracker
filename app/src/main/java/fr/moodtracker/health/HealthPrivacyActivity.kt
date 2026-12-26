package fr.moodtracker.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.moodtracker.R
import fr.moodtracker.ui.theme.MoodTheme
import fr.moodtracker.ui.theme.MoodThemeValues

/** How health data is used. Health Connect requires this screen and links to it when asking for access. */
class HealthPrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MoodTheme {
                Surface(Modifier.fillMaxSize(), color = MoodThemeValues.surfaces.background) {
                    Column(
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .safeDrawingPadding()
                            .padding(24.dp),
                    ) {
                        Text(stringResource(R.string.health_privacy_title), style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.health_privacy_text), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
