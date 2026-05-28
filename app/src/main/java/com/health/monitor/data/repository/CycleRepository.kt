package com.health.monitor.data.repository

import com.health.monitor.data.db.dao.CycleLogDao
import com.health.monitor.data.db.entity.CycleLogEntity
import com.health.monitor.domain.model.CycleAnalysis
import com.health.monitor.domain.model.CyclePrediction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.sqrt

class CycleRepository(private val cycleLogDao: CycleLogDao) {
    fun getAllFlow(userId: Long): Flow<List<CycleLogEntity>> = cycleLogDao.getAllFlow(userId)

    suspend fun getAll(userId: Long): List<CycleLogEntity> = cycleLogDao.getAll(userId)

    suspend fun getRecent(userId: Long): List<CycleLogEntity> = cycleLogDao.getRecent(userId)

    suspend fun insert(log: CycleLogEntity): Long = cycleLogDao.insert(log)

    suspend fun update(log: CycleLogEntity) = cycleLogDao.update(log)

    suspend fun deleteById(id: Long) = cycleLogDao.deleteById(id)

    suspend fun predictNextPeriod(userId: Long): CyclePrediction {
        val logs = cycleLogDao.getRecent(userId).filter { it.cycleLength != null }
        if (logs.isEmpty()) return CyclePrediction()

        val avgCycle = logs.mapNotNull { it.cycleLength }.average()
        val avgPeriod = logs.mapNotNull { it.periodLength }.average()
        val lastLog = logs.firstOrNull() ?: return CyclePrediction()
        val lastStart = LocalDate.parse(lastLog.startDate)

        val nextStart = lastStart.plusDays(avgCycle.toLong())
        val ovulationDate = nextStart.minusDays(14)
        val fertileStart = ovulationDate.minusDays(5)
        val fertileEnd = ovulationDate.plusDays(1)
        val today = LocalDate.now()
        val daysUntilNext = ChronoUnit.DAYS.between(today, nextStart).toInt()
        val cycleDay = (ChronoUnit.DAYS.between(lastStart, today) % avgCycle.toLong()).toInt() + 1

        val confidence = when {
            logs.size >= 6 -> 85
            logs.size >= 3 -> 60
            else -> 30
        }

        val phase = when {
            avgCycle <= 0 -> null
            cycleDay <= avgPeriod.toInt() -> "menstrual"
            else -> {
                val follicularEnd = (avgCycle - 14).toInt()
                when {
                    cycleDay in (avgPeriod.toInt() + 1)..(follicularEnd - 2) -> "follicular"
                    cycleDay in (follicularEnd - 1)..(follicularEnd + 1) -> "fertile"
                    else -> "luteal"
                }
            }
        }

        val phaseLabel = when (phase) {
            "menstrual" -> "经期"
            "follicular" -> "卵泡期"
            "fertile" -> "排卵期"
            "luteal" -> "黄体期"
            else -> null
        }

        return CyclePrediction(
            nextPeriodDate = nextStart.toString(),
            ovulationDate = ovulationDate.toString(),
            fertileWindowStart = fertileStart.toString(),
            fertileWindowEnd = fertileEnd.toString(),
            phase = phase,
            phaseLabel = phaseLabel,
            daysUntilNext = daysUntilNext,
            cycleDay = if (cycleDay < 0) 1 else cycleDay,
            confidence = confidence
        )
    }

    suspend fun analyze(userId: Long): CycleAnalysis {
        val logs = getAll(userId).filter { it.cycleLength != null && it.periodLength != null }
        if (logs.isEmpty()) return CycleAnalysis()

        val lengths = logs.mapNotNull { it.cycleLength }
        val avgLength = lengths.average()
        val avgPeriod = logs.mapNotNull { it.periodLength }.average()
        val variance = lengths.map { (it - avgLength) * (it - avgLength) }.average()
        val stdDev = sqrt(variance)

        val regularity = when {
            lengths.size < 3 -> "数据不足"
            stdDev <= 2 -> "非常规律"
            stdDev <= 7 -> "较规律"
            else -> "不规律"
        }

        val symptomsMap = mutableMapOf<String, Int>()
        logs.forEach { log ->
            log.symptoms?.let { symStr ->
                try {
                    val arr = symStr.removeSurrounding("[", "]").split(",").map { it.trim().replace("\"", "") }
                    arr.forEach { s -> symptomsMap[s] = (symptomsMap[s] ?: 0) + 1 }
                } catch (_: Exception) {}
            }
        }

        return CycleAnalysis(
            averageCycleLength = avgLength,
            averagePeriodLength = avgPeriod,
            minCycleLength = lengths.minOrNull() ?: 0,
            maxCycleLength = lengths.maxOrNull() ?: 0,
            standardDeviation = stdDev,
            regularity = regularity,
            cycleLengths = lengths,
            commonSymptoms = symptomsMap
        )
    }
}
