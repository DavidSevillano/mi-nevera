package com.burixer85.minevera.scan.data

import com.burixer85.minevera.core.domain.model.StorageLocation.FREEZER
import com.burixer85.minevera.core.domain.model.StorageLocation.FRIDGE
import com.burixer85.minevera.core.domain.model.StorageLocation.PANTRY
import org.junit.Assert.assertEquals
import org.junit.Test

class StorageGuessTest {

    @Test
    fun `frozen food goes to the freezer`() {
        assertEquals(FREEZER, suggestedLocation(listOf("en:frozen-foods", "en:pizzas")))
    }

    @Test
    fun `dairy, meat and fish go to the fridge`() {
        assertEquals(FRIDGE, suggestedLocation(listOf("en:dairies", "en:yogurts")))
        assertEquals(FRIDGE, suggestedLocation(listOf("en:meats", "en:sausages", "en:frankfurter-sausages")))
        assertEquals(FRIDGE, suggestedLocation(listOf("en:seafood", "en:fishes")))
    }

    @Test
    fun `jams, preserves, drinks and sweets go to the pantry`() {
        assertEquals(PANTRY, suggestedLocation(listOf("en:spreads", "en:sweet-spreads", "en:jams", "en:strawberry-jams")))
        assertEquals(PANTRY, suggestedLocation(listOf("en:plant-based-foods-and-beverages", "en:pickles", "en:olives")))
        assertEquals(PANTRY, suggestedLocation(listOf("en:beverages", "en:alcoholic-beverages", "en:beers")))
        assertEquals(PANTRY, suggestedLocation(listOf("en:snacks", "en:sweet-snacks", "en:cakes")))
    }

    @Test
    fun `the fridge wins when a product is both`() {
        assertEquals(FRIDGE, suggestedLocation(listOf("en:beverages", "en:dairies", "en:milks")))
    }

    @Test
    fun `an unknown product goes to the fridge`() {
        assertEquals(FRIDGE, suggestedLocation(emptyList()))
    }
}
