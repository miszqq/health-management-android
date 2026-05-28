package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.PregnancyInfoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PregnancyDao {
    @Query("SELECT * FROM pregnancy_info WHERE userId = :userId AND status = 'active' LIMIT 1")
    suspend fun getActivePregnancy(userId: Long): PregnancyInfoEntity?

    @Query("SELECT * FROM pregnancy_info WHERE userId = :userId AND status = 'active' LIMIT 1")
    fun getActivePregnancyFlow(userId: Long): Flow<PregnancyInfoEntity?>

    @Query("SELECT * FROM pregnancy_info WHERE userId = :userId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatest(userId: Long): PregnancyInfoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(info: PregnancyInfoEntity): Long

    @Update
    suspend fun update(info: PregnancyInfoEntity)

    @Query("UPDATE pregnancy_info SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM pregnancy_info WHERE id = :id")
    suspend fun deleteById(id: Long)
}
