package com.burixer85.minevera.core.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.data.local.AppDatabase
import com.burixer85.minevera.core.data.repository.RoomFoodRepository
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.testing.FakeRemoteFridge
import com.burixer85.minevera.testing.FakeSharedPhotos
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class FridgeSyncTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: RoomFoodRepository
    private val remote = FakeRemoteFridge()
    private val photos = FakeSharedPhotos()
    private val clock = Clock.fixed(Instant.parse("2026-12-19T10:00:00Z"), ZoneOffset.UTC)
    private val date = LocalDate.of(2027, 1, 12)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = RoomFoodRepository(db, clock)
    }

    @After
    fun tearDown() = db.close()

    private fun item(name: String = "Yogur griego", quantity: Int = 2, imageUrl: String? = null) = NewFoodItem(
        barcode = null, name = name, brand = null, imageUrl = imageUrl, packageSize = null, emoji = "🥣",
        expiryDate = date, dateSource = DateSource.MANUAL, location = StorageLocation.FRIDGE, quantity = quantity,
    )

    private fun remoteItem(syncId: String, name: String = "Leche", quantity: Int = 1, imageUrl: String? = null, photo: String? = null, photoId: String? = null) =
        RemoteItem(
            syncId = syncId, photo = photo, photoId = photoId, barcode = null, name = name, brand = null, imageUrl = imageUrl, packageSize = null,
            emoji = "🥛", expiryDate = date, dateSource = DateSource.MANUAL, location = StorageLocation.FRIDGE,
            quantity = quantity, addedAt = Instant.parse("2026-12-18T09:00:00Z"),
        )

    /** Waits in real time: the database answers on its own threads. */
    private suspend fun <T> eventually(block: suspend () -> T): T =
        withContext(Dispatchers.Default.limitedParallelism(1)) { withTimeout(5_000) { block() } }

    private val rows get() = db.foodItemDao().observeAll()

    private fun kotlinx.coroutines.test.TestScope.startSync() =
        backgroundScope.launch { FridgeSync(db, remote, photos).run("home") }

    @Test
    fun `an item added here is handed to the shared fridge`() = runTest {
        repo.saveShopping(listOf(item()))
        startSync()

        val put = eventually { remote.puts.first { it.isNotEmpty() } }.single()
        assertEquals("Yogur griego", put.name)
        assertEquals(2, put.quantity)
        eventually { rows.first { it.single().pendingSync.not() } }
    }

    @Test
    fun `an item changed while it was being handed over is handed over again`() = runTest {
        repo.saveShopping(listOf(item()))
        val gate = CompletableDeferred<Unit>().also { remote.putGate = it }
        startSync()
        val id = rows.first().single().id
        assertEquals(2, eventually { remote.puts.first { it.size == 1 } }.single().quantity)

        repo.consume(id, 1, ConsumptionOutcome.EATEN)
        gate.complete(Unit)

        val puts = eventually { remote.puts.first { it.size == 2 } }
        assertEquals(1, puts.last().quantity)
        eventually { rows.first { it.single().pendingSync.not() } }
    }

    @Test
    fun `an item removed here is removed from the shared fridge`() = runTest {
        repo.saveShopping(listOf(item()))
        val row = rows.first().single()
        repo.delete(row.id)
        startSync()

        assertEquals(listOf(row.syncId), eventually { remote.removals.first { it.isNotEmpty() } })
        eventually { db.deletedItemDao().observeAll().first { it.isEmpty() } }
    }

    @Test
    fun `an item added on the other phone shows up here`() = runTest {
        startSync()

        remote.otherPhone(RemoteChange.Upsert(remoteItem("milk")))

        val row = eventually { rows.first { it.isNotEmpty() } }.single()
        assertEquals("Leche", row.name)
        assertEquals("milk", row.syncId)
        assertTrue(!row.pendingSync)
    }

    @Test
    fun `an opened pack is opened on both phones`() = runTest {
        val opened = LocalDate.of(2026, 12, 19)
        startSync()

        remote.otherPhone(RemoteChange.Upsert(remoteItem("milk").copy(openedAt = opened)))

        val row = eventually { rows.first { it.isNotEmpty() } }.single()
        assertEquals(opened, row.openedAt)
        db.foodItemDao().update(row.copy(name = "Leche entera", pendingSync = true, version = row.version + 1))
        val put = eventually { remote.puts.first { it.isNotEmpty() } }.last()
        assertEquals(opened, put.openedAt)
    }

    @Test
    fun `a change from the other phone does not undo one made here that is still on its way`() = runTest {
        remote.putGate = CompletableDeferred()
        repo.saveShopping(listOf(item(name = "Yogur natural")))
        val local = rows.first().single()
        startSync()

        remote.otherPhone(RemoteChange.Upsert(remoteItem(local.syncId, name = "Yogur viejo")))
        remote.otherPhone(RemoteChange.Upsert(remoteItem("milk")))
        eventually { rows.first { it.size == 2 } }

        assertEquals("Yogur natural", db.foodItemDao().getBySyncId(local.syncId)?.name)
    }

    @Test
    fun `an item taken out on the other phone goes away here`() = runTest {
        startSync()
        remote.otherPhone(RemoteChange.Upsert(remoteItem("milk")))
        eventually { rows.first { it.isNotEmpty() } }

        remote.otherPhone(RemoteChange.Removed("milk"))

        eventually { rows.first { it.isEmpty() } }
    }

    @Test
    fun `an item removed here does not come back from an old copy`() = runTest {
        repo.saveShopping(listOf(item()))
        val row = rows.first().single()
        repo.delete(row.id)
        remote.otherPhone(RemoteChange.Upsert(remoteItem(row.syncId)), RemoteChange.Upsert(remoteItem("milk")))
        startSync()

        eventually { rows.first { it.isNotEmpty() } }
        assertNull(db.foodItemDao().getBySyncId(row.syncId))
    }

    @Test
    fun `a picture from this phone's gallery stays on this phone`() = runTest {
        repo.saveShopping(listOf(item(imageUrl = "file:///data/pictures/yogur.jpg")))
        val local = rows.first().single()
        startSync()

        assertNull(eventually { remote.puts.first { it.isNotEmpty() } }.single().imageUrl)
        eventually { rows.first { it.single().pendingSync.not() } }

        remote.otherPhone(RemoteChange.Upsert(remoteItem(local.syncId, name = "Yogur griego", quantity = 1)))
        val updated = eventually { rows.first { it.single().quantity == 1 } }.single()
        assertEquals("file:///data/pictures/yogur.jpg", updated.imageUrl)
    }
    @Test
    fun `a picture taken on this phone travels small to the other phone`() = runTest {
        repo.saveShopping(listOf(item(imageUrl = "file:///data/images/crema.jpg")))
        startSync()

        val put = eventually { remote.puts.first { it.isNotEmpty() } }.single()
        assertNull(put.imageUrl)
        assertEquals("small:file:///data/images/crema.jpg", put.photo)
        assertEquals("crema", put.photoId)
    }

    @Test
    fun `a picture taken on the other phone shows up here`() = runTest {
        startSync()

        remote.otherPhone(RemoteChange.Upsert(remoteItem("cream", name = "Crema catalana", photo = "jpeg", photoId = "crema")))

        val row = eventually { rows.first { it.isNotEmpty() } }.single()
        assertEquals("file:///images/shared-crema.jpg", row.imageUrl)
        assertEquals(listOf("crema" to "jpeg"), photos.kept)
    }

    @Test
    fun `the picture taken here is kept whole, not swapped for its small copy`() = runTest {
        repo.saveShopping(listOf(item(imageUrl = "file:///data/images/crema.jpg")))
        val local = rows.first().single()
        startSync()
        eventually { rows.first { it.single().pendingSync.not() } }

        remote.otherPhone(
            RemoteChange.Upsert(remoteItem(local.syncId, name = "Yogur griego", quantity = 1, photo = "jpeg", photoId = "crema")),
        )

        val updated = eventually { rows.first { it.single().quantity == 1 } }.single()
        assertEquals("file:///data/images/crema.jpg", updated.imageUrl)
        assertTrue(photos.kept.isEmpty())
    }

    @Test
    fun `a small copy received here travels on with the same picture id`() = runTest {
        repo.saveShopping(listOf(item(imageUrl = "file:///data/images/shared-crema.jpg")))
        startSync()

        assertEquals("crema", eventually { remote.puts.first { it.isNotEmpty() } }.single().photoId)
    }
}
