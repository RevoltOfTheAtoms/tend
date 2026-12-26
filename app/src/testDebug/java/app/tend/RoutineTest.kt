package app.tend

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import app.tend.data.RoutineTask
import app.tend.ui.today.TodayViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoutineTest {
    /** A copy from a newer Tend can bring one back. Dropping the change would lose its reminder without a word. */
    @Test fun anItemWithAnUnknownIconCanStillBeChanged() {
        val dao = ApplicationProvider.getApplicationContext<TendApp>().db.dao()
        val item = RoutineTask(id = 77, title = "Garden", icon = "from-a-newer-tend", slot = 0)
        runBlocking { dao.insert(item) }

        val saving = TodayViewModel(dao).save(item, "Garden", item.icon, 0, 9 * 60)
        val end = System.currentTimeMillis() + 10_000
        while (!saving.isCompleted && System.currentTimeMillis() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }

        assertEquals(item.copy(minute = 9 * 60), runBlocking { dao.allTasks() }.single { it.id == 77L })
    }
}
