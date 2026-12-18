package com.burixer85.minevera.voice.domain

import java.text.Normalizer

/**
 * True when every word said is in the product's name, ignoring case, accents, plurals and the
 * small spelling slips of speech recognition: "yogures" matches "Yogur natural", "panetones"
 * matches "Panettone chocolate".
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

private fun sameWord(said: String, name: String): Boolean {
    val a = said.withoutDoubles()
    val b = name.withoutDoubles()
    return a == b || a == b + "s" || a == b + "es" || b == a + "s" || b == a + "es" ||
        (minOf(a.length, b.length) >= FUZZY_FROM && a.removePlural().closeTo(b.removePlural()))
}

/** "panettone" and "pannetone" both become "panetone". */
private fun String.withoutDoubles() = replace(Regex("(.)\\1+"), "$1")

private fun String.removePlural() = removeSuffix("s")

/** At most one letter added, missing or changed. */
private fun String.closeTo(other: String): Boolean {
    if (kotlin.math.abs(length - other.length) > 1) return false
    var i = 0
    var j = 0
    var edits = 0
    while (i < length && j < other.length) {
        if (this[i] == other[j]) { i++; j++; continue }
        if (++edits > 1) return false
        when {
            length > other.length -> i++
            length < other.length -> j++
            else -> { i++; j++ }
        }
    }
    return edits + (length - i) + (other.length - j) <= 1
}

private const val FUZZY_FROM = 5

private val LINK_WORDS = setOf("de", "del", "la", "el", "los", "las", "con", "y", "en", "a", "al")
