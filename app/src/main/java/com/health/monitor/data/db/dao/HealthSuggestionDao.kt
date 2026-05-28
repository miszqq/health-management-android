package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.HealthSuggestionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthSuggestionDao {
    @Query("SELECT * FROM health_suggestions WHERE userId = :userId AND isDismissed = 0 ORDER BY priority DESC, createdAt DESC")
    fun getActiveFlow(userId: Long): Flow<List<HealthSuggestionEntity>>

    @Query("SELECT * FROM health_suggestions WHERE userId = :userId AND isDismissed = 0 AND isRead = 0 ORDER BY priority DESC, createdAt DESC")
    suspend fun getUnread(userId: Long): List<HealthSuggestionEntity>

    @Query("SELECT COUNT(*) FROM health_suggestions WHERE userId = :userId AND isDismissed = 0 AND isRead = 0")
    fun getUnreadCountFlow(userId: Long): Flow<Int>

    @Insert
    suspend fun insert(suggestion: HealthSuggestionEntity): Long

    @Insert
    suspend fun insertAll(suggestions: List<HealthSuggestionEntity>)

    @Query("UPDATE health_suggestions SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE health_suggestions SET isDismissed = 1 WHERE id = :id")
    suspend fun dismiss(id: Long)

    @Query("DELETE FROM health_suggestions WHERE userId = :userId")
    suspend fun deleteAllByUser(userId: Long)
}
