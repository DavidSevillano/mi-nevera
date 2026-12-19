package com.burixer85.minevera.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.burixer85.minevera.core.data.local.entity.DeletedItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DeletedItemDao {
    @Query("SELECT * FROM deleted_items ORDER BY at")
    fun observeAll(): Flow<List<DeletedItemEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM deleted_items WHERE syncId = :syncId)")
    suspend fun contains(syncId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DeletedItemEntity)

    @Query("DELETE FROM deleted_items WHERE syncId = :syncId")
    suspend fun delete(syncId: String)

    @Query("DELETE FROM deleted_items")
    suspend fun clear()
}
