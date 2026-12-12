package app.tend.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WhatsNewTest {
    private val sample = """
        # What's new

        ## [0.2.0-alpha] - 2026-12-02

        - **Reminders** for any item. They arrive even with the
          app closed.
        - Done and Snooze.

        ### Reminders

        - Detail for developers.

        ## [0.1.0-alpha] - 2026-12-01

        The first alpha.

        - First alpha.

        [0.2.0-alpha]: https://example.com
    """.trimIndent()

    @Test fun showsOnlyTheLinesAboveTheDetail() = assertEquals(
        listOf("**Reminders** for any item. They arrive even with the app closed.", "Done and Snooze."),
        whatsNew(sample, "0.2.0-alpha"),
    )

    @Test fun aVersionWithoutDetailShowsAllItsLines() = assertEquals(listOf("First alpha."), whatsNew(sample, "0.1.0-alpha"))

    @Test fun unknownVersionIsEmpty() = assertEquals(emptyList<String>(), whatsNew(sample, "9.9.9"))

    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "CHANGELOG.md").exists() }
    private val version = File(root, "gradle.properties").readLines().first { it.startsWith("tendVersion=") }.substringAfter("=")
    private val lines = whatsNew(File(root, "CHANGELOG.md").readText(), version)

    /** The real changelog has family-facing lines for the version being built. */
    @Test fun theRealChangelogCoversThisVersion() = assertTrue(lines.isNotEmpty())

    /** What's new stays app-store short: a few notable changes, the rest in one catch-all line (from 0.3.1 on). */
    @Test fun thisVersionsWhatsNewIsShort() {
        assertTrue("At most 5 lines in What's new, found ${lines.size}", lines.size <= 5)
        lines.forEach { line ->
            val shown = line.replace("**", "")
            assertTrue("Keep What's new lines to 60 characters: \"$shown\"", shown.length <= 60)
        }
    }
}
