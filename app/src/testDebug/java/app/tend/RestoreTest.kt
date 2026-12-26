package app.tend

import android.Manifest
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import app.tend.data.Person
import app.tend.ui.settings.RestoreViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

/** A copy saved on one phone and restored while setting up another, in the real app with its real database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class RestoreTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val app get() = compose.activity.tend
    private val dao get() = app.db.dao()
    private val opened get() = File(app.filesDir, "opened")
    private val photos get() = File(app.filesDir, "people")
    private lateinit var copy: ByteArray

    /** Saves a locked copy of the demo family, with a photo, then empties the phone. */
    @Before fun saveThenStartAgain() = runBlocking {
        loadDemoProfile(app)
        photos.mkdirs()
        val photo = File(photos, "june.img")
        photo.outputStream().use { Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        dao.upsert(dao.allPeople().first { it.name == "June" }.copy(photoPath = photo.path))
        copy = ByteArrayOutputStream().also { app.saveCopy(it, PASSWORD) }.toByteArray()
        app.deleteEverything()
        app.profile.setTutorialSeen(true)
    }

    private fun waitFor(text: String) = compose.waitUntil(20_000) { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    /** What happens once a file is picked; the picker itself belongs to Android. */
    private fun pick(file: ByteArray): RestoreViewModel {
        waitFor("Who are you looking after?")
        compose.onNodeWithText("Restore from a copy").assertExists()
        val uri = Uri.parse("content://files/copy.tendlocked")
        shadowOf(app.contentResolver).registerInputStreamSupplier(uri) { file.inputStream() }
        val vm = ViewModelProvider(compose.activity)[RestoreViewModel::class.java]
        compose.runOnUiThread { vm.open(uri) }
        return vm
    }

    private fun unlock(password: String) {
        waitFor("Enter the password")
        compose.runOnUiThread { ViewModelProvider(compose.activity)[RestoreViewModel::class.java].unlock(password) }
    }

    @Test fun aNewPhoneGetsEverythingBack() {
        pick(copy)
        unlock("not the password")
        waitFor("That password doesn't open this copy.")
        unlock(PASSWORD)
        waitFor("Restore this copy?")
        assertTrue("nothing changes before a yes", runBlocking { dao.allPeople() }.isEmpty())

        compose.activityRule.scenario.recreate() // what turning the phone does
        waitFor("3 notes, 3 people")
        compose.onNodeWithText("Restore").assertIsDisplayed().performClick()
        waitFor("Grandma's day")

        runBlocking {
            assertEquals(listOf("June", "Priya", "Sam"), dao.allPeople().map(Person::name).sorted())
            assertEquals(3, dao.allObservations().size)
            assertEquals(8 * 60, dao.allTasks().first { it.title == "Morning medication" }.minute)
            val june = File(dao.allPeople().first { it.name == "June" }.photoPath!!)
            assertEquals("the photo is back, and the only one", listOf(june.name), photos.list()!!.toList())
        }
        assertTrue("nothing unlocked is left behind", opened.list().isNullOrEmpty())
        compose.waitUntil(5_000) { !app.askForReminders.value }
        assertEquals(
            "Today asks to allow notifications", Manifest.permission.POST_NOTIFICATIONS,
            shadowOf(compose.activity).lastRequestedPermission?.requestedPermissions?.single(),
        )
    }

    @Test fun sayingNoLeavesNothingBehind() {
        pick(copy)
        unlock(PASSWORD)
        waitFor("Restore this copy?")
        assertEquals(1, opened.list()!!.size)
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        assertTrue(opened.list().isNullOrEmpty())
        assertTrue(runBlocking { dao.allPeople() }.isEmpty())
    }

    private companion object { const val PASSWORD = "a good password" }
}
