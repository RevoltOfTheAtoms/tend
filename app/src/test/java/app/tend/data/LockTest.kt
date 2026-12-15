package app.tend.data

import app.tend.ui.settings.lockProblem
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream

class LockTest {
    private val secret = "A copy of Mum's notes".repeat(5_000).toByteArray()

    private fun lock(data: ByteArray, password: String, iterations: Int = 1_000): ByteArray =
        ByteArrayOutputStream().also { out -> lockedOutput(out, password, iterations).use { it.write(data) } }.toByteArray()

    private fun refusal(file: ByteArray, password: String): String = try {
        unlock(file.inputStream(), password); fail("should be refused"); ""
    } catch (e: BackupException) {
        e.message.orEmpty()
    }

    @Test
    fun theRightPasswordOpensItAndNothingReadableIsLeft() {
        val file = lock(secret, "correct horse")
        assertTrue(isLocked(file))
        assertArrayEquals(secret, unlock(file.inputStream(), "correct horse"))
        assertFalse("no plain text inside", String(file).contains("Mum's notes"))
    }

    @Test
    fun theRealIterationCountWorks() {
        val file = lock(secret, "correct horse", LOCK_ITERATIONS)
        assertArrayEquals(secret, unlock(file.inputStream(), "correct horse"))
    }

    @Test
    fun aWrongPasswordOrAnyChangedByteIsRefused() {
        val file = lock(secret, "correct horse")
        assertTrue("doesn't open" in refusal(file, "Correct horse"))
        listOf(8, 10, 14, 30, 45, file.size / 2, file.size - 1).forEach { i -> // format, iterations, salt, IV, body, tag
            val changed = file.copyOf().also { it[i] = (it[i].toInt() xor 1).toByte() }
            assertTrue("byte $i", refusal(changed, "correct horse").isNotEmpty())
        }
        assertTrue("damaged" in refusal(file.copyOf(20), "correct horse"))
    }

    @Test
    fun aFileCantAskForEndlessWork() {
        val file = lock(secret, "pw").also { it[9] = 0x7F } // iterations' top byte
        assertTrue("damaged" in refusal(file, "pw"))
    }

    @Test
    fun eachLockIsDifferentAndPlainCopiesAreNotLocked() {
        assertFalse(lock(secret, "same").contentEquals(lock(secret, "same")))
        assertFalse(isLocked("PK\u0003\u0004 a zip".toByteArray()))
        assertFalse(isLocked(ByteArray(3)))
    }

    @Test
    fun aWholeTendCopyRoundTripsLocked() {
        val backup = Backup(Profile(name = "Mum"), listOf(RoutineTask(1, "Lunch", "lunch", 1)), emptyList(),
            listOf(Observation(1, "sleep", "Restless", 1_765_000_000_000)), emptyList(), exportedAt = 1)
        val out = ByteArrayOutputStream()
        writeBackup(backup, "test", lockedOutput(out, "a good password", 1_000))
        val zip = unlock(out.toByteArray().inputStream(), "a good password")
        val back = readBackup(zip.inputStream()) { error("no photos") }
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
}
