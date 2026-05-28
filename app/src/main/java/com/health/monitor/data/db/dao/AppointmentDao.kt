package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.PregnancyAppointmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppointmentDao {
    @Query("SELECT * FROM pregnancy_appointments WHERE pregnancyId = :pregnancyId ORDER BY appointmentDate DESC, createdAt DESC")
    fun getAllFlow(pregnancyId: Long): Flow<List<PregnancyAppointmentEntity>>

    @Query("SELECT * FROM pregnancy_appointments WHERE pregnancyId = :pregnancyId ORDER BY appointmentDate DESC, createdAt DESC")
    suspend fun getAll(pregnancyId: Long): List<PregnancyAppointmentEntity>

    @Query("SELECT * FROM pregnancy_appointments WHERE pregnancyId = :pregnancyId AND status = 'scheduled' AND appointmentDate >= :today ORDER BY appointmentDate ASC")
    suspend fun getUpcoming(pregnancyId: Long, today: String): List<PregnancyAppointmentEntity>

    @Query("SELECT * FROM pregnancy_appointments WHERE pregnancyId = :pregnancyId AND status = 'completed' ORDER BY appointmentDate DESC")
    suspend fun getCompleted(pregnancyId: Long): List<PregnancyAppointmentEntity>

    @Insert
    suspend fun insert(appointment: PregnancyAppointmentEntity): Long

    @Update
    suspend fun update(appointment: PregnancyAppointmentEntity)

    @Query("UPDATE pregnancy_appointments SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Delete
    suspend fun delete(appointment: PregnancyAppointmentEntity)

    @Query("DELETE FROM pregnancy_appointments WHERE id = :id")
    suspend fun deleteById(id: Long)
}
