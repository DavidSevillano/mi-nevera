package com.burixer85.minevera.scan.data

import com.burixer85.minevera.core.domain.model.StorageLocation

/**
 * Where a product is usually kept, from its Open Food Facts categories. Frozen food goes to the
 * freezer, anything that must stay cold to the fridge, and shelf-stable food (jams, preserves,
 * drinks, sweets, pasta…) to the pantry. When unsure it says fridge, the safe choice.
 */
fun suggestedLocation(categoryTags: List<String>): StorageLocation = when {
    FROZEN in categoryTags -> StorageLocation.FREEZER
    categoryTags.any { it in FRIDGE_TAGS } -> StorageLocation.FRIDGE
    categoryTags.any { it in PANTRY_TAGS } -> StorageLocation.PANTRY
    else -> StorageLocation.FRIDGE
}

private const val FROZEN = "en:frozen-foods"

private val FRIDGE_TAGS = setOf(
    "en:dairies", "en:cheeses", "en:yogurts", "en:fermented-milk-products", "en:milks", "en:creams", "en:butters",
    "en:eggs", "en:meats", "en:prepared-meats", "en:sausages", "en:hams", "en:poultries",
    "en:fishes", "en:seafood", "en:smoked-fishes", "en:fresh-foods", "en:refrigerated-foods",
    "en:prepared-salads", "en:fresh-pasta",
)

private val PANTRY_TAGS = setOf(
    "en:spreads", "en:sweet-spreads", "en:jams", "en:honeys", "en:pickles", "en:olives", "en:canned-foods",
    "en:beverages", "en:alcoholic-beverages", "en:beers", "en:wines", "en:waters", "en:sodas", "en:coffees", "en:teas",
    "en:snacks", "en:sweet-snacks", "en:salty-snacks", "en:biscuits-and-cakes", "en:cakes", "en:biscuits",
    "en:chocolates", "en:confectioneries", "en:breakfast-cereals", "en:cereals-and-their-products",
    "en:pastas", "en:rices", "en:legumes", "en:breads", "en:condiments", "en:sauces", "en:vegetable-oils",
    "en:olive-oils", "en:flours", "en:sugars", "en:salts", "en:nuts", "en:dried-fruits",
)
