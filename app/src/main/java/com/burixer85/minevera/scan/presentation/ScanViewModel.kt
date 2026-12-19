package com.burixer85.minevera.scan.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.domain.repository.FoodRepository
import com.burixer85.minevera.core.presentation.component.shortLabel
import com.burixer85.minevera.scan.data.DEFAULT_PRODUCT_EMOJI
import com.burixer85.minevera.scan.domain.Confidence
import com.burixer85.minevera.scan.domain.ConsensusFilter
import com.burixer85.minevera.scan.domain.ExpiryDateParser
import com.burixer85.minevera.scan.domain.ParsedDate
import com.burixer85.minevera.scan.domain.FreshProduce
import com.burixer85.minevera.scan.domain.ProductInfo
import com.burixer85.minevera.scan.domain.ProductCode
import com.burixer85.minevera.scan.domain.ProductLookup
import com.burixer85.minevera.scan.domain.ScannedItem
import com.burixer85.minevera.scan.domain.ShoppingSessionStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/**
 * Drives the shopping scan: first a barcode (confirmed on three frames), then its expiry date,
 * then back to the next product. Nothing waits on the network: the product lookup fills in
 * the name whenever it answers, even if the date was already read.
 */
@HiltViewModel
class ScanViewModel @Inject constructor(
    private val parser: ExpiryDateParser,
    private val lookup: ProductLookup,
    private val store: ShoppingSessionStore,
    private val repository: FoodRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(ScanUiState())
    val state: StateFlow<ScanUiState> = _state.asStateFlow()

    private val _effects = Channel<ScanEffect>(Channel.BUFFERED)
    val effects: Flow<ScanEffect> = _effects.receiveAsFlow()

    private val barcodeFilter = ConsensusFilter<ProductCode>(FRAMES_TO_CONFIRM)
    private val dateFilter = ConsensusFilter<LocalDate>(FRAMES_TO_CONFIRM)

    private var coolingBarcode: String? = null
    private var cooldownJob: Job? = null
    private var highlightJob: Job? = null
    private var paused = false
    private var lastDetected: ParsedDate? = null

    init {
        val left = store.items.value.size
        if (left == 0) store.start() else _state.update { it.copy(leftFromLastTime = left) }
        viewModelScope.launch {
            store.items.collect { items ->
                _state.update {
                    it.copy(
                        lastAdded = items.lastOrNull(),
                        sessionThumbs = items.takeLast(MAX_THUMBS).map(ScannedItem::emoji),
                        sessionCount = items.size,
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.observeKnownProducts().collect { known -> _state.update { it.copy(knownProducts = known) } }
        }
    }

    private val today: LocalDate get() = LocalDate.now(clock)

    /**
     * Every barcode the camera read in one frame. A product already scanned in this session is never started
     * again (more units go through +1), and while one is in view the whole frame is ignored: a short code read
     * next to it is usually part of its own barcode misread at an angle. Otherwise a code with the date in it
     * wins, then the longest one. A code with the date in it (GS1) adds the product without the date step, and
     * the same product with another date in its code is a new line.
     */
    fun onBarcodes(raw: List<String>) {
        if (paused || _state.value.step != ScanStep.PRODUCT) return
        val codes = raw.mapNotNull(ProductCode::parse)
        if (codes.isEmpty()) return
        coolingBarcode?.takeIf { cooling -> codes.any { it.barcode == cooling } }?.let {
            // A product just dropped: keep ignoring it until it has been out of view for a moment.
            startCooldown(it)
            return
        }
        val scanned = store.items.value
        if (codes.any { code -> scanned.any { it.barcode == code.barcode && (code.expiry == null || it.expiryDate == code.expiry) } }) {
            return
        }
        val code = barcodeFilter.offer(codes.maxWith(compareBy({ it.expiry != null }, { it.barcode.length }))) ?: return
        val barcode = code.barcode
        val inCode = code.expiry

        // A product saved before keeps what the user gave it (name, picture, place): nothing to look up.
        val known = _state.value.knownProducts.find { it.barcode == barcode }
        if (known != null) {
            startDateStep(known.toCurrentProduct())
        } else {
            startDateStep(
                CurrentProduct(
                    barcode = barcode, name = "", brand = null, imageUrl = null, packageSize = null,
                    emoji = DEFAULT_PRODUCT_EMOJI, location = LOADING_LOCATION, loading = true,
                ),
            )
            viewModelScope.launch { applyLookup(barcode, lookup.lookup(barcode)) }
        }
        // The date came in the code: nothing left to scan. A slow lookup still fills in the name afterwards.
        if (inCode != null) addCurrent(inCode, DateSource.SCANNED, Confidence.HIGH)
    }

    fun onTextLines(lines: List<String>) {
        if (paused || _state.value.step != ScanStep.DATE) return
        val parsed = parser.parse(lines, today)
        if (parsed != null) {
            lastDetected = parsed
            _state.update { it.copy(detectedDateText = parsed.date.shortLabel()) }
        }
        val date = dateFilter.offer(parsed?.date) ?: return
        addCurrent(date, DateSource.SCANNED, parsed!!.confidence)
    }

    fun onManualDate(date: LocalDate) {
        if (_state.value.step != ScanStep.DATE) return
        addCurrent(date, DateSource.MANUAL, Confidence.HIGH)
    }

    fun onManualName(name: String) {
        _state.update { it.copy(current = it.current?.copy(name = name)) }
    }

    /** [name] is the produce's display name, resolved by the screen from [FreshProduce.nameRes]. */
    fun onFreshPicked(item: FreshProduce, name: String) {
        store.add(
            ScannedItem(
                tempId = 0, barcode = null, name = name, brand = null, imageUrl = null, packageSize = null,
                emoji = item.emoji, expiryDate = today.plusDays(item.days.toLong()),
                dateSource = DateSource.ESTIMATED, confidence = Confidence.HIGH,
                location = item.location, quantity = 1,
            ),
        )
        _effects.trySend(ScanEffect.Haptic)
    }

    /** Adds a product typed by hand, e.g. when the camera is not allowed. */
    fun onManualEntry(name: String, date: LocalDate, location: StorageLocation) {
        if (name.isBlank()) return
        store.add(
            ScannedItem(
                tempId = 0, barcode = null, name = name.trim(), brand = null, imageUrl = null, packageSize = null,
                emoji = DEFAULT_PRODUCT_EMOJI, expiryDate = date, dateSource = DateSource.MANUAL,
                confidence = Confidence.HIGH, location = location, quantity = 1,
            ),
        )
        _effects.trySend(ScanEffect.Haptic)
    }

    /** Uses the date shown on screen when the user taps it, without waiting for more frames. */
    fun onAcceptDetectedDate() {
        if (_state.value.step != ScanStep.DATE) return
        val detected = lastDetected ?: return
        addCurrent(detected.date, DateSource.SCANNED, detected.confidence)
    }

    /** A product saved before, picked from "my products": nothing to look up, only its date is missing. */
    fun onKnownProductPicked(product: KnownProduct) {
        if (_state.value.step != ScanStep.PRODUCT) return
        startDateStep(product.toCurrentProduct())
    }

    /** One of the user's own products: with a usual duration it goes straight in, otherwise only its date is missing. */
    fun onOwnProductPicked(product: KnownProduct) {
        if (_state.value.step != ScanStep.PRODUCT) return
        val days = product.usualDays ?: return startDateStep(product.toCurrentProduct())
        store.add(
            ScannedItem(
                tempId = 0, barcode = null, name = product.name, brand = product.brand, imageUrl = product.imageUrl,
                packageSize = product.packageSize, emoji = product.emoji, expiryDate = today.plusDays(days.toLong()),
                dateSource = DateSource.ESTIMATED, confidence = Confidence.HIGH, location = product.location, quantity = 1,
            ),
        )
        _effects.trySend(ScanEffect.Haptic)
    }

    /** A product made here by hand (eggs, a tapper…): kept for next time and added now. */
    fun onCreateProduct(product: KnownProduct) {
        if (product.name.isBlank()) return
        val trimmed = product.copy(name = product.name.trim())
        viewModelScope.launch { repository.saveProduct(trimmed) }
        onOwnProductPicked(trimmed)
    }

    private fun KnownProduct.toCurrentProduct() = CurrentProduct(
        barcode = barcode, name = name, brand = brand, imageUrl = imageUrl,
        packageSize = packageSize, emoji = emoji, location = location, loading = false,
    )

    private fun startDateStep(product: CurrentProduct) {
        dateFilter.reset()
        lastDetected = null
        _state.update {
            it.copy(step = ScanStep.DATE, current = product, detectedDateText = null, highlightManualDate = false)
        }
        highlightJob?.cancel()
        highlightJob = viewModelScope.launch {
            delay(HIGHLIGHT_MANUAL_AFTER_MS)
            _state.update { if (it.step == ScanStep.DATE) it.copy(highlightManualDate = true) else it }
        }
    }

    /** Drops the product being dated, e.g. a wrong barcode, without adding anything. */
    fun onCancelProduct() {
        val current = _state.value.current ?: return
        backToProductStep()
        current.barcode?.let(::startCooldown)
    }

    /** Stops reading frames while a dialog or sheet covers the camera. */
    fun onPaused(paused: Boolean) {
        this.paused = paused
    }

    fun onPlusOne() = store.incrementLast()

    /** The date of the last product was read wrong: the one the user picks replaces it. */
    fun onChangeLastDate(date: LocalDate) {
        val last = store.items.value.lastOrNull() ?: return
        store.update(last.copy(expiryDate = date, dateSource = DateSource.MANUAL, confidence = Confidence.HIGH))
    }

    fun onGoOnWithLastTime() {
        store.resume()
        _state.update { it.copy(leftFromLastTime = 0) }
    }

    fun onStartOver() {
        store.start()
        _state.update { it.copy(leftFromLastTime = 0) }
    }

    /** Another unit of the last product with a date of its own: only that date is left to scan. */
    fun onOtherDate() {
        if (_state.value.step != ScanStep.PRODUCT) return
        val last = store.items.value.lastOrNull() ?: return
        startDateStep(
            CurrentProduct(
                barcode = last.barcode, name = last.name, brand = last.brand, imageUrl = last.imageUrl,
                packageSize = last.packageSize, emoji = last.emoji, location = last.location, loading = false,
            ),
        )
    }

    fun onToggleTorch() = _state.update { it.copy(torchOn = !it.torchOn) }

    fun onFinish() {
        if (store.items.value.isNotEmpty()) _effects.trySend(ScanEffect.GoToReview)
    }

    private fun addCurrent(date: LocalDate, source: DateSource, confidence: Confidence) {
        val current = _state.value.current ?: return
        store.add(
            ScannedItem(
                tempId = 0, barcode = current.barcode, name = current.name.trim(), brand = current.brand,
                imageUrl = current.imageUrl, packageSize = current.packageSize, emoji = current.emoji,
                expiryDate = date, dateSource = source, confidence = confidence,
                location = current.location, quantity = 1,
            ),
        )
        _effects.trySend(ScanEffect.Haptic)

        backToProductStep()
        current.barcode?.let(::startCooldown)
    }

    private fun backToProductStep() {
        lastDetected = null
        highlightJob?.cancel()
        barcodeFilter.reset()
        dateFilter.reset()
        _state.update { it.copy(step = ScanStep.PRODUCT, current = null, detectedDateText = null, highlightManualDate = false) }
    }

    /** Ignores [barcode] until it has been out of view for [BARCODE_GONE_MS]; each new sighting restarts the wait. */
    private fun startCooldown(barcode: String) {
        coolingBarcode = barcode
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            delay(BARCODE_GONE_MS)
            coolingBarcode = null
        }
    }

    private fun applyLookup(barcode: String, info: ProductInfo?) {
        val current = _state.value.current
        if (current != null && current.barcode == barcode && current.loading) {
            _state.update { it.copy(current = current.filledWith(info)) }
            return
        }
        // The date was read before the lookup answered: complete the item already in the session.
        // Its place is only suggested while it is still the one given while loading: it may have been changed since.
        if (info == null) return
        store.items.value.lastOrNull { it.barcode == barcode && it.name.isBlank() }?.let { item ->
            store.update(
                item.copy(
                    name = info.name.orEmpty(), brand = info.brand, imageUrl = info.imageUrl,
                    packageSize = info.packageSize, emoji = info.emoji,
                    location = if (item.location == LOADING_LOCATION) info.suggestedLocation else item.location,
                ),
            )
        }
    }

    private fun CurrentProduct.filledWith(info: ProductInfo?): CurrentProduct =
        if (info == null) {
            copy(loading = false)
        } else {
            copy(
                name = name.ifBlank { info.name.orEmpty() }, brand = info.brand, imageUrl = info.imageUrl,
                packageSize = info.packageSize, emoji = info.emoji, location = info.suggestedLocation,
                loading = false,
            )
        }

    private companion object {
        val LOADING_LOCATION = StorageLocation.FRIDGE
        const val FRAMES_TO_CONFIRM = 3
        const val HIGHLIGHT_MANUAL_AFTER_MS = 4_000L
        const val BARCODE_GONE_MS = 1_000L
        const val MAX_THUMBS = 5
    }
}
