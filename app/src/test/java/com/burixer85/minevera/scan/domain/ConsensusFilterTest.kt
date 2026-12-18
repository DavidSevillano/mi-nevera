package com.burixer85.minevera.scan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConsensusFilterTest {

    private val filter = ConsensusFilter<String>(requiredHits = 3)

    @Test
    fun `returns the value on the third consecutive hit`() {
        assertNull(filter.offer("a"))
        assertNull(filter.offer("a"))
        assertEquals("a", filter.offer("a"))
    }

    @Test
    fun `a different value restarts the streak`() {
        filter.offer("a")
        filter.offer("b")
        filter.offer("a")
        assertNull(filter.offer("a"))
        assertEquals("a", filter.offer("a"))
    }

    @Test
    fun `null breaks the streak`() {
        filter.offer("a")
        filter.offer(null)
        filter.offer("a")
        assertNull(filter.offer("a"))
    }

    @Test
    fun `does not repeat a confirmed value until reset`() {
        repeat(3) { filter.offer("a") }
        assertNull(filter.offer("a"))

        filter.reset()
        filter.offer("a")
        filter.offer("a")
        assertEquals("a", filter.offer("a"))
    }
}
