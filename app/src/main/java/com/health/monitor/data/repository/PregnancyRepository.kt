package com.health.monitor.data.repository

import com.health.monitor.data.db.dao.*
import com.health.monitor.data.db.entity.*
import com.health.monitor.data.db.SeedData
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class PregnancyRepository(
    private val pregnancyDao: PregnancyDao,
    private val kickCountDao: KickCountDao,
    private val contractionDao: ContractionDao,
    private val appointmentDao: AppointmentDao,
    private val symptomDao: PregnancySymptomDao
) {
    suspend fun getActivePregnancy(userId: Long): PregnancyInfoEntity? = pregnancyDao.getActivePregnancy(userId)
    fun getActivePregnancyFlow(userId: Long): Flow<PregnancyInfoEntity?> = pregnancyDao.getActivePregnancyFlow(userId)

    suspend fun startPregnancy(userId: Long, lmpDate: String, preWeight: Double?, height: Double?, babyCount: Int = 1): Long {
        val dueDate = LocalDate.parse(lmpDate).plusDays(280).toString()
        val info = PregnancyInfoEntity(
            userId = userId,
            lmpDate = lmpDate,
            dueDate = dueDate,
            prePregnancyWeightKg = preWeight,
            heightCm = height,
            babyCount = babyCount
        )
        return pregnancyDao.insert(info)
    }

    suspend fun endPregnancy(id: Long) = pregnancyDao.updateStatus(id, "completed")
    suspend fun deletePregnancy(id: Long) = pregnancyDao.deleteById(id)

    suspend fun getCurrentWeek(lmpDate: String): Int {
        val lmp = LocalDate.parse(lmpDate)
        val days = ChronoUnit.DAYS.between(lmp, LocalDate.now()).toInt()
        return (days / 7).coerceIn(0, 42)
    }

    suspend fun getTrimester(week: Int): Int = when {
        week <= 12 -> 1
        week <= 27 -> 2
        else -> 3
    }

    suspend fun getBabyMilestone(week: Int): Map<String, String>? {
        val closest = SeedData.babyMilestones.keys.minByOrNull { kotlin.math.abs(it - week) }
        return closest?.let { SeedData.babyMilestones[it] }
    }

    suspend fun getNutritionAdvice(trimester: Int): List<Map<String, String>> {
        val key = when (trimester) {
            1 -> "early"; 2 -> "mid"; else -> "late"
        }
        return SeedData.nutritionByTrimester[key] ?: emptyList()
    }

    fun getKicksFlow(pregnancyId: Long): Flow<List<KickCountEntity>> = kickCountDao.getAllFlow(pregnancyId)
    suspend fun getKicks(pregnancyId: Long): List<KickCountEntity> = kickCountDao.getAll(pregnancyId)
    suspend fun insertKick(kick: KickCountEntity): Long = kickCountDao.insert(kick)
    suspend fun deleteKick(id: Long) = kickCountDao.deleteById(id)

    fun getContractionsFlow(pregnancyId: Long): Flow<List<ContractionEntity>> = contractionDao.getAllFlow(pregnancyId)
    suspend fun getContractions(pregnancyId: Long): List<ContractionEntity> = contractionDao.getAll(pregnancyId)
    suspend fun insertContraction(c: ContractionEntity): Long = contractionDao.insert(c)
    suspend fun updateContraction(c: ContractionEntity) = contractionDao.update(c)
    suspend fun deleteContraction(id: Long) = contractionDao.deleteById(id)
    suspend fun getLatestContraction(pregnancyId: Long): ContractionEntity? = contractionDao.getLatest(pregnancyId)

    fun getAppointmentsFlow(pregnancyId: Long): Flow<List<PregnancyAppointmentEntity>> = appointmentDao.getAllFlow(pregnancyId)
    suspend fun getUpcomingAppointments(pregnancyId: Long): List<PregnancyAppointmentEntity> =
        appointmentDao.getUpcoming(pregnancyId, LocalDate.now().toString())
    suspend fun getCompletedAppointments(pregnancyId: Long): List<PregnancyAppointmentEntity> = appointmentDao.getCompleted(pregnancyId)
    suspend fun insertAppointment(a: PregnancyAppointmentEntity): Long = appointmentDao.insert(a)
    suspend fun updateAppointmentStatus(id: Long, status: String) = appointmentDao.updateStatus(id, status)
    suspend fun deleteAppointment(id: Long) = appointmentDao.deleteById(id)

    fun getSymptomsFlow(pregnancyId: Long): Flow<List<PregnancySymptomEntity>> = symptomDao.getAllFlow(pregnancyId)
    suspend fun getSymptoms(pregnancyId: Long): List<PregnancySymptomEntity> = symptomDao.getAll(pregnancyId)
    suspend fun insertSymptom(s: PregnancySymptomEntity): Long = symptomDao.insert(s)
    suspend fun deleteSymptom(id: Long) = symptomDao.deleteById(id)
}
