package app.tend.fuzz

import app.tend.model.whatsNew
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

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

    /** The real changelog has family-facing lines for the version being built. */
    @Test fun theRealChangelogCoversThisVersion() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "CHANGELOG.md").exists() }
        val version = File(root, "gradle.properties").readLines().first { it.startsWith("tendVersion=") }.substringAfter("=")
        assertTrue(whatsNew(File(root, "CHANGELOG.md").readText(), version).isNotEmpty())
    }

    @Test fun fuzzNeverThrows() {
        val r = Random(11)
        val pieces = listOf("## [1.0.0]", "### ", "- ", "  ", "[", "\n", "**", "x", "## [", "\r\n")
        repeat(5_000) { whatsNew(List(r.nextInt(40)) { pieces.random(r) }.joinToString(""), "1.0.0") }
    }
}
