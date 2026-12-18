package com.burixer85.minevera.voice.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NameMatchTest {

    @Test
    fun `plurals match the singular name`() {
        assertTrue(nameMatches("yogures", "Yogur natural"))
        assertTrue(nameMatches("panettones", "Panettone chocolate"))
        assertTrue(nameMatches("tomates", "Tomate"))
    }

    @Test
    fun `a word spelt a little differently still matches`() {
        assertTrue(nameMatches("panetones", "Panettone chocolate"))
        assertTrue(nameMatches("panetone", "Panettone chocolate"))
        assertTrue(nameMatches("pannetone", "Panettone chocolate"))
        assertTrue(nameMatches("yogurt", "Yogur natural"))
    }

    @Test
    fun `different products do not match`() {
        assertFalse(nameMatches("pan", "Panettone chocolate"))
        assertFalse(nameMatches("leche", "Fanta naranja"))
        assertFalse(nameMatches("queso", "Quesitos"))
        assertFalse(nameMatches("yogur de fresa", "Yogur natural"))
    }
}
