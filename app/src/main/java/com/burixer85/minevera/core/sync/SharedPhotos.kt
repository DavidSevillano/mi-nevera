package com.burixer85.minevera.core.sync

/**
 * Pictures taken on a phone are files only that phone has, so the shared fridge carries a small copy of them,
 * written as Base64 text.
 */
interface SharedPhotos {
    /** A small copy of the picture at [address], or null when it cannot be read. */
    suspend fun shrink(address: String): String?

    /** Keeps [photo], received from another phone, and returns its address here; null when it cannot be kept. */
    suspend fun keep(photoId: String, photo: String): String?
}
