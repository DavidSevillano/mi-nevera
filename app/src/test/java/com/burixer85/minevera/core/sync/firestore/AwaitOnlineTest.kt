package com.burixer85.minevera.core.sync.firestore

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class AwaitOnlineTest {

    @Test
    fun `a write the server accepted is not a connection problem, even with nothing to return`() = runTest {
        assertNull(Tasks.forResult<Void?>(null).awaitOnline())
    }

    @Test
    fun `a value from the server comes back`() = runTest {
        assertEquals("ok", Tasks.forResult("ok").awaitOnline())
    }

    @Test(expected = IOException::class)
    fun `no answer in time is a connection problem`() = runTest {
        TaskCompletionSource<String>().task.awaitOnline(timeoutMs = 100)
    }
}
