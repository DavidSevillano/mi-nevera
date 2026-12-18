package com.burixer85.minevera.image.data

import com.burixer85.minevera.core.domain.repository.FoodRepository
import com.burixer85.minevera.scan.domain.ShoppingSessionStore
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

/**
 * Deletes the pictures no product points to any more: replaced by another one, or of a product thrown away and
 * forgotten, at least a day ago. Pictures of saved products, of "my products" and of the scan in progress are kept.
 */
class UnusedImageCleaner @Inject constructor(
    private val images: LocalImageStore,
    private val repo: FoodRepository,
    private val session: ShoppingSessionStore,
    private val clock: Clock,
) {
    suspend fun clean() {
        val inUse = buildSet {
            repo.observeItems().first().mapNotNullTo(this) { it.imageUrl }
            repo.observeKnownProducts().first().mapNotNullTo(this) { it.imageUrl }
            session.items.value.mapNotNullTo(this) { it.imageUrl }
        }
        // A picture taken a moment ago may belong to a product that is still being edited.
        images.deleteAllBut(inUse, olderThan = clock.instant().minus(Duration.ofDays(1)))
    }
}
