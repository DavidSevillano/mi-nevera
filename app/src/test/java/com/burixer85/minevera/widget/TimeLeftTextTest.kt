package com.burixer85.minevera.widget

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.TimeLeft
import com.burixer85.minevera.core.presentation.component.timeLeftText
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimeLeftTextTest {

    private val resources = ApplicationProvider.getApplicationContext<android.content.Context>().resources

    @Test
    fun `the widget says the time left like the app does`() {
        assertEquals("Caduca hoy", resources.timeLeftText(TimeLeft.Today))
        assertEquals("Quedan 5 días", resources.timeLeftText(TimeLeft.Days(5)))
    }
}
