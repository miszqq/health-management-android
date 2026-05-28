package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.KickCountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface KickCountDao {
    @Query("SELECT * FROM kick_counts WHERE pregnancyId = :pregnancyId ORDER BY countDate DESC, startTime DESC")
    fun getAllFlow(pregnancyId: Long): Flow<List<KickCountEntity>>

    @Query("SELECT * FROM kick_counts WHERE pregnancyId = :pregnancyId ORDER BY countDate DESC, startTime DESC")
    suspend fun getAll(pregnancyId: Long): List<KickCountEntity>

    @Insert
    suspend fun insert(kick: KickCountEntity): Long

    @Delete
    suspend fun delete(kick: KickCountEntity)

    @Query("DELETE FROM kick_counts WHERE id = :id")
    suspend fun deleteById(id: Long)
}
