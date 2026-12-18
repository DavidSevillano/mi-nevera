package com.burixer85.minevera.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.burixer85.minevera.core.data.local.entity.ConsumptionEventEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface ConsumptionEventDao {
    @Insert
    suspend fun insert(event: ConsumptionEventEntity)

    @Query("SELECT * FROM consumption_events WHERE at >= :from AND at < :to")
    fun observeBetween(from: Instant, to: Instant): Flow<List<ConsumptionEventEntity>>
}
