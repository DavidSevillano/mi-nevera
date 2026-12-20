package com.burixer85.minevera.image.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.robolectric.annotation.GraphicsMode
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LocalImageStoreTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val store = LocalImageStore(context)

    @Test
    fun `a gallery picture is copied into the app`() = runTest {
        val picked = File.createTempFile("gallery", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)); deleteOnExit() }

        val address = store.import(Uri.fromFile(picked))!!

        val copy = File(Uri.parse(address).path!!)
        assertEquals(File(context.filesDir, "images"), copy.parentFile)
        assertArrayEquals(byteArrayOf(1, 2, 3), copy.readBytes())
    }

    @Test
    fun `a picture that cannot be read is not kept`() = runTest {
        assertNull(store.import(Uri.fromFile(File(context.cacheDir, "missing.jpg"))))
        assertEquals(0, File(context.filesDir, "images").listFiles().orEmpty().size)
    }
    private fun photo(width: Int, height: Int): String {
        val file = File(context.filesDir, "images").apply { mkdirs() }.let { File(it, "crema.jpg") }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(200, 150, 60)) }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        return Uri.fromFile(file).toString()
    }

    @Test
    fun `a photo is shrunk small enough to share`() = runTest {
        val small = store.shrink(photo(3000, 4000))!!

        val bytes = Base64.decode(small, Base64.DEFAULT)
        val shared = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        assertEquals(480, maxOf(shared.width, shared.height))
        assertEquals(3f / 4f, shared.width.toFloat() / shared.height, 0.01f)
    }

    @Test
    fun `a photo that cannot be read is not shared`() = runTest {
        assertNull(store.shrink(Uri.fromFile(File(context.cacheDir, "missing.jpg")).toString()))
    }

    @Test
    fun `a photo from the other phone is kept in the app and shown from there`() = runTest {
        val small = store.shrink(photo(800, 600))!!

        val address = store.keep("crema", small)

        val kept = File(Uri.parse(address).path!!)
        assertEquals(File(File(context.filesDir, "images"), "shared-crema.jpg"), kept)
        assertArrayEquals(Base64.decode(small, Base64.DEFAULT), kept.readBytes())
    }
    @Test
    fun `a photo the camera saved sideways is shared upright`() = runTest {
        val address = photo(400, 300)
        ExifInterface(Uri.parse(address).path!!).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        val bytes = Base64.decode(store.shrink(address)!!, Base64.DEFAULT)
        val shared = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        assertEquals(300, shared.width)
        assertEquals(400, shared.height)
    }

    @Test
    fun `a photo id that is not a plain file name is not kept`() = runTest {
        assertNull(store.keep("../../databases/minevera", "AAAA"))
    }
}
