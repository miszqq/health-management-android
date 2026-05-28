package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.CycleLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CycleLogDao {
    @Query("SELECT * FROM cycle_logs WHERE userId = :userId ORDER BY startDate DESC")
    fun getAllFlow(userId: Long): Flow<List<CycleLogEntity>>

    @Query("SELECT * FROM cycle_logs WHERE userId = :userId ORDER BY startDate DESC")
    suspend fun getAll(userId: Long): List<CycleLogEntity>

    @Query("SELECT * FROM cycle_logs WHERE userId = :userId ORDER BY startDate DESC LIMIT 12")
    suspend fun getRecent(userId: Long): List<CycleLogEntity>

    @Query("SELECT * FROM cycle_logs WHERE id = :id")
    suspend fun getById(id: Long): CycleLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: CycleLogEntity): Long

    @Update
    suspend fun update(log: CycleLogEntity)

    @Delete
    suspend fun delete(log: CycleLogEntity)

    @Query("DELETE FROM cycle_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}
