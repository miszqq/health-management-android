package com.health.monitor.data.repository

import com.health.monitor.data.db.dao.BodyMetricDao
import com.health.monitor.data.db.entity.BodyMetricEntity
import com.health.monitor.domain.model.BpChartPoint
import com.health.monitor.domain.model.ChartPoint
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class HealthRepository(private val bodyMetricDao: BodyMetricDao) {
    fun getAllFlow(userId: Long): Flow<List<BodyMetricEntity>> = bodyMetricDao.getAllFlow(userId)

    suspend fun getAll(userId: Long): List<BodyMetricEntity> = bodyMetricDao.getAll(userId)

    suspend fun getLatestWeight(userId: Long): BodyMetricEntity? = bodyMetricDao.getLatestWeight(userId)

    suspend fun getLatestBp(userId: Long): BodyMetricEntity? = bodyMetricDao.getLatestBp(userId)

    suspend fun insert(metric: BodyMetricEntity): Long = bodyMetricDao.insert(metric)

    suspend fun deleteById(id: Long) = bodyMetricDao.deleteById(id)

    suspend fun getWeightChart(userId: Long, days: Int): List<ChartPoint> {
        val startDate = LocalDate.now().minusDays(days.toLong()).toString()
        val metrics = bodyMetricDao.getByDateRange(userId, startDate)
        return metrics
            .filter { it.weightKg != null }
            .groupBy { it.metricDate }
            .map { (date, items) -> ChartPoint(date, items.mapNotNull { it.weightKg }.average()) }
            .sortedBy { it.date }
    }

    suspend fun getBbtChart(userId: Long, days: Int): List<ChartPoint> {
        val startDate = LocalDate.now().minusDays(days.toLong()).toString()
        val metrics = bodyMetricDao.getByDateRange(userId, startDate)
        return metrics
            .filter { it.bbtCelsius != null }
            .groupBy { it.metricDate }
            .map { (date, items) -> ChartPoint(date, items.mapNotNull { it.bbtCelsius }.average()) }
            .sortedBy { it.date }
    }

    suspend fun getBpChart(userId: Long, days: Int): List<BpChartPoint> {
        val startDate = LocalDate.now().minusDays(days.toLong()).toString()
        val metrics = bodyMetricDao.getByDateRange(userId, startDate)
        return metrics
            .filter { it.systolicBp != null && it.diastolicBp != null }
            .groupBy { it.metricDate }
            .map { (date, items) ->
                BpChartPoint(
                    date,
                    items.mapNotNull { it.systolicBp?.toDouble() }.average(),
                    items.mapNotNull { it.diastolicBp?.toDouble() }.average()
                )
            }
            .sortedBy { it.date }
    }
}
