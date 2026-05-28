package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.ContractionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ContractionDao {
    @Query("SELECT * FROM contractions WHERE pregnancyId = :pregnancyId ORDER BY startTime DESC")
    fun getAllFlow(pregnancyId: Long): Flow<List<ContractionEntity>>

    @Query("SELECT * FROM contractions WHERE pregnancyId = :pregnancyId ORDER BY startTime DESC")
    suspend fun getAll(pregnancyId: Long): List<ContractionEntity>

    @Insert
    suspend fun insert(contraction: ContractionEntity): Long

    @Update
    suspend fun update(contraction: ContractionEntity)

    @Delete
    suspend fun delete(contraction: ContractionEntity)

    @Query("DELETE FROM contractions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM contractions WHERE pregnancyId = :pregnancyId ORDER BY startTime DESC LIMIT 1")
    suspend fun getLatest(pregnancyId: Long): ContractionEntity?
}
