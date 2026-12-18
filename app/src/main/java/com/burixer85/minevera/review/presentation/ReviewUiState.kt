package com.burixer85.minevera.review.presentation

import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.scan.domain.Confidence
import com.burixer85.minevera.scan.domain.ScannedItem

data class ReviewUiState(
    val items: List<ScannedItem> = emptyList(),
    val saving: Boolean = false,
) {
    val totalUnits: Int get() = items.sumOf { it.quantity }
    val canSave: Boolean get() = !saving && items.isNotEmpty() && items.none { it.name.isBlank() }
}

/** A date read from the label that the parser was not sure about: the review asks the user to confirm it. */
val ScannedItem.needsCheck: Boolean
    get() = dateSource == DateSource.SCANNED && confidence == Confidence.LOW

sealed interface ReviewEffect {
    data object Saved : ReviewEffect
}
