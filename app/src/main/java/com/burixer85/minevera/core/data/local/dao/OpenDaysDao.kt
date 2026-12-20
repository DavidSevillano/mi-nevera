package com.burixer85.minevera.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.burixer85.minevera.core.data.local.entity.OpenDaysEntity

@Dao
interface OpenDaysDao {
    @Query("SELECT days FROM open_days WHERE `key` = :key")
    suspend fun get(key: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: OpenDaysEntity)

    @Query("DELETE FROM open_days WHERE `key` = :key")
    suspend fun delete(key: String)
}
