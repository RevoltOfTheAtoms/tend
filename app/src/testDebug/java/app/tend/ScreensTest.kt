package app.tend

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import app.tend.data.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import java.io.File

/**
 * Walks through the real app on Robolectric, with the demo profile, and fails if a screen crashes or can't be
 * reached. Leaves a picture of each in app/build/screens to look at; nothing compares them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class ScreensTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun light() = walk("light", ThemeMode.LIGHT)
    @Test fun dark() = walk("dark", ThemeMode.DARK)
    @Test @Config(fontScale = 2f) fun largeText() = walk("large", ThemeMode.LIGHT)

    private fun walk(folder: String, theme: ThemeMode) {
        val app = compose.activity.tend
        fun shot(name: String) {
            compose.waitForIdle()
            val file = File("build/screens/$folder/$name.png").apply { parentFile!!.mkdirs() }
            val picture = compose.onRoot().captureToImage().asAndroidBitmap()
            file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        fun waitFor(text: String) = compose.waitUntil(10_000) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
        fun shows(match: SemanticsMatcher) = compose.onAllNodes(match).fetchSemanticsNodes().isNotEmpty()
        fun scrollTo(text: String) {
            compose.waitForIdle()
            if (!shows(hasText(text))) compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(text))
            if (shows(hasText(text) and hasAnyAncestor(hasScrollAction()))) compose.onNodeWithText(text).performScrollTo()
        }
        fun tap(text: String) {
            scrollTo(text)
            compose.onNodeWithText(text).performClick()
        }
        fun back() {
            compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
            compose.waitForIdle()
        }

        app.profile.setTheme(theme)
        shot("01-tour")
        tap("Skip")
        shot("02-setup")

        runBlocking { loadDemoProfile(app) }
        app.profile.setTheme(theme)
        waitFor("Morning medication")
        shot("03-today")
        tap("Log")
        waitFor("3 notes in the last 30 days")
        shot("04-log")
        tap("For the doctor")
        shot("05-summary")
        back()
        tap("Guide")
        shot("06-guide")
        tap("If they go missing")
        shot("07-missing")
        tap("The Herbert Protocol")
        shot("08-herbert")
        back(); back()
        tap("Support near you")
        shot("09-support")
        back()
        tap("People")
        waitFor("June")
        shot("10-people")
        tap("Settings")
        shot("11-settings")
        scrollTo("Delete everything")
        shot("12-your-data")
        tap("Save a copy")
        waitFor("Lock this copy?")
        compose.runOnUiThread { // a dialog is a window of its own, which captureToImage misses here
            val dialog = ShadowDialog.getLatestDialog().window!!.decorView
            val picture = Bitmap.createBitmap(dialog.width, dialog.height, Bitmap.Config.ARGB_8888).also { dialog.draw(Canvas(it)) }
            File("build/screens/$folder/13-lock-copy.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
