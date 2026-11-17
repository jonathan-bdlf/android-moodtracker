package fr.moodtracker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

// Fallback palette for Android 8 to 11, which have no wallpaper-based dynamic colour.
private val LightFallback = lightColorScheme(
    primary = Color(0xFF2E6B5C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB2F0DD),
    onPrimaryContainer = Color(0xFF002019),
    secondary = Color(0xFF4B635B),
    secondaryContainer = Color(0xFFCDE8DD),
    onSecondaryContainer = Color(0xFF07201A),
    tertiary = Color(0xFF416277),
    tertiaryContainer = Color(0xFFC5E7FF),
    onTertiaryContainer = Color(0xFF001E2D),
)

private val DarkFallback = darkColorScheme(
    primary = Color(0xFF96D4C1),
    onPrimary = Color(0xFF00382D),
    primaryContainer = Color(0xFF0F5143),
    onPrimaryContainer = Color(0xFFB2F0DD),
    secondary = Color(0xFFB2CCC2),
    secondaryContainer = Color(0xFF344C44),
    onSecondaryContainer = Color(0xFFCDE8DD),
    tertiary = Color(0xFFA9CBE3),
    tertiaryContainer = Color(0xFF284A5F),
    onTertiaryContainer = Color(0xFFC5E7FF),
)

/**
 * One UI layout colours: content sits in cards on a slightly darker background
 * (light grey with white cards in light mode, near-black with dark grey cards in dark mode).
 */
@Immutable
data class MoodSurfaces(val background: Color, val card: Color, val isDark: Boolean)

private val LocalMoodSurfaces = staticCompositionLocalOf { MoodSurfaces(Color.White, Color.White, isDark = false) }

/** Corner radius of One UI cards. */
val CardShape = RoundedCornerShape(26.dp)

object MoodThemeValues {
    val surfaces: MoodSurfaces
        @Composable get() = LocalMoodSurfaces.current
}

/** Material You: colours come from the wallpaper on Android 12+, fixed fallback before that. */
@Composable
fun MoodTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkFallback
        else -> LightFallback
    }
    val surfaces = if (darkTheme) {
        MoodSurfaces(colorScheme.surfaceContainerLowest, colorScheme.surfaceContainer, isDark = true)
    } else {
        MoodSurfaces(colorScheme.surfaceContainer, colorScheme.surfaceContainerLowest, isDark = false)
    }
    val shapes = Shapes(
        medium = RoundedCornerShape(16.dp),
        large = CardShape,
        extraLarge = RoundedCornerShape(32.dp),
    )
    CompositionLocalProvider(LocalMoodSurfaces provides surfaces) {
        MaterialTheme(colorScheme = colorScheme, shapes = shapes, content = content)
    }
}
