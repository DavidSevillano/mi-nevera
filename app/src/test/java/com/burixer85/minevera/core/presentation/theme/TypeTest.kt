package com.burixer85.minevera.core.presentation.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class TypeTest {

    @Test
    fun `type scale uses only the four approved sizes`() {
        val sizes = listOf(AppType.Title28, AppType.Title17, AppType.Body14, AppType.Label12)
            .map { it.fontSize.value }

        assertEquals(listOf(28f, 17f, 14f, 12f), sizes)
    }

    @Test
    fun `tabular adds tnum feature`() {
        assertEquals("tnum", AppType.Title17.tabular().fontFeatureSettings)
    }
}
