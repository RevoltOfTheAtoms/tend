package app.tend.data

import java.io.DataInputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/*
 * A saved copy locked with a password: AES-256-GCM, with the key made from the password by
 * PBKDF2-HMAC-SHA256. All of it is built into Android 8 and later, so nothing is added to the app.
 *
 * File: "TENDLOCK", format byte, iterations (4 bytes), 16-byte salt, 12-byte IV, then the encrypted
 * zip with GCM's tag at its end. The header is authenticated too, so changing any byte of the file
 * makes it refuse to open. There is no way back in without the password, by design.
 */

private val MAGIC = "TENDLOCK".toByteArray()
private const val LOCK_FORMAT: Byte = 1
private const val SALT_BYTES = 16
private const val IV_BYTES = 12
private const val HEADER_BYTES = 8 + 1 + 4 + SALT_BYTES + IV_BYTES
const val LOCK_ITERATIONS = 600_000 // OWASP's figure for PBKDF2-HMAC-SHA256; a second or two on an older phone
private const val MAX_ITERATIONS = 10_000_000 // a file can't ask for hours of work
private const val MAX_LOCKED_BYTES = 512L * 1024 * 1024
const val MIN_PASSWORD = 8

/** True when [head], the first bytes of a file, start like a locked copy. */
fun isLocked(head: ByteArray): Boolean = head.size >= MAGIC.size && head.copyOf(MAGIC.size).contentEquals(MAGIC)

private fun key(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
    val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
    try {
        return SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES")
    } finally {
        spec.clearPassword()
    }
}

/** Wraps [out] so what is written through it is locked with [password]. Close it to finish the file. */
fun lockedOutput(out: OutputStream, password: String, iterations: Int = LOCK_ITERATIONS): OutputStream {
    val random = SecureRandom()
    val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
    val iv = ByteArray(IV_BYTES).also(random::nextBytes)
    val header = ByteBuffer.allocate(HEADER_BYTES).put(MAGIC).put(LOCK_FORMAT).putInt(iterations).put(salt).put(iv).array()
    val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
        init(Cipher.ENCRYPT_MODE, key(password, salt, iterations), GCMParameterSpec(128, iv))
        updateAAD(header)
    }
    out.write(header)
    return CipherOutputStream(out, cipher)
}

/**
 * The zip inside a locked copy, or a [BackupException] if [password] is wrong or the file was changed.
 * shortcut: decrypts in memory (GCM checks the whole file before giving any of it back), so a copy
 * needs about its own size in free memory; stream through a temp file if copies grow past ~100 MB.
 */
fun unlock(input: InputStream, password: String): ByteArray {
    val data = DataInputStream(input)
    val header = ByteArray(HEADER_BYTES)
    try {
        data.readFully(header)
    } catch (e: java.io.EOFException) {
        throw BackupException("This locked copy is damaged.")
    }
    val buffer = ByteBuffer.wrap(header)
    if (!isLocked(header)) throw BackupException("This isn't a locked Tend copy.")
    buffer.position(MAGIC.size)
    if (buffer.get() != LOCK_FORMAT) throw BackupException("This copy was locked by a newer Tend. Update Tend, then restore it.")
    val iterations = buffer.int
    if (iterations !in 1..MAX_ITERATIONS) throw BackupException("This locked copy is damaged.")
    val salt = ByteArray(SALT_BYTES).also(buffer::get)
    val iv = ByteArray(IV_BYTES).also(buffer::get)
    val body = java.io.ByteArrayOutputStream()
    val chunk = ByteArray(64 * 1024)
    while (true) {
        val read = data.read(chunk)
        if (read < 0) break
        if (body.size() + read > MAX_LOCKED_BYTES) throw BackupException("This file is too large to be a Tend copy.")
        body.write(chunk, 0, read)
    }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
        init(Cipher.DECRYPT_MODE, key(password, salt, iterations), GCMParameterSpec(128, iv))
        updateAAD(header)
    }
    return try {
        cipher.doFinal(body.toByteArray())
    } catch (e: AEADBadTagException) {
        throw BackupException("That password doesn't open this copy.")
    }
}
