package com.burixer85.minevera.scan.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.LocalDate

@RunWith(Parameterized::class)
class ExpiryDateParserTest(
    private val description: String,
    private val lines: List<String>,
    private val expected: ParsedDate?,
) {

    private val today = LocalDate.of(2026, 12, 18)
    private val parser = ExpiryDateParser()

    @Test
    fun parses() {
        assertEquals(description, expected, parser.parse(lines, today))
    }

    companion object {
        private fun high(y: Int, m: Int, d: Int) = ParsedDate(LocalDate.of(y, m, d), Confidence.HIGH)
        private fun low(y: Int, m: Int, d: Int) = ParsedDate(LocalDate.of(y, m, d), Confidence.LOW)

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun cases(): List<Array<Any?>> = listOf(
            arrayOf("CAD with short year", listOf("CAD 12/01/27"), high(2027, 1, 12)),
            arrayOf(
                "best-before hint on previous line, month and year only",
                listOf("CONSUMIR PREFERENTEMENTE ANTES DEL:", "03.2027"),
                high(2027, 3, 31),
            ),
            arrayOf("EXP with dashes", listOf("EXP 05-08-2027"), high(2027, 8, 5)),
            arrayOf("english month name", listOf("12 JAN 2027"), high(2027, 1, 12)),
            arrayOf("glued spanish month", listOf("15ABR27"), high(2027, 4, 15)),
            arrayOf("lot line ignored, CAD wins", listOf("L 12/01/27", "CAD 20/02/27"), high(2027, 2, 20)),
            arrayOf("only a lot number", listOf("L 12/01/27"), null),
            arrayOf("production date ignored", listOf("FAB 03/11/26", "14/01/27"), high(2027, 1, 14)),
            arrayOf("two dates without hint picks later, low", listOf("10/01/27 18/01/27"), low(2027, 1, 18)),
            arrayOf("impossible date", listOf("31/02/27"), null),
            arrayOf("more than five years ahead", listOf("12/01/35"), null),
            arrayOf("OCR confuses I with 1", listOf("12/0I/27"), high(2027, 1, 12)),
            arrayOf("month and short year", listOf("12/26"), high(2026, 12, 31)),
            arrayOf("no date at all", listOf("Leche entera 1L", "Hacendado"), null),
            arrayOf("no lines", emptyList<String>(), null),
            arrayOf("time after a hinted date is not a month", listOf("CAD 15.02.27 12.30"), high(2027, 2, 15)),
            arrayOf("nutrition decimal is not a month", listOf("CAD 15/02/27", "Hidratos 10.27 g"), high(2027, 2, 15)),
            arrayOf("decimal next to an unhinted date", listOf("15/02/27", "Grasas 10.27 g"), high(2027, 2, 15)),
        )
    }
}
