package com.burixer85.minevera.core.sync

/** A shared fridge: [code] is what the family types to join it. */
data class Household(val id: String, val code: String)

/** Creates and finds households. Every call needs a connection and throws without one. */
interface HouseholdService {
    suspend fun create(): Household

    /** Null when no household has that code. */
    suspend fun join(code: String): Household?
    suspend fun leave(householdId: String)
}
