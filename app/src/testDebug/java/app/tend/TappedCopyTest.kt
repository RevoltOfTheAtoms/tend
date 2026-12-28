package app.tend

import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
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
    private lateinit var unlocked: ByteArray

    @Before fun saveACopy() = runBlocking {
        loadDemoProfile(app)
        copy = ByteArrayOutputStream().also { app.saveCopy(it, PASSWORD) }.toByteArray()
        unlocked = ByteArrayOutputStream().also { app.saveCopy(it, null) }.toByteArray()
        app.db.dao().clearPeople()
    }

    private fun tapped(file: ByteArray, flags: Int = 0): ActivityScenario<MainActivity> = ActivityScenario.launch(tap(file).addFlags(flags))

    private fun tap(file: ByteArray): Intent {
        shadowOf(app.contentResolver).registerInputStreamSupplier(uri) { file.inputStream() }
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/octet-stream").setPackage(app.packageName)
        assertEquals("Android offers Tend for it", MainActivity::class.java.name, view.resolveActivity(app.packageManager)?.className)
        return view.setClass(app, MainActivity::class.java)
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

    /** Any app can hand Tend a file, so an unlocked copy is unpacked only once the family says to open it. */
    @Test fun anUnlockedCopyAsksBeforeItIsOpened() {
        tapped(unlocked).use { tend ->
            waitFor("Open this copy?")
            tend.onActivity { assertEquals("nothing is read yet", null, ViewModelProvider(it)[RestoreViewModel::class.java].ready) }
            compose.onNodeWithText("Open").performClick()
            waitFor("Restore this copy?")
            assertTrue("nothing changes before a yes", runBlocking { app.db.dao().allPeople() }.isEmpty())
            compose.onNodeWithText("Restore").performClick()
            compose.waitUntil(20_000) { runBlocking { app.db.dao().allPeople() }.size == 3 }
        }
    }

    @Test fun anythingElseIsRefused() {
        ShadowToast.reset()
        tapped("not a copy".toByteArray()).use {
            compose.waitUntil(20_000) { ShadowToast.getTextOfLatestToast() != null }
            assertEquals("That file isn't a Tend copy.", ShadowToast.getTextOfLatestToast())
            assertTrue(!shows("Open this copy?") && !shows("Restore this copy?"))
        }
    }

    @Test fun tappingAgainAsksAgain() {
        tapped(copy).use { tend ->
            waitFor("Enter the password")
            compose.onNodeWithText("Cancel").performClick()
            compose.waitUntil(5_000) { !shows("Enter the password") }
            tend.onActivity { InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(it, tap(copy)) }
            waitFor("Enter the password")
        }
    }

    /** Saving a person who was open before the restore would overwrite whoever has their number now. */
    @Test fun restoringClosesWhatWasBeingEdited() {
        ActivityScenario.launch(MainActivity::class.java).use { tend ->
            waitFor("Grandma's day")
            compose.onNodeWithText("People").performClick()
            waitFor("Add someone")
            compose.onNodeWithText("Add someone").performClick()
            waitFor("Add a photo")
            tend.onActivity { InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(it, tap(copy)) }
            waitFor("Enter the password")
            tend.onActivity { ViewModelProvider(it)[RestoreViewModel::class.java].unlock(PASSWORD) }
            waitFor("Restore this copy?")
            compose.onNodeWithText("Restore").performClick()
            waitFor("Grandma's day")
            assertTrue(!shows("Add a photo"))
        }
    }

    @Test fun aLockedCopyIsRememberedIfAndroidClosesTend() {
        val saved = SavedStateHandle()
        shadowOf(app.contentResolver).registerInputStreamSupplier(uri) { copy.inputStream() }
        val vm = RestoreViewModel(app, saved)
        vm.openTapped(uri)
        val end = System.currentTimeMillis() + 10_000
        while (vm.locked == null && System.currentTimeMillis() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }
        assertEquals(uri, RestoreViewModel(app, saved).locked)
        vm.cancel()
        assertEquals("but not once cancelled", null, RestoreViewModel(app, saved).locked)
    }

    @Test fun reopeningFromRecentAppsDoesNotAskAgain() {
        tapped(copy, Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY).use {
            waitFor("Grandma's day")
            assertTrue(!shows("Enter the password"))
        }
    }

    private companion object { const val PASSWORD = "a good password" }
}
