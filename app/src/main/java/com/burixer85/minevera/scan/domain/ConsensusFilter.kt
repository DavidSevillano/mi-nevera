package com.burixer85.minevera.scan.domain

/**
 * Only lets a value through once the camera has read it [requiredHits] times among its last [window]
 * readings, so a single misread frame never becomes a product or a date. Frames where nothing was read
 * (blur, glare) are skipped instead of restarting the count: a hand-held camera misses many of them.
 */
class ConsensusFilter<T>(private val requiredHits: Int = 3, private val window: Int = 5) {

    private val recent = ArrayDeque<T>()
    private var confirmed: T? = null

    fun offer(value: T?): T? {
        if (value == null) return null
        recent.addLast(value)
        if (recent.size > window) recent.removeFirst()
        if (value == confirmed || recent.count { it == value } < requiredHits) return null
        confirmed = value
        return value
    }

    fun reset() {
        recent.clear()
        confirmed = null
    }
}
