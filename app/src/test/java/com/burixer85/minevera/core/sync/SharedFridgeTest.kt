package com.burixer85.minevera.core.sync

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.data.local.AppDatabase
import com.burixer85.minevera.core.data.repository.RoomFoodRepository
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.testing.FakeHouseholdService
import com.burixer85.minevera.testing.FakeRemoteFridge
import com.burixer85.minevera.testing.FakeSharedPhotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class SharedFridgeTest {

    @get:Rule val tmp = TemporaryFolder()

    private lateinit var db: AppDatabase
    private lateinit var repo: RoomFoodRepository
    private val service = FakeHouseholdService()
    private val remote = FakeRemoteFridge()
    private val keys = FirebaseKeys("key", "1:2:android:3", "mi-nevera")

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = RoomFoodRepository(db, Clock.fixed(Instant.parse("2026-12-19T10:00:00Z"), ZoneOffset.UTC))
    }

    @After
    fun tearDown() = db.close()

    private fun TestScope.sharedFridge(keys: FirebaseKeys = this@SharedFridgeTest.keys) = SharedFridge(
        keys = keys, service = service,
        store = HouseholdStore(PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("share.preferences_pb") }),
        db = db, sync = FridgeSync(db, remote, FakeSharedPhotos()),
    )

    private suspend fun <T> eventually(block: suspend () -> T): T =
        withContext(Dispatchers.Default.limitedParallelism(1)) { withTimeout(5_000) { block() } }

    private suspend fun addYogurts() = repo.saveShopping(
        listOf(
            NewFoodItem(
                barcode = null, name = "Yogur", brand = null, imageUrl = null, packageSize = null, emoji = "🥣",
                expiryDate = LocalDate.of(2027, 1, 12), dateSource = DateSource.MANUAL,
                location = StorageLocation.FRIDGE, quantity = 2,
            ),
        ),
    )

    @Test
    fun `without Firebase there is nothing to share`() = runTest {
        assertEquals(ShareState.Unavailable, sharedFridge(FirebaseKeys("", "", "")).state.first())
    }

    @Test
    fun `a phone starts with its fridge not shared`() = runTest {
        assertEquals(ShareState.Off, sharedFridge().state.first())
    }

    @Test
    fun `creating a shared fridge shows its code`() = runTest {
        val fridge = sharedFridge()

        fridge.create()

        assertEquals(ShareState.On("KXM4TP"), fridge.state.first { it is ShareState.On })
    }

    @Test
    fun `sharing hands over everything already in the fridge, and forgets older deletions`() = runTest {
        addYogurts()
        val row = db.foodItemDao().observeAll().first().single()
        db.foodItemDao().markSynced(row.syncId, row.version)
        db.deletedItemDao().insert(com.burixer85.minevera.core.data.local.entity.DeletedItemEntity("old", Instant.EPOCH))
        val fridge = sharedFridge()

        fridge.create()

        assertTrue(db.foodItemDao().observeAll().first().single().pendingSync)
        assertTrue(db.deletedItemDao().observeAll().first().isEmpty())
    }

    @Test
    fun `joining with the code of a shared fridge shares it`() = runTest {
        service.households["KXM4TP"] = Household("home-1", "KXM4TP")
        val fridge = sharedFridge()

        assertEquals(JoinResult.Joined, fridge.join(" kxm4tp"))
        assertEquals(ShareState.On("KXM4TP"), fridge.state.first { it is ShareState.On })
    }

    @Test
    fun `a code nobody created joins nothing`() = runTest {
        val fridge = sharedFridge()

        assertEquals(JoinResult.NotFound, fridge.join("ZZZZZZ"))
        assertEquals(ShareState.Off, fridge.state.first())
    }

    @Test
    fun `leaving keeps the fridge on this phone and stops sharing it`() = runTest {
        addYogurts()
        val fridge = sharedFridge()
        fridge.create()

        fridge.leave()

        assertEquals(ShareState.Off, fridge.state.first { it == ShareState.Off })
        assertEquals(listOf("home-1"), service.left)
        assertEquals(1, db.foodItemDao().observeAll().first().size)
    }

    @Test
    fun `once shared the fridge keeps in step`() = runTest {
        addYogurts()
        val fridge = sharedFridge()
        fridge.start(backgroundScope)

        fridge.create()

        assertEquals("Yogur", eventually { remote.puts.first { it.isNotEmpty() } }.single().name)
    }

    @Test
    fun `a lost connection is tried again`() = runTest {
        remote.failures = 1
        val fridge = sharedFridge()
        fridge.start(backgroundScope)
        fridge.create()

        remote.otherPhone(com.burixer85.minevera.core.sync.RemoteChange.Upsert(milk()))

        assertEquals("Leche", eventually { db.foodItemDao().observeAll().first { it.isNotEmpty() } }.single().name)
    }

    private fun milk() = RemoteItem(
        syncId = "milk", barcode = null, name = "Leche", brand = null, imageUrl = null, packageSize = null, emoji = "🥛",
        expiryDate = LocalDate.of(2027, 1, 12), dateSource = DateSource.MANUAL, location = StorageLocation.FRIDGE,
        quantity = 1, addedAt = Instant.EPOCH,
    )
}
