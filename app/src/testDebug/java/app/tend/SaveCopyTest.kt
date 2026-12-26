package app.tend

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import app.tend.data.isLocked
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** Saving over an older copy: families must never lose the one they had to a save that didn't work. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SaveCopyTest {
    private val app get() = ApplicationProvider.getApplicationContext<TendApp>()
    private val uri = Uri.parse("content://documents/document/copy")
    private val older = "last month's copy".toByteArray()
    private lateinit var documents: Documents

    @Before fun setUp() {
        documents = Robolectric.buildContentProvider(Documents::class.java).create("documents").get()
        documents.file.writeBytes(older)
    }

    private fun save() = runBlocking { runCatching { app.saveCopyTo(uri, "a good password") } }

    @Test fun aNewCopyTakesTheOlderOnesPlace() {
        assertTrue(save().isSuccess)
        assertTrue(documents.file.inputStream().use(::isLocked))
        val read = runBlocking { documents.file.inputStream().use { app.readCopy(it, "a good password") } }
        assertEquals(app.profile.profile.value.name, read.profile.name)
        assertTrue("nothing is left on the phone", File(app.filesDir, "opened").list().isNullOrEmpty())
    }

    @Test fun theOlderCopyStaysWhenTheNewOneCannotBeMade() {
        File(app.filesDir, "opened").apply { deleteRecursively(); writeText("in the way, like a full phone") }
        assertTrue(save().isFailure)
        assertArrayEquals(older, documents.file.readBytes())
    }

    @Test fun theOlderCopyStaysWhenItsPlaceCannotBeOpened() {
        documents.writable = false
        assertTrue(save().isFailure)
        assertArrayEquals(older, documents.file.readBytes())
    }

    @Test fun onlyAnEmptyFileIsClearedUp() = runBlocking {
        app.removeIfEmpty(uri)
        assertArrayEquals(older, documents.file.readBytes())
        documents.file.writeBytes(ByteArray(0))
        app.removeIfEmpty(uri)
        assertFalse(documents.file.exists())
    }
}

/** Stands in for the phone's Files app, with one document. */
class Documents : ContentProvider() {
    val file: File = File.createTempFile("document", null)
    var writable = true

    override fun onCreate() = true
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if ("w" in mode && !writable) throw FileNotFoundException("read only")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))
    }
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        if (method != "android:deleteDocument" || !file.delete()) throw IOException("can't $method")
        return Bundle()
    }
    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
}
