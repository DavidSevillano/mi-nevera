package com.burixer85.minevera.scan.domain

import java.time.LocalDate
import java.time.YearMonth

/**
 * What a code on a product says: its [barcode] (as Open Food Facts knows it) and, on GS1 codes, the [expiry]
 * printed in it. Plain supermarket barcodes carry no date; the square GS1 DataMatrix codes, the long GS1-128
 * codes on meat and fish and the QR codes with a GS1 link may.
 */
data class ProductCode(val barcode: String, val expiry: LocalDate?) {

    companion object {
        /** Null for anything that is not a product: a promotion link, a lot number alone... */
        fun parse(raw: String): ProductCode? {
            val code = raw.trim()
            if (code.length in RETAIL_LENGTHS && code.all(Char::isDigit)) return ProductCode(code, null)
            val fields = when {
                code.contains("://") -> linkFields(code)
                code.startsWith("(") -> bracketFields(code)
                else -> elementFields(code.removePrefix("]d2").removePrefix("]C1").removePrefix("]Q3"))
            }
            val gtin = fields[GTIN]?.takeIf { it.length == 14 && it.all(Char::isDigit) } ?: return null
            val expiry = (fields[USE_BY] ?: fields[BEST_BEFORE])?.let(::date)
            return ProductCode(retailBarcode(gtin), expiry)
        }

        /** A 14-digit GTIN as printed on the shelf: EAN-13, or EAN-8 when it is one padded with zeros. */
        private fun retailBarcode(gtin: String): String {
            val ean13 = gtin.removePrefix("0")
            return if (ean13.startsWith("00000")) ean13.takeLast(8) else ean13
        }

        /** "YYMMDD"; day 00 means the end of the month. */
        private fun date(value: String): LocalDate? {
            if (value.length != 6 || !value.all(Char::isDigit)) return null
            val year = 2000 + value.take(2).toInt()
            val month = value.substring(2, 4).toInt()
            val day = value.takeLast(2).toInt()
            if (month !in 1..12) return null
            val yearMonth = YearMonth.of(year, month)
            return when (day) {
                0 -> yearMonth.atEndOfMonth()
                in 1..yearMonth.lengthOfMonth() -> yearMonth.atDay(day)
                else -> null
            }
        }

        /** "(01)08410000000017(17)270131". */
        private fun bracketFields(code: String): Map<String, String> =
            BRACKETED.findAll(code).associate { it.groupValues[1] to it.groupValues[2] }

        /** "https://id.gs1.org/01/08410000000017/10/AB12?17=270131". */
        private fun linkFields(code: String): Map<String, String> {
            val path = code.substringAfter("://").substringAfter('/').substringBefore('?').split('/')
            val inPath = path.zipWithNext().filter { (key, _) -> key == GTIN || key == LOT }.toMap()
            val inQuery = code.substringAfter('?', "").split('&')
                .mapNotNull { pair -> pair.split('=').takeIf { it.size == 2 }?.let { it[0] to it[1] } }
            return inPath + inQuery
        }

        /** The raw element string: fields one after another, variable ones ended by the GS separator. */
        private fun elementFields(code: String): Map<String, String> {
            val fields = mutableMapOf<String, String>()
            var rest = code.trimStart(SEPARATOR)
            while (rest.isNotEmpty()) {
                val ai = rest.take(2)
                val fixed = FIXED_LENGTH[ai]
                when {
                    fixed != null -> {
                        if (rest.length < 2 + fixed) break
                        fields[ai] = rest.substring(2, 2 + fixed)
                        rest = rest.drop(2 + fixed)
                    }
                    // Weights and measures: a four-digit identifier and six digits.
                    ai in MEASURES -> {
                        if (rest.length < 10) break
                        rest = rest.drop(10)
                    }
                    ai in VARIABLE_LENGTH -> {
                        val end = rest.indexOf(SEPARATOR).let { if (it < 0) rest.length else it }
                        fields[ai] = rest.substring(2, end)
                        rest = rest.drop(end + 1)
                    }
                    else -> break
                }
                rest = rest.trimStart(SEPARATOR)
            }
            return fields
        }

        private val RETAIL_LENGTHS = setOf(8, 12, 13)
        private const val SEPARATOR = '\u001D'
        private const val GTIN = "01"
        private const val LOT = "10"
        private const val BEST_BEFORE = "15"
        private const val USE_BY = "17"
        private val BRACKETED = Regex("""\((\d{2,4})\)([^(]*)""")
        private val FIXED_LENGTH = mapOf(
            "00" to 18, "01" to 14, "02" to 14,
            "11" to 6, "12" to 6, "13" to 6, "15" to 6, "16" to 6, "17" to 6, "20" to 2,
        )
        private val MEASURES = (31..36).map(Int::toString).toSet()
        private val VARIABLE_LENGTH = setOf("10", "21", "22", "30", "37", "90", "91", "92", "93", "94", "95", "96", "97", "98", "99")
    }
}
