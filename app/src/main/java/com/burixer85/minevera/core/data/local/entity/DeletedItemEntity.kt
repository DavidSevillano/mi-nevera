package com.burixer85.minevera.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

/** An item removed on this phone, kept until the shared fridge has been told. */
@Entity(tableName = "deleted_items")
data class DeletedItemEntity(@PrimaryKey val syncId: String, val at: Instant)
