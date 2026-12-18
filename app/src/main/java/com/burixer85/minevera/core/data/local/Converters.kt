package com.burixer85.minevera.core.data.local

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate

class Converters {
    @TypeConverter fun fromLocalDate(value: LocalDate): String = value.toString()
    @TypeConverter fun toLocalDate(value: String): LocalDate = LocalDate.parse(value)

    @TypeConverter fun fromInstant(value: Instant): Long = value.toEpochMilli()
    @TypeConverter fun toInstant(value: Long): Instant = Instant.ofEpochMilli(value)
}
