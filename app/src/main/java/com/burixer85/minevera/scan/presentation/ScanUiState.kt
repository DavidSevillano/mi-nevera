package com.burixer85.minevera.scan.presentation

import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.scan.domain.ScannedItem

enum class ScanStep { PRODUCT, DATE }

data class CurrentProduct(
    val barcode: String?,
    val name: String,
    val brand: String?,
    val imageUrl: String?,
    val packageSize: String?,
    val emoji: String,
    val location: StorageLocation,
    val loading: Boolean,
)

data class ScanUiState(
    val step: ScanStep = ScanStep.PRODUCT,
    val current: CurrentProduct? = null,
    val lastAdded: ScannedItem? = null,
    val sessionThumbs: List<String> = emptyList(),
    val sessionCount: Int = 0,
    val detectedDateText: String? = null,
    val highlightManualDate: Boolean = false,
    val torchOn: Boolean = false,
    val knownProducts: List<KnownProduct> = emptyList(),
    /** Products scanned last time and never saved: the screen asks whether to go on with them or start over. */
    val leftFromLastTime: Int = 0,
) {
    /** The products the user made by hand (no barcode), offered in the "Sin código" sheet. */
    val ownProducts: List<KnownProduct> get() = knownProducts.filter { it.barcode == null }
}

sealed interface ScanEffect {
    data object Haptic : ScanEffect
    data object GoToReview : ScanEffect
}
