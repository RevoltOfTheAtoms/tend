package app.tend.data

import android.annotation.SuppressLint
import app.tend.model.DementiaType
import app.tend.model.Limits
import app.tend.model.cleanLine
import app.tend.model.cleanText
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilterOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/*
 * A copy of everything in Tend, in one zip file the family keeps: `tend.json` with the rows and settings,
 * and `photos/<n>.img` for People's photos. Raise BACKUP_FORMAT only for a change older versions can't
 * read; they refuse it rather than guess. A copy read back is untrusted input: every value is checked.
 */

const val BACKUP_FORMAT = 1
private const val DATA_ENTRY = "tend.json"
private const val PHOTO_PREFIX = "photos/"
private const val MAX_DATA_BYTES = 50L * 1024 * 1024
private const val MAX_PHOTO_BYTES = 20L * 1024 * 1024 // as People allows when picking one
private const val MAX_ENTRIES = 10_000
private const val KEEP_FREE_BYTES = 200L * 1024 * 1024

data class Backup(
    val profile: Profile,
    val tasks: List<RoutineTask>,
    val done: List<RoutineDone>,
    val notes: List<Observation>,
    /** photoPath here is the photo's entry name in the zip, or null. */
    val people: List<Person>,
    val exportedAt: Long = 0,
    /** Photos named in the copy that it doesn't hold or that can't be shown, so the family hears about it first. */
    val missingPhotos: Int = 0,
)

class BackupException(message: String) : Exception(message)

/** Writes [backup] with each person's photo read from their photoPath, a file on this phone. */
fun writeBackup(backup: Backup, appVersion: String, out: OutputStream) {
    val photoEntries = mutableMapOf<String, File>()
    val people = backup.people.mapIndexed { i, p ->
        val file = p.photoPath?.let(::File)?.takeIf { it.isFile }
        file?.let { photoEntries["$PHOTO_PREFIX$i.img"] = it }
        p.toJson(if (file != null) "$PHOTO_PREFIX$i.img" else null)
    }
    val json = JSONObject()
        .put("format", BACKUP_FORMAT)
        .put("app", appVersion)
        .put("exportedAt", backup.exportedAt)
        .put("profile", backup.profile.toJson())
        .put("tasks", JSONArray(backup.tasks.map { it.toJson() }))
        .put("done", JSONArray(backup.done.map { JSONObject().put("task", it.taskId).put("day", it.day) }))
        .put("notes", JSONArray(backup.notes.map { it.toJson() }))
        .put("people", JSONArray(people))
    ZipOutputStream(out).use { zip ->
        zip.putNextEntry(ZipEntry(DATA_ENTRY))
        zip.write(json.toString(1).toByteArray())
        zip.closeEntry()
        photoEntries.forEach { (name, file) ->
            zip.putNextEntry(ZipEntry(name))
            file.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }
}

/**
 * Reads a copy made by [writeBackup]. Photos go into new files from [newPhotoFile], never to a path named
 * in the zip; a person's photoPath is then that file. Throws [BackupException] with words for the family.
 */
fun readBackup(input: InputStream, newPhotoFile: () -> File): Backup {
    var data: String? = null
    val photos = mutableMapOf<String, File>()
    try {
        ZipInputStream(input).use { zip ->
            var count = 0
            while (true) {
                val entry = zip.nextEntry ?: break
                if (++count > MAX_ENTRIES) throw BackupException("This file has too many parts to be a Tend copy.")
                when {
                    entry.name == DATA_ENTRY -> data = String(ByteArrayOutputStream().also { zip.copyCapped(it, MAX_DATA_BYTES) }.toByteArray())
                    entry.name.startsWith(PHOTO_PREFIX) && entry.name !in photos -> {
                        val file = newPhotoFile()
                        photos[entry.name] = file // before writing, so a half-written photo is cleared up too
                        roomyOutput(file).use { zip.copyCapped(it, MAX_PHOTO_BYTES) }
                    }
                }
            }
        }
        val json = JSONObject(data ?: throw BackupException("This isn't a copy saved by Tend."))
        val format = json.optInt("format", -1)
        if (format > BACKUP_FORMAT) throw BackupException("This copy was saved by a newer Tend. Update Tend, then restore it.")
        if (format < 1) throw BackupException("This isn't a copy saved by Tend.")
        val tasks = json.objects("tasks").mapNotNull(::taskFrom).distinctBy { it.id }
        val taskIds = tasks.map { it.id }.toSet()
        val people = json.objects("people").mapNotNull { o -> personFrom(o, photos)?.let { it to !o.isNull("photo") } }.distinctBy { it.first.id }
        return Backup(
            profile = profileFrom(json.optJSONObject("profile") ?: JSONObject()),
            tasks = tasks,
            done = json.objects("done").mapNotNull { doneFrom(it, taskIds) }.distinct(),
            notes = json.objects("notes").mapNotNull(::noteFrom).distinctBy { it.id },
            people = people.map { it.first },
            exportedAt = json.optLong("exportedAt", 0),
            missingPhotos = people.count { (person, hadPhoto) -> hadPhoto && person.photoPath == null },
        ).also { kept -> (photos.values - kept.people.mapNotNull { it.photoPath }.map(::File).toSet()).forEach { it.delete() } }
    } catch (e: Throwable) { // running out of memory on a huge file isn't an Exception, but the photos still have to go
        photos.values.forEach { it.delete() }
        throw when (e) {
            is BackupException -> e
            is Exception, is VirtualMachineError -> BackupException("This file couldn't be read as a Tend copy.")
            else -> e
        }
    }
}

/**
 * Writes to [file] while the phone keeps [keepFree] bytes spare, so opening a huge file, or one made to do harm,
 * can't fill it. There is no fixed limit, which a real copy with many photos might reach.
 */
@SuppressLint("UsableSpace") // the calls lint prefers need the size first, and a copy's isn't known until it is read
fun roomyOutput(file: File, keepFree: Long = KEEP_FREE_BYTES): OutputStream = object : FilterOutputStream(file.outputStream()) {
    override fun write(b: ByteArray, off: Int, len: Int) {
        if (file.usableSpace - len < keepFree) throw BackupException("There isn't enough space on this phone to open this copy.")
        out.write(b, off, len)
    }
}

/** Copies the current entry to [out], refusing more than [max] bytes whatever size the zip claims. */
private fun ZipInputStream.copyCapped(out: OutputStream, max: Long) {
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        val read = read(buffer)
        if (read < 0) return
        total += read
        if (total > max) throw BackupException("Part of this file is too large to be a Tend copy.")
        out.write(buffer, 0, read)
    }
}

private fun JSONObject.objects(key: String): List<JSONObject> =
    optJSONArray(key)?.let { array -> (0 until array.length()).mapNotNull { array.optJSONObject(it) } }.orEmpty()

/** A row's id, or null for one Tend never gives out: after the largest number SQLite has, nothing new could be added. */
private fun JSONObject.rowId(): Long? = optLong("id", 0).takeIf { it in 1..Int.MAX_VALUE }

private fun JSONObject.text(key: String): String = optString(key, "").takeIf { has(key) && !isNull(key) }.orEmpty()

private fun Profile.toJson() = JSONObject()
    .put("name", name).put("type", type.name).put("tutorialSeen", tutorialSeen).put("theme", theme.name)
    .put("eveningCheckIn", eveningCheckIn).put("hideOnLockScreen", hideOnLockScreen).put("region", region)

private inline fun <reified E : Enum<E>> enumOr(name: String, default: E): E =
    runCatching { enumValueOf<E>(name) }.getOrDefault(default)

private fun profileFrom(o: JSONObject) = Profile(
    name = cleanLine(o.text("name"), Limits.LOVED_ONE_NAME),
    type = enumOr(o.text("type"), DementiaType.NOT_SURE),
    onboarded = true,
    tutorialSeen = o.optBoolean("tutorialSeen", true),
    theme = enumOr(o.text("theme"), ThemeMode.SYSTEM),
    eveningCheckIn = o.optBoolean("eveningCheckIn", true),
    hideOnLockScreen = o.optBoolean("hideOnLockScreen", false),
    region = o.text("region"), // CareProfile drops a code it doesn't know
)

private fun RoutineTask.toJson() = JSONObject()
    .put("id", id).put("title", title).put("icon", icon).put("slot", slot).put("minute", minute ?: JSONObject.NULL)

private fun taskFrom(o: JSONObject): RoutineTask? = RoutineTask(
    id = o.rowId() ?: return null,
    title = o.text("title"),
    icon = cleanLine(o.text("icon"), 24), // an icon this version lacks shows as a flower
    slot = o.optInt("slot", 0),
    minute = if (o.isNull("minute")) null else o.optInt("minute", -1),
).sanitized()

private fun doneFrom(o: JSONObject, taskIds: Set<Long>): RoutineDone? {
    val task = o.optLong("task", 0)
    val day = runCatching { LocalDate.parse(o.text("day")) }.getOrNull() ?: return null
    return RoutineDone(task, day.toString()).takeIf { task in taskIds }
}

private fun Observation.toJson() = JSONObject().put("id", id).put("category", category).put("note", note).put("at", at)

/** Keeps a category this version doesn't know: the Log hides it, and a newer Tend can still show it. */
private fun noteFrom(o: JSONObject): Observation? {
    val id = o.rowId() ?: return null
    val category = cleanLine(o.text("category"), 40)
    if (category.isEmpty() || !o.has("at")) return null
    return Observation(id = id, category = category, note = cleanText(o.text("note"), Limits.NOTE), at = o.optLong("at"))
}

private fun Person.toJson(photo: String?) = JSONObject()
    .put("id", id).put("name", name).put("relation", relation).put("story", story).put("photo", photo ?: JSONObject.NULL)

private fun personFrom(o: JSONObject, photos: Map<String, File>): Person? {
    val id = o.rowId() ?: return null
    val photo = if (o.isNull("photo")) null else photos[o.text("photo")]
    return Person(id = id, name = o.text("name"), relation = o.text("relation"), story = o.text("story"), photoPath = null)
        .sanitized(File("/")).copy(photoPath = photo?.absolutePath)
}
