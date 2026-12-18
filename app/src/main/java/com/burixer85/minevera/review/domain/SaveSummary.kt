package com.burixer85.minevera.review.domain

import com.burixer85.minevera.scan.domain.ScannedItem
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

/** What the "¡Ya está en tu nevera!" screen celebrates: units saved, time spent and what to eat first. */
data class SaveSummary(val count: Int, val duration: Duration, val firstExpiring: ScannedItem?)

/** Hands the last [SaveSummary] from the review screen to the done screen. */
@Singleton
class LastSaveHolder @Inject constructor() {
    var summary: SaveSummary? = null
}
