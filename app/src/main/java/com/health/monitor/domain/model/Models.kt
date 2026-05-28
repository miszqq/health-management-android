package com.health.monitor.domain.model

data class DashboardStats(
    val cyclePhase: String? = null,
    val cyclePhaseLabel: String? = null,
    val cycleDay: Int = 0,
    val nextPeriodDate: String? = null,
    val latestWeight: Double? = null,
    val latestWeightDate: String? = null,
    val latestSystolicBp: Int? = null,
    val latestDiastolicBp: Int? = null,
    val latestBpDate: String? = null,
    val currentWeek: Int? = null,
    val dueDate: String? = null,
    val unreadSuggestionsCount: Int = 0,
    val weightTrend: List<ChartPoint> = emptyList()
)

data class CyclePrediction(
    val nextPeriodDate: String? = null,
    val ovulationDate: String? = null,
    val fertileWindowStart: String? = null,
    val fertileWindowEnd: String? = null,
    val phase: String? = null,
    val phaseLabel: String? = null,
    val daysUntilNext: Int = 0,
    val cycleDay: Int = 0,
    val confidence: Int = 0
)

data class CycleAnalysis(
    val averageCycleLength: Double = 0.0,
    val averagePeriodLength: Double = 0.0,
    val minCycleLength: Int = 0,
    val maxCycleLength: Int = 0,
    val standardDeviation: Double = 0.0,
    val regularity: String = "暂无数据",
    val cycleLengths: List<Int> = emptyList(),
    val commonSymptoms: Map<String, Int> = emptyMap()
)

data class ChartPoint(
    val date: String,
    val value: Double
)

data class BpChartPoint(
    val date: String,
    val systolic: Double,
    val diastolic: Double
)

enum class SuggestionCategory(val label: String) {
    TIP("提示"),
    WARNING("警告"),
    ALERT("警报"),
    REMINDER("提醒"),
    ACHIEVEMENT("成就")
}
