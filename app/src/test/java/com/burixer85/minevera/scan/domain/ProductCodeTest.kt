package com.burixer85.minevera.scan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ProductCodeTest {

    private val gs = '\u001D'

    @Test
    fun `a supermarket barcode is the product only`() {
        assertEquals(ProductCode("8410000000017", null), ProductCode.parse("8410000000017"))
        assertEquals(ProductCode("84123458", null), ProductCode.parse("84123458"))
    }

    @Test
    fun `a GS1 code gives the product and its use-by date`() {
        assertEquals(
            ProductCode("8410000000017", LocalDate.of(2027, 1, 31)),
            ProductCode.parse("0108410000000017172701311012AB"),
        )
    }

    @Test
    fun `the best-before date is used when there is no use-by date`() {
        assertEquals(LocalDate.of(2027, 3, 15), ProductCode.parse("010841000000001715270315")?.expiry)
    }

    @Test
    fun `fields after a lot number are still read`() {
        assertEquals(
            LocalDate.of(2027, 1, 31),
            ProductCode.parse("0108410000000017" + "10LOT42" + gs + "17270131")?.expiry,
        )
    }

    @Test
    fun `the printed form with brackets is read too`() {
        assertEquals(
            ProductCode("8410000000017", LocalDate.of(2027, 1, 31)),
            ProductCode.parse("(01)08410000000017(17)270131(10)AB12"),
        )
    }

    @Test
    fun `day 00 means the last day of the month`() {
        assertEquals(LocalDate.of(2027, 2, 28), ProductCode.parse("010841000000001717270200")?.expiry)
    }

    @Test
    fun `a QR code with a GS1 link is read`() {
        assertEquals(
            ProductCode("8410000000017", LocalDate.of(2027, 1, 31)),
            ProductCode.parse("https://id.gs1.org/01/08410000000017/10/AB12?17=270131"),
        )
    }

    @Test
    fun `an eight-digit product inside a GS1 code keeps its eight digits`() {
        assertEquals("84123458", ProductCode.parse("0100000084123458")?.barcode)
    }

    @Test
    fun `codes that are not products are ignored`() {
        assertNull(ProductCode.parse("https://example.com/promo"))
        assertNull(ProductCode.parse("hello"))
        assertNull(ProductCode.parse("10LOT42"))
    }

    @Test
    fun `an impossible date is left out`() {
        assertEquals(ProductCode("8410000000017", null), ProductCode.parse("010841000000001717271345"))
    }
}
