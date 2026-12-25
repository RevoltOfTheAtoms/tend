package app.tend

import android.app.Application
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import app.tend.data.CareProfile
import app.tend.data.RoutineTask
import app.tend.data.TendDb
import app.tend.model.DEFAULT_ROUTINE
import app.tend.reminders.forgetRepeats
import app.tend.reminders.reschedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.graphics.BitmapFactory
import androidx.room.withTransaction
import app.tend.data.Backup
import app.tend.data.isInside
import app.tend.data.lockedOutput
import app.tend.data.unlock
import app.tend.data.readBackup
import app.tend.data.writeBackup
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

class TendApp : Application() {
    val db by lazy { TendDb.create(this) }
    val profile by lazy { CareProfile(this) }

    override fun onCreate() {
        super.onCreate()
        openedCopies.deleteRecursively() // left behind only if Tend was closed while a copy was open
        // Any change to the routine or the check-in setting, including Delete everything, moves the next reminders.
        MainScope().launch(Dispatchers.IO) {
            combine(db.dao().tasks(), profile.profile.map { it.eveningCheckIn }.distinctUntilChanged()) { _, _ -> }
                .collect { reschedule(this@TendApp) }
        }
    }

    /** Erases every note, person, photo and setting, then restores the starter routine. */
    suspend fun deleteEverything() {
        withContext(Dispatchers.IO) {
            val dao = db.dao()
            forgetRepeats(this@TendApp, dao.allTasks())
            db.clearAllTables()
            DEFAULT_ROUTINE.forEach { (slot, icon, title) -> dao.insert(RoutineTask(title = title, icon = icon, slot = slot)) }
            photoDir.deleteRecursively()
            openedCopies.deleteRecursively()
            NotificationManagerCompat.from(this@TendApp).cancelAll() // their Done buttons would point at erased items
        }
        profile.clear()
    }

    private val photoDir get() = File(filesDir, "people")

    /** Where a copy is opened: unlocked data and its photos wait here until the family agrees to restore it. */
    private val openedCopies get() = File(filesDir, "opened")

    /** Set by a restore that brought back timed items: Today then asks for what reminders need on this phone. */
    val askForReminders = MutableStateFlow(false)

    /** Writes everything in Tend to [out] as one copy the family can keep, locked when [password] is given. */
    suspend fun saveCopy(out: OutputStream, password: String? = null) = withContext(Dispatchers.IO) {
        val dao = db.dao()
        val backup = Backup(
            profile = profile.profile.value,
            tasks = dao.allTasks(), done = dao.allDone(), notes = dao.allObservations(),
            people = dao.allPeople().map { it.copy(photoPath = it.photoPath?.takeIf { p -> isInside(p, photoDir) }) },
            exportedAt = System.currentTimeMillis(),
        )
        writeBackup(backup, BuildConfig.TEND_VERSION, if (password != null) lockedOutput(out, password) else out)
    }

    /**
     * Reads a copy, checking all of it before anything here changes. Its photos wait
     * in [openedCopies] under new names; call [restore] to use it, or [discard] to remove them again.
     */
    suspend fun readCopy(input: InputStream, password: String? = null): Backup = withContext(Dispatchers.IO) {
        openedCopies.mkdirs()
        fun newPhoto() = File(openedCopies, "${UUID.randomUUID()}.img")
        val backup = if (password == null) readBackup(input, ::newPhoto) else {
            val opened = File.createTempFile("copy", ".zip", openedCopies) // app-private, and gone before this returns
            try {
                unlock(input, password, opened)
                opened.inputStream().use { zip -> readBackup(zip, ::newPhoto) }
            } finally {
                opened.delete()
            }
        }
        val people = backup.people.map { p ->
            val decodable = p.photoPath != null &&
                BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(p.photoPath, it) }.outWidth > 0
            if (decodable) p else p.also { it.photoPath?.let(::File)?.delete() }.copy(photoPath = null)
        }
        val unreadable = backup.people.count { it.photoPath != null } - people.count { it.photoPath != null }
        backup.copy(people = people, missingPhotos = backup.missingPhotos + unreadable)
    }

    /** Removes the photos of a copy that won't be restored. */
    fun discard(backup: Backup) = backup.people.forEach { p -> p.photoPath?.let { File(it).delete() } }

    /** Replaces everything in Tend with [backup], in one transaction, then removes the photos it no longer uses. */
    suspend fun restore(backup: Backup) {
        withContext(Dispatchers.IO) {
            val dao = db.dao()
            val replaced = dao.allTasks()
            photoDir.mkdirs()
            val moved = mutableListOf<File>()
            try {
                val people = backup.people.map { p ->
                    val from = p.photoPath?.let(::File) ?: return@map p
                    val to = File(photoDir, from.name)
                    if (!from.renameTo(to)) throw IOException("A photo couldn't be moved")
                    moved += to
                    p.copy(photoPath = to.absolutePath)
                }
                db.withTransaction {
                    dao.clearDone(); dao.clearTasks(); dao.clearObservations(); dao.clearPeople()
                    backup.tasks.forEach { dao.insert(it) }
                    backup.done.forEach { dao.markDone(it) }
                    backup.notes.forEach { dao.insert(it) }
                    people.forEach { dao.upsert(it) }
                }
            } catch (e: Exception) {
                moved.forEach { it.delete() }
                throw e
            }
            forgetRepeats(this@TendApp, replaced)
            val kept = moved.map { it.canonicalFile }.toSet()
            photoDir.listFiles()?.filter { it.canonicalFile !in kept }?.forEach { it.delete() }
            NotificationManagerCompat.from(this@TendApp).cancelAll() // their Done buttons would point at replaced items
        }
        profile.restore(backup.profile)
        profile.setLastCopyAt(backup.exportedAt)
        askForReminders.value = backup.tasks.any { it.minute != null }
    }
}

val Context.tend: TendApp get() = applicationContext as TendApp
