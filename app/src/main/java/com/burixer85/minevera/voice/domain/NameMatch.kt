package com.burixer85.minevera.voice.domain

import java.text.Normalizer

/**
 * True when every word said is in the product's name, ignoring case, accents and plurals:
 * "yogures" matches "Yogur natural", "leche" matches "Leche semidesnatada".
 */
fun nameMatches(said: String, productName: String): Boolean {
    val saidWords = words(said)
    val nameWords = words(productName)
    return saidWords.isNotEmpty() && saidWords.all { word -> nameWords.any { sameWord(word, it) } }
}

private fun words(text: String): List<String> =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "")
        .split(Regex("[^\\p{L}\\d]+"))
        .filter { it.isNotEmpty() && it !in LINK_WORDS }

private fun sameWord(a: String, b: String) =
    a == b || a + "s" == b || b + "s" == a || a + "es" == b || b + "es" == a

private val LINK_WORDS = setOf("de", "del", "la", "el", "los", "las", "con", "y", "en", "a", "al")
