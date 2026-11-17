package fr.moodtracker.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.time.LocalDate

/** Runs on the device so it uses Android's own org.json, the one the app ships with. */
@RunWith(AndroidJUnit4::class)
class BackupCodecTest {
    private val day = LocalDate.of(2026, 11, 17).toEpochDay()

    @Test
    fun encodeThenDecodeGivesBackTheSameEntries() {
        val entries = listOf(
            MoodEntry(day - 1, 1, "très mal, \"vraiment\"\nsur deux lignes", 123L),
            MoodEntry(day, 5, "", 456L),
        )
        assertEquals(entries, BackupCodec.decode(BackupCodec.encode(entries)))
    }

    @Test
    fun aMissingNoteBecomesEmpty() {
        val json = """{"format":"moodtracker-backup","version":1,"entries":[{"date":"2026-11-17","mood":3}]}"""
        assertEquals("", BackupCodec.decode(json).single().note)
    }

    @Test
    fun rejectsAFileThatIsNotJson() {
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode("pas du json") }
    }

    @Test
    fun rejectsJsonFromAnotherApp() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode("""{"format":"autre","entries":[]}""")
        }
    }

    @Test
    fun rejectsAnUnknownMoodLevel() {
        val json = """{"format":"moodtracker-backup","version":1,"entries":[{"date":"2026-11-17","mood":7}]}"""
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode(json) }
    }

    @Test
    fun rejectsAnInvalidDate() {
        val json = """{"format":"moodtracker-backup","version":1,"entries":[{"date":"2026-13-45","mood":3}]}"""
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode(json) }
    }

    private fun backup(vararg entries: String, version: Int = 1) =
        """{"format":"moodtracker-backup","version":$version,"entries":[${entries.joinToString(",")}]}"""

    private val today = LocalDate.of(2026, 11, 17)

    @Test
    fun rejectsDatesInTheFutureButAllowsOneDayOfSlack() {
        assertEquals(1, BackupCodec.decode(backup("""{"date":"2026-11-18","mood":3}"""), today).size)
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(backup("""{"date":"2026-11-19","mood":3}"""), today)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(backup("""{"date":"1899-12-31","mood":3}"""), today)
        }
    }

    @Test
    fun rejectsANoteLongerThanTheLimit() {
        val ok = "a".repeat(MAX_NOTE_LENGTH)
        assertEquals(ok, BackupCodec.decode(backup("""{"date":"2026-11-17","mood":3,"note":"$ok"}"""), today).single().note)
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(backup("""{"date":"2026-11-17","mood":3,"note":"${ok}b"}"""), today)
        }
    }

    @Test
    fun rejectsABackupFromANewerAppVersion() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(backup("""{"date":"2026-11-17","mood":3}""", version = 2), today)
        }
    }

    @Test
    fun rejectsTooManyEntries() {
        val entry = """{"date":"2026-11-17","mood":3}"""
        val json = backup(*Array(BackupCodec.MAX_ENTRIES + 1) { entry })
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode(json, today) }
    }

    @Test
    fun rejectsEntriesThatAreNotObjects() {
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode(backup("42"), today) }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode("""{"format":"moodtracker-backup","version":1}""", today)
        }
    }

    @Test
    fun eachRefusalCarriesItsReasonForTheTranslatedMessage() {
        fun reasonOf(json: String) =
            (runCatching { BackupCodec.decode(json, today) }.exceptionOrNull() as BackupFormatException).reason
        assertEquals(BackupFormatException.Reason.NOT_JSON, reasonOf("nope"))
        assertEquals(BackupFormatException.Reason.NOT_A_BACKUP, reasonOf("""{"format":"x"}"""))
        assertEquals(BackupFormatException.Reason.NEWER_VERSION, reasonOf(backup(version = 9)))
        assertEquals(BackupFormatException.Reason.BAD_MOOD, reasonOf(backup("""{"date":"2026-11-17","mood":0}""")))
        assertEquals(BackupFormatException.Reason.BAD_DATE, reasonOf(backup("""{"date":"hier","mood":3}""")))
        assertEquals(BackupFormatException.Reason.DATE_OUT_OF_RANGE, reasonOf(backup("""{"date":"2030-01-01","mood":3}""")))
    }

    @Test
    fun readTextKeepsAccentsAndRefusesOversizedFiles() {
        val text = "journée réussie, à refaire"
        assertEquals(text, BackupCodec.readText(ByteArrayInputStream(text.toByteArray(Charsets.UTF_8))))
        val tooBig = ByteArrayInputStream(ByteArray(BackupCodec.MAX_FILE_BYTES + 1))
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.readText(tooBig) }
    }
}
