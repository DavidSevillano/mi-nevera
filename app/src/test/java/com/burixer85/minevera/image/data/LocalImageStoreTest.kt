package com.burixer85.minevera.image.data

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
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
}
