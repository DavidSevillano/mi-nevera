package com.burixer85.minevera.image.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.burixer85.minevera.core.sync.SharedPhotos
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/**
 * Pictures the user takes or picks for a product, kept inside the app so they stay even if the
 * original is deleted from the gallery. A picture is referred to by its file:// address.
 */
class LocalImageStore @Inject constructor(@ApplicationContext private val context: Context) : SharedPhotos {

    /** An empty file for the camera app to write to: [uri] is handed to the camera, [address] shows the result. */
    class NewPhoto(val uri: Uri, val address: String)

    fun newPhoto(): NewPhoto {
        val file = newFile()
        return NewPhoto(FileProvider.getUriForFile(context, "${context.packageName}.images", file), Uri.fromFile(file).toString())
    }

    /** Removes a picture that was never used, e.g. the camera was closed without taking it. */
    fun discard(address: String) {
        Uri.parse(address).path?.let { File(it).delete() }
    }

    /** Copies a picture picked from the gallery; null when it cannot be read. */
    suspend fun import(source: Uri): String? = withContext(Dispatchers.IO) {
        val file = newFile()
        try {
            val input = context.contentResolver.openInputStream(source)
            if (input == null) {
                file.delete()
                return@withContext null
            }
            input.use { from -> file.outputStream().use { from.copyTo(it) } }
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            file.delete()
            null
        }
    }

    /** Deletes every picture of the app made before [olderThan] whose address is not in [keep]. */
    suspend fun deleteAllBut(keep: Set<String>, olderThan: Instant) = withContext(Dispatchers.IO) {
        directory().listFiles().orEmpty()
            .filter { it.lastModified() < olderThan.toEpochMilli() && Uri.fromFile(it).toString() !in keep }
            .forEach { it.delete() }
    }

    /** At most [SHARED_SIZE] pixels on its longest side, upright even when the camera saved it sideways. */
    override suspend fun shrink(address: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val path = Uri.parse(address).path ?: return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            if (longest <= 0) return@runCatching null
            var sample = 1
            while (longest / (sample * 2) >= SHARED_SIZE) sample *= 2
            val decoded = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: return@runCatching null
            val scale = minOf(1f, SHARED_SIZE.toFloat() / maxOf(decoded.width, decoded.height))
            val matrix = Matrix().apply {
                postScale(scale, scale)
                postRotate(rotation(path).toFloat())
            }
            val small = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            val bytes = ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, SHARED_QUALITY, it) }
            Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    override suspend fun keep(photoId: String, photo: String): String? = withContext(Dispatchers.IO) {
        // The id comes from another phone: only a plain file name is let in.
        if (!photoId.matches(Regex("[A-Za-z0-9-]+"))) return@withContext null
        runCatching {
            val file = File(directory().apply { mkdirs() }, "shared-$photoId.jpg")
            file.writeBytes(Base64.decode(photo, Base64.DEFAULT))
            Uri.fromFile(file).toString()
        }.getOrNull()
    }

    private fun rotation(path: String): Int =
        when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

    private fun directory(): File = File(context.filesDir, DIRECTORY)

    private fun newFile(): File = File(directory().apply { mkdirs() }, "${UUID.randomUUID()}.jpg")

    private companion object {
        const val DIRECTORY = "images"
        const val SHARED_SIZE = 480
        const val SHARED_QUALITY = 70
    }
}
