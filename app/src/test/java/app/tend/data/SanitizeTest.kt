package app.tend.data

import app.tend.model.Limits
import app.tend.model.cleanLine
import app.tend.model.cleanText
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Rows read back from the database may be old, odd or tampered with. */
class SanitizeTest {
    companion object {
        private val root: File = Files.createTempDirectory("tend-test").toFile()
        private val photoDir = File(root, "people").apply { mkdirs() }

        @JvmStatic @AfterClass
        fun cleanUp() { root.deleteRecursively() }
    }

    private val hostile = listOf("", " ", "\u0000\u202E\u200B", "\uD800", "x".repeat(10_000), "a\r\n\r\n\r\nb")

    @Test
    fun storedRoutineTasksAreAlwaysDisplayable() = hostile.forEach { title ->
        listOf(Int.MIN_VALUE, -1, 0, 24 * 60, Int.MAX_VALUE).forEach { n ->
            val t = RoutineTask(1, title, "", n, n).sanitized()
            assertTrue(t.title.isNotEmpty())
            assertEquals(t.title, cleanLine(t.title, Limits.TASK_TITLE))
            assertTrue(t.slot in 0 until Limits.SLOTS)
            t.minute?.let { assertTrue(it in 0 until 24 * 60) }
        }
        assertEquals(8 * 60, RoutineTask(1, "Tea", "", 0, 8 * 60).sanitized().minute)
    }

    @Test
    fun storedObservationsAreCleanOrDropped() = hostile.forEach { note ->
        assertNull(Observation(1, note, note, 0).sanitized())
        val o = Observation(1, "sleep", note, 0).sanitized()!!
        assertEquals(o.note, cleanText(o.note, Limits.NOTE))
    }

    @Test
    fun storedPeopleAreCleanAndKeepPhotosInTheirFolder() = hostile.forEach { s ->
        val p = Person(1, s, s, s, s).sanitized(photoDir)
        assertTrue(p.name.isNotEmpty())
        assertEquals(p.name, cleanLine(p.name, Limits.PERSON_NAME))
        assertEquals(p.relation, cleanLine(p.relation, Limits.RELATION))
        assertEquals(p.story, cleanText(p.story, Limits.STORY))
        p.photoPath?.let { assertTrue(isInside(it, photoDir)) }
    }

    @Test
    fun pathEscapesAreRejected() {
        assertTrue(isInside(File(photoDir, "a.img").path, photoDir))
        assertFalse(isInside(File(photoDir, "../a.img").path, photoDir))
        assertFalse(isInside(File(photoDir, "sub/a.img").path, photoDir))
        assertFalse(isInside(File(photoDir, "../../../../etc/passwd").path, photoDir))
        assertFalse(isInside(File(root, "elsewhere.img").path, photoDir))
        assertFalse(isInside("/data/data/other.app/secret", photoDir))
        assertFalse(isInside("", photoDir))
        assertFalse(isInside("\u0000", photoDir))
    }
}
