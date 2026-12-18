package com.burixer85.minevera.scan.domain

import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.StorageLocation.FRIDGE
import com.burixer85.minevera.core.domain.model.StorageLocation.PANTRY
import org.junit.Assert.assertEquals
import org.junit.Test

class FreshProduceTest {

    private fun find(nameRes: Int) = FreshProduceCatalog.items.single { it.nameRes == nameRes }

    @Test
    fun `catalog has the default shelf lives from the spec`() {
        assertEquals(7 to FRIDGE, find(R.string.fresh_lettuce).let { it.days to it.location })
        assertEquals(2 to FRIDGE, find(R.string.fresh_chicken).let { it.days to it.location })
        assertEquals(1 to FRIDGE, find(R.string.fresh_fish).let { it.days to it.location })
        assertEquals(3 to PANTRY, find(R.string.fresh_bread).let { it.days to it.location })
        assertEquals(7 to FRIDGE, find(R.string.fresh_fruit).let { it.days to it.location })
    }
}
