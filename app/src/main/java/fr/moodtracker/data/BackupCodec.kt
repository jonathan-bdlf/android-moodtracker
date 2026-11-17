package fr.moodtracker.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException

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
            require(total <= MAX_FILE_BYTES) { "Fichier trop volumineux pour une sauvegarde Moodtracker." }
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /**
     * @param today used to reject dates in the future (one day of slack for time zones).
     * @throws IllegalArgumentException with a user-readable message if the file is not a valid backup.
     */
    fun decode(json: String, today: LocalDate = LocalDate.now()): List<MoodEntry> {
        val root = runCatching { JSONObject(json) }
            .getOrElse { throw IllegalArgumentException("Ce fichier n'est pas un JSON valide.") }
        require(root.optString("format") == FORMAT) { "Ce fichier n'est pas une sauvegarde Moodtracker." }
        require(root.optInt("version", VERSION) <= VERSION) {
            "Cette sauvegarde vient d'une version plus récente de l'app."
        }
        val array = root.optJSONArray("entries")
            ?: throw IllegalArgumentException("La sauvegarde ne contient aucune entrée.")
        require(array.length() <= MAX_ENTRIES) { "La sauvegarde contient trop d'entrées." }
        val latest = today.plusDays(1)
        return (0 until array.length()).map { index ->
            val item = array.optJSONObject(index)
                ?: throw IllegalArgumentException("Entrée n° ${index + 1} invalide.")
            val mood = item.optInt("mood", -1)
            require(Mood.fromLevel(mood) != null) { "Humeur invalide dans le fichier : $mood" }
            val date = try {
                LocalDate.parse(item.optString("date"))
            } catch (e: DateTimeParseException) {
                throw IllegalArgumentException("Date invalide dans le fichier : ${item.optString("date").take(20)}")
            }
            require(!date.isBefore(OLDEST_DATE) && !date.isAfter(latest)) { "Date hors limites dans le fichier : $date" }
            val note = item.optString("note", "")
            require(note.length <= MAX_NOTE_LENGTH) { "Note trop longue le $date." }
            MoodEntry(
                epochDay = date.toEpochDay(),
                mood = mood,
                note = note,
                updatedAt = item.optLong("updatedAt", System.currentTimeMillis()),
            )
        }
    }
}
