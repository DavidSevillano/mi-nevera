package com.burixer85.minevera.core.sync

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirebaseKeysTest {

    @Test
    fun `all three values make the keys complete`() {
        assertTrue(FirebaseKeys(apiKey = "key", appId = "1:2:android:3", projectId = "mi-nevera").isComplete)
    }

    @Test
    fun `a build without the values has no Firebase`() {
        assertFalse(FirebaseKeys(apiKey = "", appId = "1:2:android:3", projectId = "mi-nevera").isComplete)
        assertFalse(FirebaseKeys(apiKey = "key", appId = " ", projectId = "mi-nevera").isComplete)
        assertFalse(FirebaseKeys(apiKey = "key", appId = "1:2:android:3", projectId = "").isComplete)
    }
}
