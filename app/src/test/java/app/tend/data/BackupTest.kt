package app.tend.data

import app.tend.model.DementiaType
import app.tend.ui.settings.copyDescription
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupTest {
    @get:Rule val temp = TemporaryFolder()
    private val photos by lazy { temp.newFolder("photos") }
    private var made = 0
    private fun newPhoto() = File(photos, "${made++}.img")

    private fun read(bytes: ByteArray) = readBackup(ByteArrayInputStream(bytes), ::newPhoto)

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray = ByteArrayOutputStream().also { out ->
        ZipOutputStream(out).use { z -> entries.forEach { (name, data) -> z.putNextEntry(ZipEntry(name)); z.write(data); z.closeEntry() } }
    }.toByteArray()

    private fun refused(bytes: ByteArray): String = try {
        read(bytes); fail("should be refused"); ""
    } catch (e: BackupException) {
        assertTrue("no photo left behind", photos.listFiles().isNullOrEmpty())
        e.message.orEmpty()
    }

    @Test
    fun openingACopyNeverFillsThePhone() {
        val file = temp.newFile("opened.zip")
        roomyOutput(file, keepFree = 0).use { it.write(ByteArray(1000)) }
        assertEquals(1000, file.length())
        try {
            roomyOutput(file, keepFree = file.usableSpace + 1_000_000_000).use { it.write(ByteArray(1000)) }
            fail("should stop before the space runs out")
        } catch (e: BackupException) {
            assertEquals("There isn't enough space on this phone to open this copy.", e.message)
        }
        assertEquals(0, file.length())
    }

    @Test
    fun everythingComesBackAsItWas() {
        val photoBytes = ByteArray(300_000) { it.toByte() }
        val photo = temp.newFile("mine.img").apply { writeBytes(photoBytes) }
        val original = Backup(
            profile = Profile(name = "Mum", type = DementiaType.LEWY_BODY, onboarded = true, tutorialSeen = true,
                theme = ThemeMode.DARK, eveningCheckIn = false, hideOnLockScreen = true, region = "GB"),
            tasks = listOf(RoutineTask(1, "Morning medication", "meds", 0, 8 * 60), RoutineTask(5, "Walk", "walk", 1, null)),
            done = listOf(RoutineDone(1, "2026-12-14"), RoutineDone(5, "2026-12-15")),
            notes = listOf(
                Observation(3, "sleep", "Up twice\nthen settled", 1_765_000_000_000),
                Observation(4, "from-a-newer-tend", "kept for later", 1_765_000_100_000),
                Observation(9, "repeat", "", 1_765_000_200_000),
            ),
            people = listOf(Person(2, "Sam", "Grandson", "Plays the piano", photo.path), Person(7, "Ann", "Friend", "", null)),
            exportedAt = 1_765_100_000_000,
        )
        val out = ByteArrayOutputStream().also { writeBackup(original, "0.3.3-alpha", it) }
        val back = read(out.toByteArray())

        assertEquals(original.profile, back.profile)
        assertEquals(original.tasks, back.tasks)
        assertEquals(original.done, back.done)
        assertEquals("every note, in full, with its own time", original.notes, back.notes)
        assertEquals(original.exportedAt, back.exportedAt)
        assertEquals(original.people.map { it.copy(photoPath = null) }, back.people.map { it.copy(photoPath = null) })
        assertArrayEquals(photoBytes, File(back.people[0].photoPath!!).readBytes())
        assertNull(back.people[1].photoPath)
    }

    @Test
    fun copiesItCantReadAreRefusedInPlainWords() {
        assertTrue("newer" in refused(zip("tend.json" to """{"format":2}""".toByteArray())))
        assertTrue("isn't a copy" in refused(zip("notes.txt" to "hello".toByteArray())))
        assertTrue("isn't a copy" in refused("not a zip at all".toByteArray()))
        assertTrue("couldn't be read" in refused(zip("photos/0.img" to ByteArray(10), "tend.json" to "{not json".toByteArray())))
        assertTrue("too large" in refused(zip("photos/0.img" to ByteArray(20 * 1024 * 1024 + 1))))
    }

    @Test
    fun aCopyCutShortSaysWhichPhotosAreGone() {
        val people = listOf(1, 2).map { Person(it.toLong(), "P$it", "", "", temp.newFile("$it.img").apply { writeBytes(ByteArray(100) { b -> b.toByte() }) }.path) }
        val whole = ByteArrayOutputStream().also { writeBackup(Backup(Profile(), emptyList(), emptyList(), emptyList(), people), "test", it) }.toByteArray()
        assertEquals(0, read(whole).missingPhotos)

        val cutAt = String(whole, Charsets.ISO_8859_1).indexOf("photos/1.img") - 10 // inside its header, where Java just stops reading
        val cut = read(whole.copyOf(cutAt))
        assertEquals("both people are still there", 2, cut.people.size)
        assertEquals(1, cut.missingPhotos)
        assertTrue("1 photo is missing or damaged in it" in copyDescription(cut))
    }

    @Test
    fun idsThatWouldUseUpTheDatabaseAreDropped() {
        val rows = """[{"id": ${Long.MAX_VALUE}, "title": "x", "name": "x", "category": "sleep", "at": 5}]"""
        val back = read(zip("tend.json" to """{"format":1,"tasks":$rows,"notes":$rows,"people":$rows}""".toByteArray()))
        assertTrue(back.tasks.isEmpty() && back.notes.isEmpty() && back.people.isEmpty())
    }

    @Test
    fun aPhotoThatCantBeWrittenLeavesNothingBehind() {
        val bytes = zip("photos/0.img" to ByteArray(10), "photos/1.img" to ByteArray(10))
        try {
            readBackup(ByteArrayInputStream(bytes)) { if (made == 0) newPhoto() else File(photos, "no/such/folder.img") }
            fail("should be refused")
        } catch (e: BackupException) {
            assertTrue(photos.listFiles().isNullOrEmpty())
        }
    }

    @Test
    fun hostileValuesAreCleanedOrDropped() {
        val data = JSONObject("""{
            "format": 1,
            "profile": {"name": "\u202EMum\u0000", "type": "NOT_A_TYPE", "theme": 42},
            "tasks": [
                {"id": 1, "title": "Lunch", "icon": "lunch", "slot": 9, "minute": 99999},
                {"id": 1, "title": "Duplicate", "icon": "lunch", "slot": 0},
                {"id": 0, "title": "No id", "icon": "lunch", "slot": 0},
                "not an object"
            ],
            "done": [{"task": 1, "day": "2026-12-15"}, {"task": 404, "day": "2026-12-15"}, {"task": 1, "day": "yesterday"}],
            "notes": [{"id": 1, "category": "sleep", "note": "a\u202Db", "at": 5}, {"id": 2, "category": "", "at": 5}, {"id": 3, "category": "sleep"}],
            "people": [
                {"id": 1, "name": "", "photo": "photos/../../../outside.img"},
                {"id": 2, "name": "Jo", "photo": "photos/missing.img"}
            ]
        }""")
        val back = read(zip("tend.json" to data.toString().toByteArray(), "photos/../../../outside.img" to ByteArray(5), "photos/unused.img" to ByteArray(5)))

        assertEquals("Mum", back.profile.name)
        assertEquals(DementiaType.NOT_SURE, back.profile.type)
        assertEquals(ThemeMode.SYSTEM, back.profile.theme)
        assertEquals(listOf(RoutineTask(1, "Lunch", "lunch", 2, null)), back.tasks)
        assertEquals(listOf(RoutineDone(1, "2026-12-15")), back.done)
        assertEquals(listOf(Observation(1, "sleep", "ab", 5)), back.notes)
        assertEquals(listOf("Someone", "Jo"), back.people.map { it.name })
        val kept = File(back.people[0].photoPath!!)
        assertEquals("a photo only ever lands in a new file of ours", photos.canonicalFile, kept.canonicalFile.parentFile)
        assertNull(back.people[1].photoPath)
        assertEquals(1, back.missingPhotos)
        assertEquals("an unused photo is removed again", listOf(kept.name), photos.list()!!.toList())
        assertTrue("nothing written outside", temp.root.parentFile!!.listFiles()!!.none { it.name == "outside.img" })
    }
}
