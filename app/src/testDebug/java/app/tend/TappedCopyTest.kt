package app.tend

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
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
import org.robolectric.shadows.ShadowToast
import java.io.ByteArrayOutputStream

/** A file tapped in a file app opens Tend, which asks before it changes anything. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class TappedCopyTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<TendApp>()
    private val uri = Uri.parse("content://downloads/12") // file apps often leave the name out
    private lateinit var copy: ByteArray

    @Before fun saveACopy() = runBlocking {
        loadDemoProfile(app)
        copy = ByteArrayOutputStream().also { app.saveCopy(it, PASSWORD) }.toByteArray()
        app.db.dao().clearPeople()
    }

    private fun tapped(file: ByteArray, flags: Int = 0): ActivityScenario<MainActivity> {
        shadowOf(app.contentResolver).registerInputStreamSupplier(uri) { file.inputStream() }
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/octet-stream").setPackage(app.packageName)
        assertEquals("Android offers Tend for it", MainActivity::class.java.name, view.resolveActivity(app.packageManager)?.className)
        return ActivityScenario.launch(view.setClass(app, MainActivity::class.java).addFlags(flags))
    }

    private fun shows(text: String) = compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    private fun waitFor(text: String) = compose.waitUntil(20_000) { shows(text) }

    @Test fun aTappedCopyAsksForItsPasswordThenRestores() {
        tapped(copy).use {
            waitFor("Enter the password")
            compose.onNode(hasSetTextAction()).performTextInput(PASSWORD)
            compose.onNodeWithText("Open").performClick()
            waitFor("Restore this copy?")
            assertTrue("nothing changes before a yes", runBlocking { app.db.dao().allPeople() }.isEmpty())
            compose.onNodeWithText("Restore").performClick()
            compose.waitUntil(20_000) { runBlocking { app.db.dao().allPeople() }.size == 3 }
        }
    }

    @Test fun anyOtherFileIsTurnedAwayInPlainWords() {
        tapped("not a copy".toByteArray()).use {
            compose.waitUntil(20_000) { ShadowToast.getTextOfLatestToast() != null }
            assertEquals("This isn't a copy saved by Tend.", ShadowToast.getTextOfLatestToast())
            assertTrue(!shows("Restore this copy?"))
        }
    }

    @Test fun reopeningFromRecentAppsDoesNotAskAgain() {
        tapped(copy, Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY).use {
            waitFor("Grandma's day")
            assertTrue(!shows("Enter the password"))
        }
    }

    private companion object { const val PASSWORD = "a good password" }
}
