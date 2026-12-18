package com.burixer85.minevera.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "shopping_list")
data class ShoppingListEntity(
    @PrimaryKey val key: String,
    val name: String,
    val barcode: String?,
    val emoji: String,
    val imageUrl: String?,
    val checked: Boolean,
    val addedAt: Instant,
)
