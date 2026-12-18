package com.burixer85.minevera.home.presentation

import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import java.time.LocalDate

/** A believable fridge for trying the app out and taking screenshots; offered only in debug builds. */
internal fun sampleShopping(today: LocalDate): List<NewFoodItem> = listOf(
    sample("Leche entera", "🥛", today, quantity = 1),
    sample("Pechuga de pollo", "🍗", today.plusDays(1)),
    sample("Yogur griego natural", "🥣", today.plusDays(3), quantity = 4),
    sample("Queso fresco", "🧀", today.plusDays(5)),
    sample("Lechuga", "🥬", today.plusDays(6), source = DateSource.ESTIMATED),
    sample("Huevos L", "🥚", today.plusDays(14), quantity = 12),
    sample("Mantequilla", "🧈", today.plusDays(35)),
    sample("Pizza 4 quesos", "🍕", today.plusDays(150), location = StorageLocation.FREEZER),
    sample("Guisantes", "🫛", today.plusDays(240), location = StorageLocation.FREEZER),
    sample("Pan de molde", "🍞", today.plusDays(4), location = StorageLocation.PANTRY),
)

private fun sample(
    name: String,
    emoji: String,
    expiry: LocalDate,
    quantity: Int = 1,
    location: StorageLocation = StorageLocation.FRIDGE,
    source: DateSource = DateSource.SCANNED,
) = NewFoodItem(
    barcode = null, name = name, brand = null, imageUrl = null, packageSize = null, emoji = emoji,
    expiryDate = expiry, dateSource = source, location = location, quantity = quantity,
)
