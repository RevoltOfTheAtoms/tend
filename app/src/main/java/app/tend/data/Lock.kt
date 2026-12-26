package app.tend.data

import kage.Age
import kage.crypto.scrypt.ScryptIdentity
import kage.crypto.scrypt.ScryptRecipient
import kage.errors.CryptoException
import kage.errors.ParseException
import kage.errors.ScryptIdentityException
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/*
 * A copy locked with a password is a standard age file (age-encryption.org, password mode), written
 * by kage, a maintained open-source age library. Away from Tend, the age or rage tools open it too:
 * `age -d "Tend copy.tendlocked" > copy.zip`. A forgotten password can't be recovered.
 */

private val AGE_START = "age-encryption.org/v1\n".toByteArray()

// scrypt cost 2^16 needs 64 MB to lock or open a copy; age's default, 2^18, needs 256 MB, more than
// many phones give one app. age and rage open either.
const val LOCK_WORK_FACTOR = 16
const val MIN_PASSWORD = 8

/** True when the file in [input] starts like a locked copy. Reads only its first bytes. */
fun isLocked(input: InputStream): Boolean {
    val head = ByteArray(AGE_START.size)
    var got = 0
    while (got < head.size) { // InputStream.readNBytes needs Android 13
        val read = input.read(head, got, head.size - got)
        if (read < 0) return false
        got += read
    }
    return head.contentEquals(AGE_START)
}

/** Wraps [out] so what is written through it is locked with [password]. Close it to finish the file. */
fun lockedOutput(out: OutputStream, password: String, workFactor: Int = LOCK_WORK_FACTOR): OutputStream =
    Age.encryptStream(listOf(ScryptRecipient(password.toByteArray(), workFactor)), out)

/**
 * Opens the locked copy in [input] into [into], or throws a [BackupException] when [password] is
 * wrong or the file was changed. age checks every part, so [into] is whole once this returns.
 */
fun unlock(input: InputStream, password: String, into: File) {
    try {
        into.outputStream().use { Age.decryptStream(listOf(ScryptIdentity(password.toByteArray(), LOCK_WORK_FACTOR)), input, it) }
    } catch (e: ScryptIdentityException) {
        // kage wraps the failed unlock of the file key (a wrong password) as the cause; a bad header has none.
        throw BackupException(if (e.cause != null) "That password doesn't open this copy." else "This locked copy is damaged.")
    } catch (e: CryptoException) {
        throw BackupException("This locked copy is damaged.")
    } catch (e: ParseException) {
        throw BackupException("This locked copy is damaged.")
    }
}
