package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.PregnancySymptomEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PregnancySymptomDao {
    @Query("SELECT * FROM pregnancy_symptoms WHERE pregnancyId = :pregnancyId ORDER BY symptomDate DESC, createdAt DESC")
    fun getAllFlow(pregnancyId: Long): Flow<List<PregnancySymptomEntity>>

    @Query("SELECT * FROM pregnancy_symptoms WHERE pregnancyId = :pregnancyId ORDER BY symptomDate DESC, createdAt DESC")
    suspend fun getAll(pregnancyId: Long): List<PregnancySymptomEntity>

    @Insert
    suspend fun insert(symptom: PregnancySymptomEntity): Long

    @Delete
    suspend fun delete(symptom: PregnancySymptomEntity)

    @Query("DELETE FROM pregnancy_symptoms WHERE id = :id")
    suspend fun deleteById(id: Long)
}
