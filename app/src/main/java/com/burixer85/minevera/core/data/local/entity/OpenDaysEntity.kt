package com.burixer85.minevera.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** How many days a product lasts once opened, as the user last said; keyed like [KnownProductEntity]. */
@Entity(tableName = "open_days")
data class OpenDaysEntity(
    @PrimaryKey val key: String,
    val days: Int,
)
