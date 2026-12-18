package com.burixer85.minevera.scan.domain

import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.StorageLocation
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.LocalDate

/** The shopping session as it was last written, so it survives Android closing the app mid-shopping. */
data class SavedSession(val startedAt: Instant?, val nextId: Long, val items: List<ScannedItem>)

/** Keeps the session in progress in a small JSON file in the app's private storage. */
class SessionFile(private val file: File) {

    fun read(): SavedSession? = try {
        if (file.exists()) json.decodeFromString<Stored>(file.readText()).toSession() else null
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    /** Writes [session], or deletes the file when it is null. */
    fun write(session: SavedSession?) {
        if (session == null) {
            file.delete()
            return
        }
        val tmp = File(file.path + ".tmp")
        tmp.writeText(json.encodeToString(Stored.serializer(), Stored.from(session)))
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    @Serializable
    private data class Stored(val startedAt: Long? = null, val nextId: Long, val items: List<StoredItem>) {
        fun toSession() = SavedSession(startedAt?.let(Instant::ofEpochMilli), nextId, items.map { it.toItem() })

        companion object {
            fun from(session: SavedSession) =
                Stored(session.startedAt?.toEpochMilli(), session.nextId, session.items.map(StoredItem::from))
        }
    }

    @Serializable
    private data class StoredItem(
        val tempId: Long,
        val barcode: String? = null,
        val name: String,
        val brand: String? = null,
        val imageUrl: String? = null,
        val packageSize: String? = null,
        val emoji: String,
        val expiryEpochDay: Long,
        val dateSource: DateSource,
        val confidence: Confidence,
        val location: StorageLocation,
        val quantity: Int,
    ) {
        fun toItem() = ScannedItem(
            tempId, barcode, name, brand, imageUrl, packageSize, emoji,
            LocalDate.ofEpochDay(expiryEpochDay), dateSource, confidence, location, quantity,
        )

        companion object {
            fun from(item: ScannedItem) = StoredItem(
                item.tempId, item.barcode, item.name, item.brand, item.imageUrl, item.packageSize, item.emoji,
                item.expiryDate.toEpochDay(), item.dateSource, item.confidence, item.location, item.quantity,
            )
        }
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
