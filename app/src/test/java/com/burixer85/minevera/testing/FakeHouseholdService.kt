package com.burixer85.minevera.testing

import com.burixer85.minevera.core.sync.Household
import com.burixer85.minevera.core.sync.HouseholdService
import java.io.IOException

/** Households in memory; [offline] makes every call fail as without a connection. */
class FakeHouseholdService(var nextCode: String = "KXM4TP") : HouseholdService {

    val households = mutableMapOf<String, Household>()
    val left = mutableListOf<String>()
    var offline = false

    override suspend fun create(): Household {
        if (offline) throw IOException("offline")
        return Household(id = "home-${households.size + 1}", code = nextCode).also { households[it.code] = it }
    }

    override suspend fun join(code: String): Household? {
        if (offline) throw IOException("offline")
        return households[code]
    }

    override suspend fun leave(householdId: String) {
        if (offline) throw IOException("offline")
        left += householdId
    }
}
