package com.burixer85.minevera.image.data

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.scan.domain.Confidence
import com.burixer85.minevera.scan.domain.ScannedItem
import com.burixer85.minevera.scan.domain.SessionFile
import com.burixer85.minevera.scan.domain.ShoppingSessionStore
import com.burixer85.minevera.testing.FakeFoodRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class UnusedImageCleanerTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val images = LocalImageStore(context)
    private val clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC)
    private val repo = FakeFoodRepository(clock)
    private val session = ShoppingSessionStore(
        clock,
        SessionFile(File.createTempFile("session", ".json").apply { delete(); deleteOnExit() }),
    )
    private val cleaner = UnusedImageCleaner(images, repo, session, clock)

    private suspend fun picture(): String {
        val picked = File.createTempFile("gallery", ".jpg").apply { writeBytes(byteArrayOf(1)); deleteOnExit() }
        return images.import(Uri.fromFile(picked))!!
    }

    private fun file(address: String) = File(Uri.parse(address).path!!)

    private fun String.madeDaysAgo(days: Long) = apply {
        file(this).setLastModified(clock.millis() - days * 24 * 60 * 60 * 1000)
    }

    private fun exists(address: String) = File(Uri.parse(address).path!!).exists()

    @Test
    fun `pictures no product uses any more are deleted`() = runTest {
        val replaced = picture().madeDaysAgo(2)

        cleaner.clean()

        assertEquals(false, exists(replaced))
    }

    @Test
    fun `a picture just taken is kept while its product is not saved yet`() = runTest {
        val justTaken = picture().madeDaysAgo(0)

        cleaner.clean()

        assertEquals(true, exists(justTaken))
    }

    @Test
    fun `pictures of saved products, my products and the scan in progress are kept`() = runTest {
        val saved = picture().madeDaysAgo(2)
        val known = picture().madeDaysAgo(2)
        val scanning = picture().madeDaysAgo(2)
        repo.items.value = listOf(
            FoodItem(
                id = 1, barcode = null, name = "Leche", brand = null, imageUrl = saved, packageSize = null, emoji = "🥛",
                expiryDate = LocalDate.of(2027, 1, 1), dateSource = DateSource.MANUAL, location = StorageLocation.FRIDGE,
                quantity = 1, addedAt = Instant.EPOCH,
            ),
        )
        repo.knownProducts.value = listOf(
            KnownProduct(null, "Pan", null, known, null, "🍞", StorageLocation.PANTRY),
        )
        session.start()
        session.add(
            ScannedItem(
                tempId = 0, barcode = null, name = "Queso", brand = null, imageUrl = scanning, packageSize = null,
                emoji = "🧀", expiryDate = LocalDate.of(2027, 1, 1), dateSource = DateSource.MANUAL,
                confidence = Confidence.HIGH, location = StorageLocation.FRIDGE, quantity = 1,
            ),
        )

        cleaner.clean()

        assertEquals(listOf(true, true, true), listOf(saved, known, scanning).map(::exists))
    }
}
