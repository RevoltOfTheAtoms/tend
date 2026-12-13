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
import java.io.File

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
}

val Context.tend: TendApp get() = applicationContext as TendApp
