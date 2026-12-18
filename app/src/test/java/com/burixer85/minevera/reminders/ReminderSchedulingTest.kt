package com.burixer85.minevera.reminders

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class ReminderSchedulingTest {

    @get:Rule val tmp = TemporaryFolder()

    private val zone = ZoneId.of("Europe/Madrid")
    private lateinit var workManager: WorkManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        workManager = WorkManager.getInstance(context)
    }

    private fun TestScope.settings() =
        ReminderSettings(PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("reminder.preferences_pb") })

    private fun scheduler(settings: ReminderSettings, at: LocalDateTime) =
        ReminderScheduler(workManager, settings, Clock.fixed(at.atZone(zone).toInstant(), zone))

    private fun pending(): WorkInfo =
        workManager.getWorkInfosForUniqueWork("expiry-reminder").get().single { !it.state.isFinished }

    @Test
    fun `opening the app again keeps the reminder already scheduled`() = runTest {
        val settings = settings()
        scheduler(settings, LocalDateTime.of(2026, 12, 18, 20, 0)).schedule(replace = false)

        scheduler(settings, LocalDateTime.of(2026, 12, 19, 8, 30)).schedule(replace = false)

        assertEquals(Duration.ofHours(13).toMillis(), pending().initialDelayMillis)
    }

    @Test
    fun `choosing a new hour schedules a fresh reminder from now`() = runTest {
        val settings = settings()
        scheduler(settings, LocalDateTime.of(2026, 12, 18, 20, 0)).schedule(replace = false)
        val first = pending().id

        settings.setHour(19)
        scheduler(settings, LocalDateTime.of(2026, 12, 19, 10, 0)).schedule(replace = true)

        val next = pending()
        assertNotEquals(first, next.id)
        assertEquals(Duration.ofHours(9).toMillis(), next.initialDelayMillis)
    }
}
