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
    fun `a single misread does not block a value read three times out of five`() {
        filter.offer("a")
        filter.offer("b")
        filter.offer("a")
        assertEquals("a", filter.offer("a"))
    }

    @Test
    fun `an old reading falls out of the last five`() {
        filter.offer("a")
        filter.offer("b")
        filter.offer("c")
        filter.offer("d")
        filter.offer("e")
        filter.offer("a")
        assertNull(filter.offer("a"))
    }

    @Test
    fun `frames where nothing was read do not break the count`() {
        filter.offer("a")
        filter.offer(null)
        filter.offer("a")
        filter.offer(null)
        assertEquals("a", filter.offer("a"))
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
