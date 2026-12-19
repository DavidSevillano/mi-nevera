package com.burixer85.minevera.core.sync

import kotlin.random.Random

/** No 0/O, 1/I/L: the code is read out loud or copied from another phone's screen. */
private const val CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
private const val CODE_LENGTH = 6

fun newShareCode(random: Random = Random.Default): String =
    String(CharArray(CODE_LENGTH) { CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)] })

fun normalizeShareCode(typed: String): String = typed.filterNot { it.isWhitespace() }.uppercase()
