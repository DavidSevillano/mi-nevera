package com.burixer85.minevera.share.presentation

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.data.local.AppDatabase
import com.burixer85.minevera.core.sync.FirebaseKeys
import com.burixer85.minevera.core.sync.FridgeSync
import com.burixer85.minevera.core.sync.Household
import com.burixer85.minevera.core.sync.HouseholdStore
import com.burixer85.minevera.core.sync.SharedFridge
import com.burixer85.minevera.core.sync.ShareState
import com.burixer85.minevera.testing.FakeHouseholdService
import com.burixer85.minevera.testing.FakeRemoteFridge
import com.burixer85.minevera.testing.FakeSharedPhotos
import com.burixer85.minevera.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShareViewModelTest {

    @get:Rule val main = MainDispatcherRule()
    @get:Rule val tmp = TemporaryFolder()

    private lateinit var db: AppDatabase
    private val service = FakeHouseholdService()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() = db.close()

    private fun TestScope.viewModel() = ShareViewModel(
        SharedFridge(
            keys = FirebaseKeys("key", "1:2:android:3", "mi-nevera"), service = service,
            store = HouseholdStore(PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }),
            db = db, sync = FridgeSync(db, FakeRemoteFridge(), FakeSharedPhotos()),
        ),
    )

    @Test
    fun `creating shows the new code`() = runTest {
        val vm = viewModel()

        vm.onCreate()

        assertEquals(ShareState.On("KXM4TP"), vm.state.first { it.share is ShareState.On }.share)
    }

    @Test
    fun `a code nobody created is reported`() = runTest {
        val vm = viewModel()

        vm.onJoin("ZZZZZZ")

        assertEquals(ShareError.NotFound, vm.state.first { it.error != null }.error)
    }

    @Test
    fun `no connection is reported and can be tried again`() = runTest {
        service.offline = true
        val vm = viewModel()
        vm.onCreate()
        assertEquals(ShareError.Offline, vm.state.first { it.error != null }.error)

        service.offline = false
        vm.onCreate()

        val state = vm.state.first { it.share is ShareState.On }
        assertNull(state.error)
    }

    @Test
    fun `joining a household shares its fridge`() = runTest {
        service.households["KXM4TP"] = Household("home-1", "KXM4TP")
        val vm = viewModel()

        vm.onJoin("KXM4TP")

        assertEquals(ShareState.On("KXM4TP"), vm.state.first { it.share is ShareState.On }.share)
    }
}
