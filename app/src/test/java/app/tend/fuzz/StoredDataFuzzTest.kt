package app.tend.fuzz

import app.tend.data.Observation
import app.tend.data.Person
import app.tend.data.RoutineTask
import app.tend.data.isInside
import app.tend.data.sanitized
import app.tend.model.CATEGORIES
import app.tend.model.Limits
import app.tend.model.cleanLine
import app.tend.model.cleanText
import app.tend.model.isKnownCategory
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.random.Random

/** Fuzzes rows as they come back from the database, which may be old, odd or tampered with. */
class StoredDataFuzzTest {
    companion object {
        private val root: File = Files.createTempDirectory("tend-fuzz").toFile()
        private val photoDir = File(root, "people").apply { mkdirs() }

        @JvmStatic @AfterClass
        fun cleanUp() { root.deleteRecursively() }
    }

    private fun path(r: Random): String = when (r.nextInt(7)) {
        0 -> File(photoDir, "ok-${r.nextInt()}.img").path
        1 -> File(photoDir, "../escape.img").path
        2 -> File(photoDir, "../../../../etc/passwd").path
        3 -> File(root, "elsewhere.img").path
        4 -> "/data/data/other.app/secret"
        5 -> ""
        else -> Fuzz.string(r, 200)
    }

    @Test
    fun storedRoutineTasksAreAlwaysDisplayable() =
        Fuzz.forAll("task", { r -> RoutineTask(r.nextLong(), Fuzz.string(r), Fuzz.string(r, 20), r.nextInt(), if (r.nextBoolean()) null else r.nextInt()) }) { raw ->
            val t = raw.sanitized()
            assertTrue(t.title.isNotEmpty())
            t.minute?.let { assertTrue(it in 0 until 24 * 60) }
            if (raw.minute in 0 until 24 * 60) assertEquals(raw.minute, t.minute)
            assertEquals(t.title, cleanLine(t.title, Limits.TASK_TITLE))
            assertTrue(t.slot in 0 until Limits.SLOTS)
            assertEquals(raw.id, t.id)
        }

    @Test
    fun storedObservationsAreCleanOrDropped() =
        Fuzz.forAll("observation", { r ->
            Observation(r.nextLong(), if (r.nextBoolean()) CATEGORIES.random(r).key else Fuzz.string(r, 30), Fuzz.string(r), r.nextLong())
        }) { raw ->
            val o = raw.sanitized()
            if (!isKnownCategory(raw.category)) {
                assertNull("unknown category must be dropped", o)
            } else {
                assertEquals(o!!.note, cleanText(o.note, Limits.NOTE))
            }
        }

    @Test
    fun storedPeopleNeverPointOutsideThePhotoFolder() =
        Fuzz.forAll("person", { r ->
            Person(r.nextLong(), Fuzz.string(r), Fuzz.string(r), Fuzz.string(r), if (r.nextInt(5) == 0) null else path(r))
        }) { raw ->
            val p = raw.sanitized(photoDir)
            assertTrue(p.name.isNotEmpty())
            assertEquals(p.name, cleanLine(p.name, Limits.PERSON_NAME))
            assertEquals(p.relation, cleanLine(p.relation, Limits.RELATION))
            assertEquals(p.story, cleanText(p.story, Limits.STORY))
            p.photoPath?.let { assertTrue("photo outside folder: $it", isInside(it, photoDir)) }
        }

    @Test
    fun pathEscapesAreRejected() {
        assertTrue(isInside(File(photoDir, "a.img").path, photoDir))
        assertFalse(isInside(File(photoDir, "../a.img").path, photoDir))
        assertFalse(isInside(File(photoDir, "sub/a.img").path, photoDir))
        assertFalse(isInside("/etc/passwd", photoDir))
        assertFalse(isInside("", photoDir))
    }
}
