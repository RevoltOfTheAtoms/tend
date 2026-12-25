package app.tend

import android.app.Application
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import app.tend.data.CareProfile
import app.tend.data.RoutineTask
import app.tend.data.TendDb
import app.tend.model.DEFAULT_ROUTINE
import app.tend.reminders.reschedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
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
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

class TendApp : Application() {
    val db by lazy { TendDb.create(this) }
    val profile by lazy { CareProfile(this) }

    override fun onCreate() {
        super.onCreate()
        // Any change to the routine or the check-in setting, including Delete everything, moves the next reminders.
        MainScope().launch(Dispatchers.IO) {
            combine(db.dao().tasks(), profile.profile.map { it.eveningCheckIn }.distinctUntilChanged()) { _, _ -> }
                .collect { reschedule(this@TendApp) }
        }
    }

    /** Erases every note, person, photo and setting, then restores the starter routine. */
    suspend fun deleteEverything() {
        withContext(Dispatchers.IO) {
            db.clearAllTables()
            val dao = db.dao()
            DEFAULT_ROUTINE.forEach { (slot, icon, title) -> dao.insert(RoutineTask(title = title, icon = icon, slot = slot)) }
            File(filesDir, "people").deleteRecursively()
            NotificationManagerCompat.from(this@TendApp).cancelAll() // their Done buttons would point at erased items
        }
        profile.clear()
    }

    private val photoDir get() = File(filesDir, "people")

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
     * Reads a copy, checking all of it before anything here changes. Its photos land in People's folder
     * under new names; call [restore] to use it, or [discard] to remove them again.
     */
    suspend fun readCopy(input: InputStream, password: String? = null): Backup = withContext(Dispatchers.IO) {
        photoDir.mkdirs()
        val backup = if (password == null) readBackup(input) { File(photoDir, "${UUID.randomUUID()}.img") } else {
            val opened = File.createTempFile("copy", ".zip", cacheDir) // app-private, and gone before this returns
            try {
                unlock(input, password, opened)
                opened.inputStream().use { zip -> readBackup(zip) { File(photoDir, "${UUID.randomUUID()}.img") } }
            } finally {
                opened.delete()
            }
        }
        backup.copy(people = backup.people.map { p ->
            val decodable = p.photoPath != null &&
                BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(p.photoPath, it) }.outWidth > 0
            if (decodable) p else p.also { it.photoPath?.let(::File)?.delete() }.copy(photoPath = null)
        })
    }

    suspend fun discard(backup: Backup) = withContext(Dispatchers.IO) { backup.people.forEach { p -> p.photoPath?.let { File(it).delete() } } }

    /** Replaces everything in Tend with [backup], in one transaction, then removes the photos it no longer uses. */
    suspend fun restore(backup: Backup) {
        withContext(Dispatchers.IO) {
            val dao = db.dao()
            db.withTransaction {
                dao.clearDone(); dao.clearTasks(); dao.clearObservations(); dao.clearPeople()
                backup.tasks.forEach { dao.insert(it) }
                backup.done.forEach { dao.markDone(it) }
                backup.notes.forEach { dao.insert(it) }
                backup.people.forEach { dao.upsert(it) }
            }
            val kept = backup.people.mapNotNull { it.photoPath }.map { File(it).canonicalFile }.toSet()
            photoDir.listFiles()?.filter { it.canonicalFile !in kept }?.forEach { it.delete() }
            NotificationManagerCompat.from(this@TendApp).cancelAll() // their Done buttons would point at replaced items
        }
        profile.restore(backup.profile)
        profile.setLastCopyAt(backup.exportedAt)
    }
}

val Context.tend: TendApp get() = applicationContext as TendApp
