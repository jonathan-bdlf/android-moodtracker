package fr.moodtracker

import android.app.LocaleConfig
import android.app.LocaleManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import fr.moodtracker.data.BackupFormatException
import fr.moodtracker.data.Mood
import fr.moodtracker.ui.backupErrorText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class LocalizationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun res(locale: Locale): Resources {
        val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
        return context.createConfigurationContext(config).resources
    }

    @Test
    fun stringsResolvePerLanguage() {
        assertEquals("Save", res(Locale.US).getString(R.string.save))
        assertEquals("Enregistrer", res(Locale.FRANCE).getString(R.string.save))
        assertEquals("Very good", res(Locale.US).getString(Mood.VERY_GOOD.labelRes))
        assertEquals("Très bien", res(Locale.FRANCE).getString(Mood.VERY_GOOD.labelRes))
    }

    @Test
    fun anUnsupportedLanguageFallsBackToEnglish() {
        assertEquals("Save", res(Locale.GERMANY).getString(R.string.save))
    }

    @Test
    fun pluralsFollowTheLanguage() {
        assertEquals("1 day restored", res(Locale.US).getQuantityString(R.plurals.msg_restored, 1, 1))
        assertEquals("3 jours restaurés", res(Locale.FRANCE).getQuantityString(R.plurals.msg_restored, 3, 3))
    }

    @Test
    fun backupErrorsAreTranslated() {
        val error = BackupFormatException(BackupFormatException.Reason.BAD_MOOD, "7")
        assertEquals("Invalid mood in the file: 7", backupErrorText(res(Locale.US), error))
        assertEquals("Humeur invalide dans le fichier : 7", backupErrorText(res(Locale.FRANCE), error))
        for (reason in BackupFormatException.Reason.entries) {
            for (locale in listOf(Locale.US, Locale.FRANCE)) {
                assertTrue(backupErrorText(res(locale), BackupFormatException(reason, "x")).isNotBlank())
            }
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 33)
    fun androidOffersEnglishAndFrenchInTheAppLanguageSetting() {
        val config = LocaleConfig(context)
        assertEquals(LocaleConfig.STATUS_SUCCESS, config.status)
        val supported = config.supportedLocales!!
        val tags = (0 until supported.size()).map { supported[it].toLanguageTag() }.toSet()
        assertEquals(setOf("en", "fr"), tags)
    }

    /** The "App language" system setting (or this API) switches the whole app, with no restart. */
    @Test
    @SdkSuppress(minSdkVersion = 33)
    fun choosingAnAppLanguageSwitchesTheApp() {
        val localeManager = context.getSystemService(LocaleManager::class.java)
        val previous = localeManager.applicationLocales
        try {
            localeManager.applicationLocales = LocaleList.forLanguageTags("fr")
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { assertEquals("Enregistrer", it.getString(R.string.save)) }
            }
            localeManager.applicationLocales = LocaleList.forLanguageTags("en")
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { assertEquals("Save", it.getString(R.string.save)) }
            }
        } finally {
            localeManager.applicationLocales = previous
        }
    }
}
