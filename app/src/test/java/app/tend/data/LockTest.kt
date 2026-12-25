package app.tend.data

import app.tend.ui.settings.lastSaved
import app.tend.ui.settings.lockProblem
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.time.ZoneOffset

class LockTest {
    private val secret = "A copy of Mum's notes".repeat(5_000).toByteArray()

    private fun lock(data: ByteArray, password: String, workFactor: Int = 10): ByteArray =
        ByteArrayOutputStream().also { out -> lockedOutput(out, password, workFactor).use { it.write(data) } }.toByteArray()

    private fun open(file: ByteArray, password: String): ByteArray {
        val into = File.createTempFile("lock", ".zip")
        try {
            unlock(file.inputStream(), password, into)
            return into.readBytes()
        } finally {
            into.delete()
        }
    }

    private fun refusal(file: ByteArray, password: String): String = try {
        open(file, password); fail("should be refused"); ""
    } catch (e: BackupException) {
        e.message.orEmpty()
    }

    private fun hex(s: String) = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    @Test
    fun theRightPasswordOpensItAndNothingReadableIsLeft() {
        val file = lock(secret, "correct horse")
        assertTrue(isLocked(file.inputStream()))
        assertArrayEquals(secret, open(file, "correct horse"))
        assertFalse("no plain text inside", String(file).contains("Mum's notes"))
    }

    @Test
    fun opensAFileMadeByTheReferenceAgeTool() {
        // The "scrypt" vector from C2SP's age test suite (0BSD), made by the reference age implementation.
        val file = hex(
            "6167652d656e6372797074696f6e2e6f72672f76310a2d3e20736372797074207246302f4e77626c55484854706751675270653543512031300a" +
                "67556a45796d464b4d565851454b644d4d484c32346f5965786a4533544943304f307a4753714a326155590a2d2d2d20494f5869515953746b6f" +
                "54316d765a573274464f715a64685256766a353865674142782f7357665a5162630a1b35c6e687dd00da3ac379ac9f742c21fd185a1b9e3ded73" +
                "9d14ac6a9a50124db866d8",
        )
        val sha = MessageDigest.getInstance("SHA-256").digest(open(file, "password"))
        assertArrayEquals(hex("013f54400c82da08037759ada907a8b864e97de81c088a182062c4b5622fd2ab"), sha)
        assertTrue("doesn't open" in refusal(file, "wrong"))
    }

    @Test
    fun theRealWorkFactorWorks() {
        assertArrayEquals(secret, open(lock(secret, "correct horse", LOCK_WORK_FACTOR), "correct horse"))
    }

    @Test
    fun aWrongPasswordOrAChangedOrCutFileIsRefused() {
        val file = lock(secret, "correct horse")
        assertTrue("doesn't open" in refusal(file, "Correct horse"))
        listOf(file.size / 2, file.size - 1).forEach { i ->
            val changed = file.copyOf().also { it[i] = (it[i].toInt() xor 1).toByte() }
            assertTrue("byte $i", "damaged" in refusal(changed, "correct horse"))
        }
        assertTrue("damaged" in refusal(file.copyOf(file.size - 100), "correct horse"))
        assertTrue("damaged" in refusal(file.copyOf(30), "correct horse"))
    }

    @Test
    fun aFileCantAskForTooMuchMemory() {
        val file = lock(secret, "pw", LOCK_WORK_FACTOR + 1)
        assertTrue("damaged" in refusal(file, "pw"))
    }

    private fun file() = lock(secret, "pw")

    @Test
    fun eachLockIsDifferentAndPlainCopiesAreNotLocked() {
        assertFalse(lock(secret, "same").contentEquals(lock(secret, "same")))
        assertFalse(isLocked("PK\u0003\u0004 a zip that is long enough".toByteArray().inputStream()))
        assertFalse(isLocked(ByteArray(3).inputStream()))
        assertTrue("reads its marker in pieces", isLocked(object : java.io.FilterInputStream(file().inputStream()) {
            override fun read(b: ByteArray, off: Int, len: Int) = super.read(b, off, minOf(len, 5))
        }))
    }

    @Test
    fun aWholeTendCopyRoundTripsLocked() {
        val backup = Backup(Profile(name = "Mum"), listOf(RoutineTask(1, "Lunch", "lunch", 1)), emptyList(),
            listOf(Observation(1, "sleep", "Restless", 1_765_000_000_000)), emptyList(), exportedAt = 1)
        val out = ByteArrayOutputStream()
        writeBackup(backup, "test", lockedOutput(out, "a good password", 10))
        val back = readBackup(open(out.toByteArray(), "a good password").inputStream()) { error("no photos") }
        assertEquals(backup.notes, back.notes)
        assertEquals(backup.tasks, back.tasks)
        assertEquals("Mum", back.profile.name)
    }

    @Test
    fun newPasswordsAreCheckedInPlainWords() {
        assertEquals("Use at least 8 characters.", lockProblem("short", "short"))
        assertEquals("The two passwords don't match.", lockProblem("long enough", "long enougj"))
        assertNull(lockProblem("long enough", "long enough"))
    }

    @Test
    fun settingsSaysWhenACopyWasLastSaved() {
        val saved = 1_765_000_000_000 // 6 December 2025, 05:46 UTC
        val never = "Everything in Tend, to a file you choose"
        assertEquals("Last saved 6 December 2025", lastSaved(saved, now = saved, zone = ZoneOffset.UTC))
        assertEquals("not saved yet", never, lastSaved(0, now = saved, zone = ZoneOffset.UTC))
        assertEquals("a date still to come", never, lastSaved(saved + 1, now = saved, zone = ZoneOffset.UTC))
    }

    @Test
    fun aCopyThreeMonthsOldGetsAGentleNudge() {
        val saved = 1_765_000_000_000 // 6 December 2025, 05:46 UTC
        val threeMonthsOn = saved + 90L * 24 * 60 * 60 * 1000 // 6 March 2026, 05:46 UTC
        assertEquals("Last saved 6 December 2025", lastSaved(saved, now = threeMonthsOn - 1, zone = ZoneOffset.UTC))
        assertEquals("Last saved 6 December 2025. It may be time for a new one.", lastSaved(saved, now = threeMonthsOn, zone = ZoneOffset.UTC))
    }
}
