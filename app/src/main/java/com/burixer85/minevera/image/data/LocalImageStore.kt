package com.burixer85.minevera.image.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

/**
 * Pictures the user takes or picks for a product, kept inside the app so they stay even if the
 * original is deleted from the gallery. A picture is referred to by its file:// address.
 */
class LocalImageStore @Inject constructor(@ApplicationContext private val context: Context) {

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

    private fun newFile(): File = File(File(context.filesDir, DIRECTORY).apply { mkdirs() }, "${UUID.randomUUID()}.jpg")

    private companion object {
        const val DIRECTORY = "images"
    }
}
