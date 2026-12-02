package app.tend

import android.app.Application
import android.content.Context
import app.tend.data.CareProfile
import app.tend.data.RoutineTask
import app.tend.data.TendDb
import app.tend.model.DEFAULT_ROUTINE
import app.tend.reminders.scheduleNext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class TendApp : Application() {
    val db by lazy { TendDb.create(this) }
    val profile by lazy { CareProfile(this) }

    override fun onCreate() {
        super.onCreate()
        // Any change to the routine, including Delete everything, moves the next reminder.
        MainScope().launch(Dispatchers.IO) { db.dao().tasks().collect { scheduleNext(this@TendApp, it) } }
    }

    /** Erases every note, person, photo and setting, then restores the starter routine. */
    suspend fun deleteEverything() {
        withContext(Dispatchers.IO) {
            db.clearAllTables()
            val dao = db.dao()
            DEFAULT_ROUTINE.forEach { (slot, icon, title) -> dao.insert(RoutineTask(title = title, icon = icon, slot = slot)) }
            File(filesDir, "people").deleteRecursively()
        }
        profile.clear()
    }
}

val Context.tend: TendApp get() = applicationContext as TendApp
