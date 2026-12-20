package com.burixer85.minevera.testing

import com.burixer85.minevera.core.sync.SharedPhotos

/** Shrinks by naming and keeps by remembering, so a test sees which picture went where. */
class FakeSharedPhotos : SharedPhotos {

    val kept = mutableListOf<Pair<String, String>>()

    override suspend fun shrink(address: String): String = "small:$address"

    override suspend fun keep(photoId: String, photo: String): String {
        kept += photoId to photo
        return "file:///images/shared-$photoId.jpg"
    }
}
