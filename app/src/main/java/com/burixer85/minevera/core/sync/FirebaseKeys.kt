package com.burixer85.minevera.core.sync

import com.burixer85.minevera.BuildConfig

/**
 * The values that point the app at a Firebase project. They come from `local.properties` at build time and are
 * never committed: a build without them is the plain one-phone app, with no sharing.
 */
data class FirebaseKeys(val apiKey: String, val appId: String, val projectId: String) {

    val isComplete: Boolean get() = listOf(apiKey, appId, projectId).none { it.isBlank() }

    companion object {
        fun fromBuild() = FirebaseKeys(BuildConfig.FIREBASE_API_KEY, BuildConfig.FIREBASE_APP_ID, BuildConfig.FIREBASE_PROJECT_ID)
    }
}
