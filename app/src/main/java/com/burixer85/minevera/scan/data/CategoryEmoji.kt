package com.burixer85.minevera.scan.data

const val DEFAULT_PRODUCT_EMOJI = "🛒"

/** Most specific categories first: a yogurt is also a dairy. */
private val CATEGORY_EMOJI = listOf(
    "en:yogurts" to "🥣",
    "en:cheeses" to "🧀",
    "en:pizzas" to "🍕",
    "en:eggs" to "🥚",
    "en:poultry" to "🍗",
    "en:fishes" to "🐟",
    "en:meats" to "🥩",
    "en:breads" to "🥖",
    "en:fruits" to "🍎",
    "en:vegetables" to "🥦",
    "en:dairies" to "🥛",
    "en:beverages" to "🧃",
)

fun categoryEmoji(categoryTags: List<String>): String =
    CATEGORY_EMOJI.firstOrNull { (tag, _) -> tag in categoryTags }?.second ?: DEFAULT_PRODUCT_EMOJI
