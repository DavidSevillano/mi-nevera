package com.burixer85.minevera.core.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ShareCodeTest {

    @Test
    fun `a code has six letters or digits that cannot be mistaken for each other`() {
        repeat(200) { seed ->
            val code = newShareCode(Random(seed))
            assertEquals(6, code.length)
            assertTrue(code, code.none { it in "01IOL" || it.isLowerCase() })
        }
    }

    @Test
    fun `a code typed with spaces or in lower case is the same code`() {
        assertEquals("KXM4TP", normalizeShareCode(" kxm 4tp "))
    }
}
