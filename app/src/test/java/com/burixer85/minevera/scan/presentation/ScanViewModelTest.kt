package com.burixer85.minevera.scan.presentation

import app.cash.turbine.test
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.scan.domain.Confidence
import com.burixer85.minevera.scan.domain.ExpiryDateParser
import com.burixer85.minevera.scan.domain.FreshProduce
import com.burixer85.minevera.scan.domain.ProductInfo
import com.burixer85.minevera.scan.domain.ProductLookup
import com.burixer85.minevera.scan.domain.ScannedItem
import com.burixer85.minevera.scan.domain.ShoppingSessionStore
import com.burixer85.minevera.scan.domain.SessionFile
import com.burixer85.minevera.testing.FakeFoodRepository
import com.burixer85.minevera.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ScanViewModelTest {

    @get:Rule val main = MainDispatcherRule(StandardTestDispatcher())

    private val clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 18)
    private val sessionFile = SessionFile(File.createTempFile("session", ".json").apply { delete(); deleteOnExit() })
    private val store by lazy { ShoppingSessionStore(clock, sessionFile) }
    private val lookup = FakeLookup()

    private val milk = ProductInfo(
        barcode = MILK, name = "Leche entera", brand = "Pascual", packageSize = "1 L", imageUrl = null,
        emoji = "🥛", suggestedLocation = StorageLocation.FRIDGE,
    )

    private val repo = FakeFoodRepository(clock)

    private val panettone = KnownProduct(
        barcode = "8402001013447", name = "Panettone chocolate", brand = "MERCADONA", imageUrl = null,
        packageSize = "750 g", emoji = "🛒", location = StorageLocation.PANTRY,
    )

    private fun viewModel() = ScanViewModel(ExpiryDateParser(), lookup, store, repo, clock)

    private fun TestScope.scanBarcode(vm: ScanViewModel, code: String) {
        repeat(3) { vm.onBarcodes(listOf(code)) }
        runCurrent()
    }

    private fun TestScope.readDate(vm: ScanViewModel, vararg lines: String) {
        repeat(3) { vm.onTextLines(lines.toList()) }
        runCurrent()
    }

    private fun leftover(name: String) = ScannedItem(
        tempId = 0, barcode = null, name = name, brand = null, imageUrl = null, packageSize = null, emoji = "🥛",
        expiryDate = today.plusDays(3), dateSource = DateSource.MANUAL, confidence = Confidence.HIGH,
        location = StorageLocation.FRIDGE, quantity = 1,
    )

    @Test
    fun `products left from last time ask whether to go on or start over`() = runTest {
        store.start()
        store.add(leftover("Leche"))
        store.add(leftover("Pan"))

        val vm = viewModel()
        runCurrent()

        assertEquals(2, vm.state.value.leftFromLastTime)
    }

    @Test
    fun `going on keeps the products left from last time`() = runTest {
        // Left two days ago.
        ShoppingSessionStore(Clock.offset(clock, java.time.Duration.ofDays(-2)), sessionFile).run {
            start()
            add(leftover("Leche"))
        }
        val vm = viewModel()
        runCurrent()

        vm.onGoOnWithLastTime()

        assertEquals(0, vm.state.value.leftFromLastTime)
        assertEquals(listOf("Leche"), store.items.value.map { it.name })
        // The time on the "saved" screen counts from now, not from the day it was left.
        assertEquals(clock.instant(), store.startedAt)
    }

    @Test
    fun `starting over drops the products left from last time`() = runTest {
        store.start()
        store.add(leftover("Leche"))
        val vm = viewModel()
        runCurrent()

        vm.onStartOver()
        runCurrent()

        assertEquals(0, vm.state.value.leftFromLastTime)
        assertTrue(store.items.value.isEmpty())
        assertEquals(0, vm.state.value.sessionCount)
    }

    @Test
    fun `a fresh scan asks nothing`() = runTest {
        val vm = viewModel()
        runCurrent()

        assertEquals(0, vm.state.value.leftFromLastTime)
    }

    @Test
    fun `three equal barcode frames confirm the product and move to date step`() = runTest {
        lookup.products[MILK] = milk
        val vm = viewModel()

        vm.onBarcodes(listOf(MILK))
        vm.onBarcodes(listOf(MILK))
        assertEquals(ScanStep.PRODUCT, vm.state.value.step)

        vm.onBarcodes(listOf(MILK))
        runCurrent()

        val state = vm.state.value
        assertEquals(ScanStep.DATE, state.step)
        assertEquals("Leche entera", state.current!!.name)
        assertEquals("🥛", state.current!!.emoji)
        assertFalse(state.current!!.loading)
    }

    @Test
    fun `lookup failure keeps scanning with empty editable name`() = runTest {
        val vm = viewModel()

        scanBarcode(vm, UNKNOWN)

        val current = vm.state.value.current!!
        assertEquals(ScanStep.DATE, vm.state.value.step)
        assertEquals("", current.name)
        assertEquals("🛒", current.emoji)
        assertFalse(current.loading)

        vm.onManualName("Turrón")
        assertEquals("Turrón", vm.state.value.current!!.name)
    }

    @Test
    fun `slow lookup does not block reading the date`() = runTest {
        lookup.products[MILK] = milk
        lookup.delayMs = 4_000
        val vm = viewModel()

        scanBarcode(vm, MILK)
        assertTrue(vm.state.value.current!!.loading)
        readDate(vm, "25/12/2026")
        assertEquals(ScanStep.PRODUCT, vm.state.value.step)

        advanceTimeBy(4_001)

        assertEquals("Leche entera", store.items.value.single().name)
    }

    @Test
    fun `a slow lookup keeps the place chosen while it was loading`() = runTest {
        lookup.products[MILK] = milk
        lookup.delayMs = 4_000
        val vm = viewModel()
        scanBarcode(vm, MILK)
        readDate(vm, "25/12/2026")
        store.update(store.items.value.single().copy(location = StorageLocation.FREEZER))

        advanceTimeBy(4_001)

        val item = store.items.value.single()
        assertEquals("Leche entera", item.name)
        assertEquals(StorageLocation.FREEZER, item.location)
    }

    @Test
    fun `a code with the date in it adds the product in one go`() = runTest {
        lookup.products[MILK] = milk
        val vm = viewModel()

        scanBarcode(vm, "01084100000000171727013110AB")

        val item = store.items.value.single()
        assertEquals(MILK, item.barcode)
        assertEquals("Leche entera", item.name)
        assertEquals(LocalDate.of(2027, 1, 31), item.expiryDate)
        assertEquals(DateSource.SCANNED, item.dateSource)
        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
    }

    @Test
    fun `the same product with another date in its code is added again`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, "010841000000001717270131")
        advanceTimeBy(2_000)

        scanBarcode(vm, "010841000000001717270205")

        assertEquals(
            listOf(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 5)),
            store.items.value.map { it.expiryDate },
        )
    }

    @Test
    fun `codes that are not products are ignored`() = runTest {
        val vm = viewModel()

        scanBarcode(vm, "https://example.com/promo")

        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
        assertNull(vm.state.value.current)
    }

    @Test
    fun `confirmed date adds item, emits haptic and returns to product step`() = runTest {
        lookup.products[MILK] = milk
        val vm = viewModel()

        vm.effects.test {
            scanBarcode(vm, MILK)
            readDate(vm, "25/12/2026")

            assertEquals(ScanEffect.Haptic, awaitItem())
        }

        val item = store.items.value.single()
        assertEquals("Leche entera", item.name)
        assertEquals(LocalDate.of(2026, 12, 25), item.expiryDate)
        assertEquals(DateSource.SCANNED, item.dateSource)
        assertEquals(Confidence.HIGH, item.confidence)
        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
        assertNull(vm.state.value.current)
        assertEquals(1, vm.state.value.sessionCount)
    }

    @Test
    fun `date read between blurry frames is still confirmed`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)

        listOf("CAD 10/05/27", "", "CAD 10/05/27", "Panettone", "CAD 10/05/27").forEach { vm.onTextLines(listOf(it)) }
        runCurrent()

        assertEquals(LocalDate.of(2027, 5, 10), store.items.value.single().expiryDate)
    }

    @Test
    fun `tapping the detected date adds the product with it`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onTextLines(listOf("CAD 10/05/27"))

        vm.onAcceptDetectedDate()
        runCurrent()

        val item = store.items.value.single()
        assertEquals(LocalDate.of(2027, 5, 10), item.expiryDate)
        assertEquals(DateSource.SCANNED, item.dateSource)
        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
    }

    @Test
    fun `low confidence date is stored with LOW confidence`() = runTest {
        val vm = viewModel()

        scanBarcode(vm, MILK)
        readDate(vm, "12/01/2027", "15/02/2027")

        val item = store.items.value.single()
        assertEquals(LocalDate.of(2027, 2, 15), item.expiryDate)
        assertEquals(Confidence.LOW, item.confidence)
    }

    @Test
    fun `text is ignored while looking for a product`() = runTest {
        val vm = viewModel()

        readDate(vm, "25/12/2026")

        assertTrue(store.items.value.isEmpty())
        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
    }

    @Test
    fun `same barcode right after adding is ignored`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onManualDate(today.plusDays(5))
        runCurrent()

        advanceTimeBy(500)
        scanBarcode(vm, MILK)

        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
        assertEquals(1, store.items.value.size)
    }

    @Test
    fun `same barcode held in front of the camera is never added twice`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onManualDate(today.plusDays(5))
        runCurrent()

        repeat(30) {
            vm.onBarcodes(listOf(MILK))
            advanceTimeBy(200)
        }

        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
        assertEquals(1, store.items.value.size)
    }

    @Test
    fun `a short code read next to the product just added is ignored`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onManualDate(today.plusDays(5))
        runCurrent()

        repeat(5) {
            vm.onBarcodes(listOf(STRAY_EAN8, MILK))
            advanceTimeBy(200)
        }

        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
        assertEquals(1, store.items.value.size)
    }

    @Test
    fun `the full barcode wins over a shorter one in the same frame`() = runTest {
        val vm = viewModel()

        repeat(3) { vm.onBarcodes(listOf(STRAY_EAN8, MILK)) }
        runCurrent()

        assertEquals(MILK, vm.state.value.current?.barcode)
    }

    @Test
    fun `a product already scanned is not added again when it comes back into view`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onManualDate(today.plusDays(5))
        runCurrent()

        advanceTimeBy(5_000)
        scanBarcode(vm, MILK)

        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
        assertEquals(1, store.items.value.size)
    }

    @Test
    fun `a stray code next to an earlier product is ignored`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onManualDate(today.plusDays(5))
        scanBarcode(vm, UNKNOWN)
        vm.onManualDate(today.plusDays(9))
        runCurrent()
        advanceTimeBy(5_000)

        repeat(5) { vm.onBarcodes(listOf(STRAY_EAN8, MILK)) }
        runCurrent()

        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
        assertEquals(2, store.items.value.size)
    }

    @Test
    fun `cancel in date step drops the product without adding it`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)

        vm.onCancelProduct()
        scanBarcode(vm, MILK)

        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
        assertNull(vm.state.value.current)
        assertTrue(store.items.value.isEmpty())
    }

    @Test
    fun `frames are ignored while a dialog is open`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onPaused(true)

        readDate(vm, "25/12/2026")

        assertTrue(store.items.value.isEmpty())
        vm.onPaused(false)
        readDate(vm, "25/12/2026")
        assertEquals(1, store.items.value.size)
    }

    @Test
    fun `a date read wrong can be changed after the product is added`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onManualDate(today.plusDays(5))
        runCurrent()

        vm.onChangeLastDate(today.plusDays(40))

        val item = store.items.value.single()
        assertEquals(today.plusDays(40), item.expiryDate)
        assertEquals(DateSource.MANUAL, item.dateSource)
        assertEquals(Confidence.HIGH, item.confidence)
    }

    @Test
    fun `manual date is stored as manual with high confidence`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)

        vm.onManualDate(today.plusDays(9))
        runCurrent()

        val item = store.items.value.single()
        assertEquals(DateSource.MANUAL, item.dateSource)
        assertEquals(Confidence.HIGH, item.confidence)
    }

    @Test
    fun `plus one increments last item quantity`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onManualDate(today.plusDays(5))
        runCurrent()

        vm.onPlusOne()
        vm.onPlusOne()

        assertEquals(3, store.items.value.single().quantity)
    }

    @Test
    fun `other date asks again only for the date and keeps both units apart`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onManualDate(today.plusDays(5))
        runCurrent()
        val first = store.items.value.single()

        vm.onOtherDate()
        assertEquals(ScanStep.DATE, vm.state.value.step)
        assertEquals(first.name, vm.state.value.current?.name)
        vm.onManualDate(today.plusDays(9))
        runCurrent()

        val items = store.items.value
        assertEquals(2, items.size)
        assertEquals(listOf(MILK, MILK), items.map { it.barcode })
        assertEquals(listOf(first.name, first.name), items.map { it.name })
        assertEquals(listOf(today.plusDays(5), today.plusDays(9)), items.map { it.expiryDate })
        assertEquals(listOf(1, 1), items.map { it.quantity })
    }

    @Test
    fun `other date does nothing before any product is scanned`() = runTest {
        val vm = viewModel()

        vm.onOtherDate()

        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
    }

    @Test
    fun `manual date is highlighted after four seconds without a date`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)

        advanceTimeBy(3_900)
        assertFalse(vm.state.value.highlightManualDate)

        advanceTimeBy(200)
        assertTrue(vm.state.value.highlightManualDate)
    }

    @Test
    fun `fresh produce is added with estimated date`() = runTest {
        val vm = viewModel()

        vm.onFreshPicked(FreshProduce(R.string.fresh_bananas, "🍌", 5, StorageLocation.PANTRY), "Plátanos")
        runCurrent()

        val item = store.items.value.single()
        assertEquals("Plátanos", item.name)
        assertEquals(today.plusDays(5), item.expiryDate)
        assertEquals(DateSource.ESTIMATED, item.dateSource)
        assertEquals(StorageLocation.PANTRY, item.location)
    }

    @Test
    fun `manual entry adds item with manual date and chosen location`() = runTest {
        val vm = viewModel()

        vm.onManualEntry("Turrón", today.plusDays(60), StorageLocation.PANTRY)
        runCurrent()

        val item = store.items.value.single()
        assertEquals("Turrón", item.name)
        assertEquals(today.plusDays(60), item.expiryDate)
        assertEquals(DateSource.MANUAL, item.dateSource)
        assertEquals(StorageLocation.PANTRY, item.location)
    }

    @Test
    fun `finish with no items does not navigate`() = runTest {
        val vm = viewModel()

        vm.effects.test {
            vm.onFinish()
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun `finish with items goes to review`() = runTest {
        val vm = viewModel()
        scanBarcode(vm, MILK)
        vm.onManualDate(today.plusDays(5))
        runCurrent()

        vm.effects.test {
            vm.onFinish()
            runCurrent()
            assertEquals(ScanEffect.GoToReview, expectMostRecentItem())
        }
    }

    private class FakeLookup : ProductLookup {
        val products = mutableMapOf<String, ProductInfo>()
        var delayMs = 0L
        override suspend fun lookup(barcode: String): ProductInfo? {
            if (delayMs > 0) delay(delayMs)
            return products[barcode]
        }
    }

    private val steaks = KnownProduct(
        barcode = null, name = "Filetes de ternera", brand = null, imageUrl = "file:///steaks.jpg", packageSize = null,
        emoji = "🥩", location = StorageLocation.FRIDGE, usualDays = 3,
    )
    private val eggs = steaks.copy(name = "Huevos camperos", emoji = "🥚", imageUrl = null, usualDays = null)

    @Test
    fun `a product of mine with no date is added in one tap`() = runTest {
        val vm = viewModel()

        vm.onOwnProductPicked(steaks)

        val item = store.items.value.single()
        assertEquals("Filetes de ternera", item.name)
        assertEquals("file:///steaks.jpg", item.imageUrl)
        assertEquals(today.plusDays(3), item.expiryDate)
        assertEquals(DateSource.ESTIMATED, item.dateSource)
        assertEquals(ScanStep.PRODUCT, vm.state.value.step)
    }

    @Test
    fun `a product of mine with a date on the pack asks for it`() = runTest {
        val vm = viewModel()

        vm.onOwnProductPicked(eggs)

        assertEquals(ScanStep.DATE, vm.state.value.step)
        assertEquals("Huevos camperos", vm.state.value.current!!.name)
        assertTrue(store.items.value.isEmpty())
    }

    @Test
    fun `a product made in the scanner is kept for next time`() = runTest {
        val vm = viewModel()

        vm.onCreateProduct(steaks)
        runCurrent()

        assertEquals(listOf(steaks), repo.knownProducts.value)
        assertEquals(listOf("Filetes de ternera"), store.items.value.map { it.name })
    }

    @Test
    fun `only products without a barcode are offered as my own`() = runTest {
        repo.knownProducts.value = listOf(panettone, steaks)
        val vm = viewModel()
        runCurrent()

        assertEquals(listOf(steaks), vm.state.value.ownProducts)
    }

    @Test
    fun `products saved before are offered in the scanner`() = runTest {
        repo.knownProducts.value = listOf(panettone)
        val vm = viewModel()
        runCurrent()

        assertEquals(listOf(panettone), vm.state.value.knownProducts)
    }

    @Test
    fun `picking a product saved before only needs its date`() = runTest {
        val vm = viewModel()

        vm.onKnownProductPicked(panettone)
        assertEquals(ScanStep.DATE, vm.state.value.step)
        assertFalse(vm.state.value.current!!.loading)
        readDate(vm, "CAD 10/05/27")

        val item = store.items.value.single()
        assertEquals("Panettone chocolate", item.name)
        assertEquals("8402001013447", item.barcode)
        assertEquals(StorageLocation.PANTRY, item.location)
        assertEquals(LocalDate.of(2027, 5, 10), item.expiryDate)
    }

    @Test
    fun `a barcode saved before keeps the picture chosen for it`() = runTest {
        repo.knownProducts.value = listOf(panettone.copy(imageUrl = "file:///mine.jpg"))
        lookup.products[panettone.barcode!!] = ProductInfo(
            barcode = panettone.barcode!!, name = "Panettone", brand = null, packageSize = null,
            imageUrl = "https://off/other.jpg", emoji = "🛒", suggestedLocation = StorageLocation.FRIDGE,
        )
        val vm = viewModel()
        runCurrent()

        scanBarcode(vm, panettone.barcode!!)
        readDate(vm, "CAD 10/05/27")

        val item = store.items.value.single()
        assertEquals("file:///mine.jpg", item.imageUrl)
        assertEquals("Panettone chocolate", item.name)
        assertEquals(StorageLocation.PANTRY, item.location)
    }

    private companion object {
        const val MILK = "8410000000017"
        const val UNKNOWN = "8410000000999"
        const val STRAY_EAN8 = "01415490"
    }
}
