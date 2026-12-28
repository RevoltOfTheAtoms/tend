package app.tend

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import app.tend.data.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    /** The largest text on a small phone, where the panels for adding things have to scroll. */
    @Test @Config(fontScale = 2f, qualifiers = "w360dp-h640dp-xhdpi") fun largeText() = walk("large", ThemeMode.LIGHT)

    private fun walk(folder: String, theme: ThemeMode) {
        val app = compose.activity.tend
        fun shot(name: String) {
            compose.waitForIdle()
            val file = File("build/screens/$folder/$name.png").apply { parentFile!!.mkdirs() }
            val picture = compose.onRoot().captureToImage().asAndroidBitmap()
            file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
            checkWords(name)
        }
        /** Pictures a dialog or sheet, a window of its own that captureToImage misses here. */
        fun shotOnTop(name: String) {
            compose.waitForIdle()
            compose.runOnUiThread {
                val window = ShadowDialog.getLatestDialog().window!!.decorView
                val picture = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { window.draw(Canvas(it)) }
                File("build/screens/$folder/$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            checkWords(name)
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
        val scrollsDown = hasAnyAncestor(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
        compose.onNodeWithText("Tend is a private notebook", substring = true).assert(scrollsDown)
        tap("Skip")
        shot("02-setup")

        runBlocking { loadDemoProfile(app) }
        app.profile.setTheme(theme)
        waitFor("Morning medication")
        shot("03-today")
        compose.onNodeWithText("Morning medication").assert(hasRole(Role.Checkbox))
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
        tap("Going into hospital")
        shot("08b-hospital")
        scrollTo("While they're there")
        shot("08c-hospital-end")
        back()
        tap("Support near you")
        shot("09-support")
        back()
        tap("People")
        waitFor("June")
        shot("10-people")
        tap("Settings")
        shot("11-settings")
        compose.onNodeWithText("Light").assert(hasRole(Role.RadioButton)) // one of several, so not "check box"
        scrollTo("Delete everything")
        shot("12-your-data")
        scrollTo("Evening check-in")
        compose.onNodeWithText("Evening check-in").assert(hasRole(Role.Switch)).assertIsOn()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "On"))
        tap("Save a copy")
        waitFor("Lock this copy?")
        shotOnTop("13-lock-copy")
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("marmalade-tea")
        assertFalse("a password starts hidden", shows(onScreen("marmalade-tea")))
        compose.onAllNodes(hasContentDescription("Show password")).onFirst().performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue("the eye shows it", shows(onScreen("marmalade-tea")))
        shotOnTop("13b-password-shown")
        compose.onAllNodes(hasContentDescription("Hide password")).onFirst().performClick()
        compose.waitForIdle()
        assertFalse("and hides again", shows(onScreen("marmalade-tea")))
        back()

        tap("Today")
        tap("Add to routine")
        waitFor("What to do")
        shotOnTop("14-add-routine")
        compose.onNode(hasText("Afternoon") and hasClickAction()).assert(hasRole(Role.RadioButton))
        compose.onNodeWithText("Add").performScrollTo().assertIsDisplayed()
        back()
        tap("Log")
        tap("Forgot something")
        waitFor("Save note")
        shotOnTop("15-add-note")
        compose.onNodeWithText("Save note").performScrollTo().assertIsDisplayed()
        back()
        tap("People")
        tap("Add someone")
        waitFor("Add a photo")
        shotOnTop("16-add-person")
        compose.onNodeWithText("Save").performScrollTo().assertIsDisplayed()
        back()
        tap("Settings")
        tap("About Tend")
        waitFor("A private notebook for looking after someone with dementia")
        shot("17-about")
        scrollTo("For the doctor")
        shot("18-about-how-to")
        scrollTo("In an emergency")
        shot("19-about-end")
    }

    /** What a text box draws. `hasText` also finds what was typed behind a password's dots. */
    private fun onScreen(text: String) = SemanticsMatcher("draws $text") {
        val drawn = mutableListOf<TextLayoutResult>()
        it.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(drawn) == true && drawn.any { layout -> layout.layoutInput.text.text == text }
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    /** Everything that can be tapped needs words for a screen reader, and a description must not hide what was typed. */
    private fun checkWords(screen: String) {
        compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().forEach { node ->
            val c = node.config
            val words = c.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                c.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            assertTrue("$screen: $words hides what is typed; use a label", SemanticsProperties.EditableText !in c || SemanticsProperties.ContentDescription !in c)
            assertTrue("$screen: something at ${node.boundsInRoot} can be tapped but has no words", words.any { it.isNotBlank() })
        }
    }
}
