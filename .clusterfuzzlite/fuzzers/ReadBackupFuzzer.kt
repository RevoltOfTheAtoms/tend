import app.tend.data.BackupException
import app.tend.data.readBackup
import app.tend.data.writeBackup
import app.tend.model.Limits
import com.code_intelligence.jazzer.api.FuzzedDataProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * "Restore from a copy" opens any file someone picks. It must refuse it in plain words or return values Tend can
 * use, never crash, and never write outside its own photo folder or leave a photo there that nobody uses.
 */
object ReadBackupFuzzer {
    private val photos: File = Files.createTempDirectory("photos").toFile()

    @JvmStatic
    fun fuzzerTestOneInput(data: FuzzedDataProvider) {
        val file = when (data.consumeInt(0, 2)) {
            0 -> data.consumeRemainingAsBytes() // any file at all
            1 -> zipOf(data.consumeString(40) to data.consumeBytes(20), "tend.json" to data.consumeRemainingAsString().toByteArray())
            else -> { // the shape of a real copy, with any values in it
                val photo = data.consumeString(20)
                val json = JSONObject().put("format", 1).put("profile", row(data, photo))
                listOf("tasks", "done", "notes", "people").forEach { json.put(it, JSONArray(List(data.consumeInt(0, 3)) { row(data, photo) })) }
                zipOf("photos/$photo" to data.consumeBytes(20), "photos/unused.img" to ByteArray(1), "tend.json" to json.toString().toByteArray())
            }
        }
        var made = 0
        try {
            val copy = readBackup(file.inputStream()) { File(photos, "${made++}.img") }
            copy.tasks.forEach { check(it.id in 1..Int.MAX_VALUE && it.title.isNotEmpty() && it.slot in 0 until Limits.SLOTS) { "bad routine item" } }
            copy.done.forEach { d -> check(copy.tasks.any { it.id == d.taskId }) { "tick without its item" } }
            copy.notes.forEach { check(it.id in 1..Int.MAX_VALUE && it.note.codePointCount(0, it.note.length) <= Limits.NOTE) { "bad note" } }
            copy.people.forEach { check(it.id in 1..Int.MAX_VALUE && it.name.isNotEmpty()) { "bad person" } }
            val used = copy.people.mapNotNull { it.photoPath }.toSet()
            check(photos.listFiles()!!.map { it.absolutePath }.toSet() == used) { "photos on the phone aren't the ones in use" }

            // What was read can be saved and read again, and comes back the same.
            val again = ByteArrayOutputStream().also { writeBackup(copy, "fuzz", it) }.toByteArray()
            val back = readBackup(again.inputStream()) { File(photos, "${made++}.img") }
            check(back.tasks == copy.tasks && back.notes == copy.notes && back.done == copy.done) { "changed by saving again" }
        } catch (e: BackupException) {
            check(!e.message.isNullOrBlank()) { "refused without saying why" }
            check(photos.listFiles()!!.isEmpty()) { "refused, but left a photo behind" }
        } finally {
            photos.listFiles()!!.forEach { it.delete() }
        }
    }

    private val FIELDS = listOf(
        "id", "title", "icon", "slot", "minute", "task", "day", "category", "note", "at", "name", "relation", "story", "photo", "type", "theme", "region",
    )

    /** Every field a copy can have, each with a value of any kind or left out. */
    private fun row(data: FuzzedDataProvider, photo: String) = JSONObject().also { o ->
        FIELDS.forEach { field ->
            when (data.consumeInt(0, 6)) {
                0 -> o.put(field, data.consumeLong())
                1 -> o.put(field, data.consumeInt(0, 3))
                2 -> o.put(field, data.consumeString(60))
                3 -> o.put(field, "photos/$photo")
                4 -> o.put(field, "2026-12-15")
                5 -> o.put(field, JSONObject.NULL)
            }
        }
    }

    private fun zipOf(vararg entries: Pair<String, ByteArray>): ByteArray = ByteArrayOutputStream().also { out ->
        ZipOutputStream(out).use { zip ->
            entries.distinctBy { it.first }.forEach { (name, bytes) -> zip.putNextEntry(ZipEntry(name)); zip.write(bytes); zip.closeEntry() }
        }
    }.toByteArray()
}
