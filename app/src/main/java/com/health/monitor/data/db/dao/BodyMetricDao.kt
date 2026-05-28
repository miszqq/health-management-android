package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.BodyMetricEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyMetricDao {
    @Query("SELECT * FROM body_metrics WHERE userId = :userId ORDER BY metricDate DESC, metricTime DESC")
    fun getAllFlow(userId: Long): Flow<List<BodyMetricEntity>>

    @Query("SELECT * FROM body_metrics WHERE userId = :userId ORDER BY metricDate DESC, metricTime DESC")
    suspend fun getAll(userId: Long): List<BodyMetricEntity>

    @Query("SELECT * FROM body_metrics WHERE userId = :userId AND metricDate >= :startDate ORDER BY metricDate ASC, metricTime ASC")
    suspend fun getByDateRange(userId: Long, startDate: String): List<BodyMetricEntity>

    @Query("SELECT * FROM body_metrics WHERE userId = :userId AND weightKg IS NOT NULL ORDER BY metricDate DESC LIMIT 1")
    suspend fun getLatestWeight(userId: Long): BodyMetricEntity?

    @Query("SELECT * FROM body_metrics WHERE userId = :userId AND systolicBp IS NOT NULL ORDER BY metricDate DESC LIMIT 1")
    suspend fun getLatestBp(userId: Long): BodyMetricEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(metric: BodyMetricEntity): Long

    @Delete
    suspend fun delete(metric: BodyMetricEntity)

    @Query("DELETE FROM body_metrics WHERE id = :id")
    suspend fun deleteById(id: Long)
}
