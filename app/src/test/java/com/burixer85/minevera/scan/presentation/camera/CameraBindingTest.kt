package com.burixer85.minevera.scan.presentation.camera

import androidx.lifecycle.Lifecycle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraBindingTest {

    @Test
    fun `binds while the screen is alive`() {
        assertTrue(canBindCamera(disposed = false, state = Lifecycle.State.RESUMED))
    }

    @Test
    fun `does not bind after the preview left the screen`() {
        assertFalse(canBindCamera(disposed = true, state = Lifecycle.State.RESUMED))
    }

    @Test
    fun `does not bind to a destroyed screen`() {
        assertFalse(canBindCamera(disposed = false, state = Lifecycle.State.DESTROYED))
    }
}
