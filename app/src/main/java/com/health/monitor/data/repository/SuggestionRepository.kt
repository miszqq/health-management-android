package com.health.monitor.data.repository

import com.health.monitor.data.db.dao.HealthSuggestionDao
import com.health.monitor.data.db.entity.HealthSuggestionEntity
import kotlinx.coroutines.flow.Flow

class SuggestionRepository(private val suggestionDao: HealthSuggestionDao) {
    fun getActiveFlow(userId: Long): Flow<List<HealthSuggestionEntity>> = suggestionDao.getActiveFlow(userId)
    fun getUnreadCountFlow(userId: Long): Flow<Int> = suggestionDao.getUnreadCountFlow(userId)
    suspend fun getUnread(userId: Long): List<HealthSuggestionEntity> = suggestionDao.getUnread(userId)

    suspend fun insert(suggestion: HealthSuggestionEntity): Long = suggestionDao.insert(suggestion)
    suspend fun insertAll(suggestions: List<HealthSuggestionEntity>) = suggestionDao.insertAll(suggestions)

    suspend fun markAsRead(id: Long) = suggestionDao.markAsRead(id)
    suspend fun dismiss(id: Long) = suggestionDao.dismiss(id)
    suspend fun deleteAllByUser(userId: Long) = suggestionDao.deleteAllByUser(userId)

    suspend fun runAnalysis(userId: Long, logs: List<com.health.monitor.data.db.entity.CycleLogEntity>,
                            metrics: List<com.health.monitor.data.db.entity.BodyMetricEntity>,
                            pregnancy: com.health.monitor.data.db.entity.PregnancyInfoEntity?) {
        suggestionDao.deleteAllByUser(userId)
        val suggestions = mutableListOf<HealthSuggestionEntity>()

        if (logs.isNotEmpty()) {
            val lengths = logs.mapNotNull { it.cycleLength }
            if (lengths.isNotEmpty()) {
                val avg = lengths.average()
                suggestions.add(HealthSuggestionEntity(
                    userId = userId, category = "tip", title = "周期规律性分析",
                    content = "你的平均周期长度为 ${"%.1f".format(avg)} 天。",
                    priority = 2
                ))
                if (lengths.size >= 3) {
                    val variance = lengths.map { (it - avg) * (it - avg) }.average()
                    val stdDev = kotlin.math.sqrt(variance)
                    if (stdDev > 7) {
                        suggestions.add(HealthSuggestionEntity(
                            userId = userId, category = "warning", title = "周期不太规律",
                            content = "你的周期波动较大（标准差 ${"%.1f".format(stdDev)} 天），建议关注生活作息和压力管理。",
                            priority = 4
                        ))
                    }
                    if (avg < 21) {
                        suggestions.add(HealthSuggestionEntity(
                            userId = userId, category = "alert", title = "周期过短",
                            content = "平均周期短于21天，建议咨询医生。",
                            priority = 5
                        ))
                    }
                    if (avg > 35) {
                        suggestions.add(HealthSuggestionEntity(
                            userId = userId, category = "alert", title = "周期过长",
                            content = "平均周期超过35天，建议咨询医生。",
                            priority = 5
                        ))
                    }
                }
            }
        }

        val weightMetrics = metrics.filter { it.weightKg != null }
        if (weightMetrics.size >= 2) {
            val sorted = weightMetrics.sortedBy { it.metricDate }
            val first = sorted.first().weightKg!!
            val last = sorted.last().weightKg!!
            if (last > first * 1.05) {
                suggestions.add(HealthSuggestionEntity(
                    userId = userId, category = "tip", title = "体重有所增加",
                    content = "近期体重呈上升趋势，建议关注饮食和运动。",
                    priority = 2
                ))
            }
        }

        val bpMetrics = metrics.filter { it.systolicBp != null }
        if (bpMetrics.isNotEmpty()) {
            val latest = bpMetrics.last()
            if (latest.systolicBp!! >= 140 || latest.diastolicBp!! >= 90) {
                suggestions.add(HealthSuggestionEntity(
                    userId = userId, category = "warning", title = "血压偏高",
                    content = "最近一次血压 ${latest.systolicBp}/${latest.diastolicBp}，建议监测并咨询医生。",
                    priority = 4
                ))
            }
        }

        if (pregnancy != null) {
            suggestions.add(HealthSuggestionEntity(
                userId = userId, category = "achievement", title = "孕期进行中",
                content = "你已开启孕期旅程，记得按时产检！",
                priority = 1
            ))
        }

        if (logs.isEmpty()) {
            suggestions.add(HealthSuggestionEntity(
                userId = userId, category = "tip", title = "开始记录经期",
                content = "记录经期信息可获取个性化健康分析和预测。",
                priority = 1
            ))
        }

        if (suggestions.isNotEmpty()) {
            suggestionDao.insertAll(suggestions)
        }
    }
}
