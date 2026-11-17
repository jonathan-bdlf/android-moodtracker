package fr.moodtracker.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Why a restored file was refused. The UI turns [reason] and [detail] into a translated message. */
class BackupFormatException(val reason: Reason, val detail: String = "") :
    IllegalArgumentException("$reason $detail".trim()) {
    enum class Reason {
        NOT_JSON, NOT_A_BACKUP, NEWER_VERSION, NO_ENTRIES, TOO_MANY_ENTRIES, BAD_ENTRY,
        BAD_MOOD, BAD_DATE, DATE_OUT_OF_RANGE, NOTE_TOO_LONG, FILE_TOO_LARGE,
    }
}

/**
 * JSON format used by the manual export / restore (the file can live on Google Drive).
 *
 * A restored file is untrusted input (it may be corrupted or crafted), so decoding validates
 * everything and caps sizes before anything reaches the database.
 */
object BackupCodec {
    private const val FORMAT = "moodtracker-backup"
    private const val VERSION = 1

    /** Far above a real backup (ten years of daily notes is around 1 MB), low enough to never exhaust memory. */
    const val MAX_FILE_BYTES = 10 * 1024 * 1024

    /** About a century of days. */
    const val MAX_ENTRIES = 40_000

    private val OLDEST_DATE: LocalDate = LocalDate.of(1900, 1, 1)

    fun encode(entries: List<MoodEntry>): String {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("date", LocalDate.ofEpochDay(entry.epochDay).toString())
                    .put("mood", entry.mood)
                    .put("note", entry.note)
                    .put("updatedAt", entry.updatedAt),
            )
        }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("exportedAt", Instant.now().toString())
            .put("entries", array)
            .toString(2)
    }

    /** Reads a backup file as UTF-8, refusing anything larger than [MAX_FILE_BYTES]. */
    fun readText(input: InputStream): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            check(total <= MAX_FILE_BYTES, BackupFormatException.Reason.FILE_TOO_LARGE)
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /**
     * @param today used to reject dates in the future (one day of slack for time zones).
     * @throws BackupFormatException if the file is not a valid backup.
     */
    fun decode(json: String, today: LocalDate = LocalDate.now()): List<MoodEntry> {
        val root = runCatching { JSONObject(json) }
            .getOrElse { throw BackupFormatException(BackupFormatException.Reason.NOT_JSON) }
        check(root.optString("format") == FORMAT, BackupFormatException.Reason.NOT_A_BACKUP)
        check(root.optInt("version", VERSION) <= VERSION, BackupFormatException.Reason.NEWER_VERSION)
        val array = root.optJSONArray("entries")
            ?: throw BackupFormatException(BackupFormatException.Reason.NO_ENTRIES)
        check(array.length() <= MAX_ENTRIES, BackupFormatException.Reason.TOO_MANY_ENTRIES)
        val latest = today.plusDays(1)
        return (0 until array.length()).map { index ->
            val item = array.optJSONObject(index)
                ?: throw BackupFormatException(BackupFormatException.Reason.BAD_ENTRY, "${index + 1}")
            val mood = item.optInt("mood", -1)
            check(Mood.fromLevel(mood) != null, BackupFormatException.Reason.BAD_MOOD, "$mood")
            val rawDate = item.optString("date")
            val date = try {
                LocalDate.parse(rawDate)
            } catch (e: DateTimeParseException) {
                throw BackupFormatException(BackupFormatException.Reason.BAD_DATE, rawDate.take(20))
            }
            check(
                !date.isBefore(OLDEST_DATE) && !date.isAfter(latest),
                BackupFormatException.Reason.DATE_OUT_OF_RANGE,
                "$date",
            )
            val note = item.optString("note", "")
            check(note.length <= MAX_NOTE_LENGTH, BackupFormatException.Reason.NOTE_TOO_LONG, "$date")
            MoodEntry(
                epochDay = date.toEpochDay(),
                mood = mood,
                note = note,
                updatedAt = item.optLong("updatedAt", System.currentTimeMillis()),
            )
        }
    }

    private fun check(condition: Boolean, reason: BackupFormatException.Reason, detail: String = "") {
        if (!condition) throw BackupFormatException(reason, detail)
    }
}
