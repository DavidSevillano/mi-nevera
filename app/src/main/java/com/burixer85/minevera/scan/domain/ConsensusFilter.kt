package com.burixer85.minevera.scan.domain

/**
 * Only lets a value through once the camera has read it on [requiredHits] consecutive frames,
 * so a single misread frame never becomes a product or a date.
 */
class ConsensusFilter<T>(private val requiredHits: Int = 3) {

    private var candidate: T? = null
    private var hits = 0
    private var confirmed = false

    fun offer(value: T?): T? {
        if (value == null || value != candidate) {
            candidate = value
            hits = if (value == null) 0 else 1
            confirmed = false
        } else {
            hits++
        }
        if (confirmed || hits < requiredHits) return null
        confirmed = true
        return value
    }

    fun reset() {
        candidate = null
        hits = 0
        confirmed = false
    }
}
