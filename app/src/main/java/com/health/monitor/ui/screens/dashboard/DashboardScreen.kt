package com.health.monitor.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.health.monitor.HealthApp
import com.health.monitor.data.db.entity.BodyMetricEntity
import com.health.monitor.data.db.entity.HealthSuggestionEntity
import com.health.monitor.data.db.entity.PregnancyInfoEntity
import com.health.monitor.domain.model.ChartPoint
import com.health.monitor.domain.model.CyclePrediction
import com.health.monitor.ui.navigation.NavRoutes
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

// ─────────────────────────────────────────────────────────
// Colors (aligned with ui.theme)
// ─────────────────────────────────────────────────────────
private val Pink = Color(0xFFF472B6)
private val PinkDark = Color(0xFFD4468A)
private val PinkLight = Color(0xFFFFE0F0)
private val Purple = Color(0xFF9C27B0)
private val Red = Color(0xFFE53935)
private val Orange = Color(0xFFFB8C00)
private val Green = Color(0xFF43A047)
private val Blue = Color(0xFF1E88E5)
private val Gray = Color(0xFF9E9E9E)

// Phase badge colors
private val phaseColorMap = mapOf(
    "menstrual" to Pink,
    "follicular" to PinkLight,
    "fertile" to PinkDark,
    "luteal" to Purple
)

// Suggestion category colors
private val suggestionColor = mapOf(
    "tip" to Blue,
    "warning" to Orange,
    "alert" to Red,
    "reminder" to Green,
    "achievement" to Purple
)

private val suggestionIcons = mapOf(
    "tip" to Icons.Default.Lightbulb,
    "warning" to Icons.Default.Warning,
    "alert" to Icons.Default.Error,
    "reminder" to Icons.Default.Notifications,
    "achievement" to Icons.Default.EmojiEvents
)

private val suggestionLabels = mapOf(
    "tip" to "提示",
    "warning" to "警告",
    "alert" to "警报",
    "reminder" to "提醒",
    "achievement" to "成就"
)

// ─────────────────────────────────────────────────────────
// Main Screen
// ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    app: HealthApp,
    userId: Long,
    navController: androidx.navigation.NavController,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    // ── State ──
    var cyclePrediction by remember { mutableStateOf<CyclePrediction?>(null) }
    var latestWeight by remember { mutableStateOf<BodyMetricEntity?>(null) }
    var latestBp by remember { mutableStateOf<BodyMetricEntity?>(null) }
    var activePregnancy by remember { mutableStateOf<PregnancyInfoEntity?>(null) }
    var weightData by remember { mutableStateOf<List<ChartPoint>>(emptyList()) }
    var suggestions by remember { mutableStateOf<List<HealthSuggestionEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // ── Initial Load ──
    LaunchedEffect(Unit) {
        try {
            cyclePrediction = app.cycleRepository.predictNextPeriod(userId)
            latestWeight = app.healthRepository.getLatestWeight(userId)
            latestBp = app.healthRepository.getLatestBp(userId)
            activePregnancy = app.pregnancyRepository.getActivePregnancy(userId)
            weightData = app.healthRepository.getWeightChart(userId, 30)
            suggestions = app.suggestionRepository.getUnread(userId)
        } catch (_: Exception) {
            // silently handle DB errors on first load
        }
        isLoading = false
    }

    // ── Actions ──
    val markAsRead: (Long) -> Unit = { id ->
        scope.launch {
            try {
                app.suggestionRepository.markAsRead(id)
                suggestions = suggestions.filter { it.id != id }
            } catch (_: Exception) { }
        }
    }

    val dismiss: (Long) -> Unit = { id ->
        scope.launch {
            try {
                app.suggestionRepository.dismiss(id)
                suggestions = suggestions.filter { it.id != id }
            } catch (_: Exception) { }
        }
    }

    // ── UI ──
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // ─── Header ───
        Text(
            text = "健康概览",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // ─── Cycle Status Card ───
        CycleStatusCard(prediction = cyclePrediction)

        Spacer(modifier = Modifier.height(12.dp))

        // ─── Latest Metrics Row ───
        MetricsRow(latestWeight = latestWeight, latestBp = latestBp)

        Spacer(modifier = Modifier.height(12.dp))

        // ─── Pregnancy Status Card (if active) ───
        if (activePregnancy != null) {
            PregnancyStatusCard(pregnancy = activePregnancy!!,
                onNavigate = { navController.navigate(NavRoutes.PREGNANCY) })
            Spacer(modifier = Modifier.height(12.dp))
        }

        // ─── Weight Trend Chart ───
        SectionTitle(title = "体重趋势")
        Spacer(modifier = Modifier.height(8.dp))
        WeightTrendChart(weightData = weightData)

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Health Suggestions ───
        if (suggestions.isNotEmpty()) {
            SectionTitle(title = "健康建议", count = suggestions.size)
            Spacer(modifier = Modifier.height(8.dp))
            suggestions.forEach { suggestion ->
                SuggestionCard(
                    suggestion = suggestion,
                    onMarkRead = markAsRead,
                    onDismiss = dismiss
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        // ─── Quick Action Buttons ───
        SectionTitle(title = "快捷操作")
        Spacer(modifier = Modifier.height(8.dp))
        QuickActionButtons(navController = navController)

        Spacer(modifier = Modifier.height(24.dp))

        // Loading indicator shown only if still loading
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Section Title Helper
// ─────────────────────────────────────────────────────────

@Composable
private fun SectionTitle(title: String, count: Int? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (count != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            ) {
                Text(
                    text = "$count",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// 1. Cycle Status Card
// ─────────────────────────────────────────────────────────

@Composable
private fun CycleStatusCard(
    prediction: CyclePrediction?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "经期状态",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (prediction == null || prediction.phaseLabel == null) {
                // Empty state
                Text(
                    text = "尚未记录经期数据",
                    fontSize = 14.sp,
                    color = Gray,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Text(
                    text = "开始记录经期可获取周期预测",
                    fontSize = 12.sp,
                    color = Gray.copy(alpha = 0.7f)
                )
            } else {
                // Phase badge
                val phaseColor = phaseColorMap[prediction.phase] ?: MaterialTheme.colorScheme.primary

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = phaseColor.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = prediction.phaseLabel ?: "未知",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = phaseColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Confidence indicator
                    if (prediction.confidence > 0) {
                        Text(
                            text = "预测可信度 ${prediction.confidence}%",
                            fontSize = 11.sp,
                            color = Gray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Info rows
                Row(modifier = Modifier.fillMaxWidth()) {
                    InfoItem(
                        label = "周期第 ${prediction.cycleDay} 天",
                        icon = Icons.Default.Today,
                        modifier = Modifier.weight(1f)
                    )
                    InfoItem(
                        label = if (prediction.daysUntilNext >= 0)
                            "距下次经期 ${prediction.daysUntilNext} 天"
                        else
                            "预计已过 ${-prediction.daysUntilNext} 天",
                        icon = Icons.Default.DateRange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─────────────────────────────────────────────────────────
// 2. Latest Metrics Row
// ─────────────────────────────────────────────────────────

@Composable
private fun MetricsRow(
    latestWeight: BodyMetricEntity?,
    latestBp: BodyMetricEntity?,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Weight Card
        MetricSmallCard(
            title = "体重",
            icon = Icons.Default.MonitorWeight,
            value = if (latestWeight?.weightKg != null)
                "${"%.1f".format(latestWeight.weightKg)} kg"
            else
                null,
            date = latestWeight?.metricDate,
            modifier = Modifier.weight(1f)
        )

        // Blood Pressure Card
        MetricSmallCard(
            title = "血压",
            icon = Icons.Default.FavoriteBorder,
            value = if (latestBp?.systolicBp != null && latestBp.diastolicBp != null)
                "${latestBp.systolicBp}/${latestBp.diastolicBp} mmHg"
            else
                null,
            date = latestBp?.metricDate,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetricSmallCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String?,
    date: String?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))

            if (value != null) {
                Text(
                    text = value,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                if (date != null) {
                    Text(
                        text = formatDateDisplay(date),
                        fontSize = 10.sp,
                        color = Gray,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            } else {
                Text(
                    text = "尚未记录",
                    fontSize = 14.sp,
                    color = Gray,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// 3. Pregnancy Status Card
// ─────────────────────────────────────────────────────────

@Composable
private fun PregnancyStatusCard(
    pregnancy: PregnancyInfoEntity,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentWeek = remember(pregnancy) {
        try {
            val lmp = LocalDate.parse(pregnancy.lmpDate)
            val days = ChronoUnit.DAYS.between(lmp, LocalDate.now()).toInt().coerceAtLeast(0)
            days / 7
        } catch (_: Exception) { 0 }
    }

    val weekProgress = (currentWeek / 40f).coerceIn(0f, 1f)

    val trimester = when {
        currentWeek <= 12 -> "孕早期"
        currentWeek <= 27 -> "孕中期"
        else -> "孕晚期"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.BabyChangingStation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "孕期状态",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = trimester,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Week display
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "第 $currentWeek",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "周",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress bar (0-40 weeks)
            LinearProgressIndicator(
                progress = { weekProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "第1周", fontSize = 10.sp, color = Gray)
                Text(text = "第40周", fontSize = 10.sp, color = Gray)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Due date
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "预产期：${formatDateDisplay(pregnancy.dueDate)}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Navigate button
            TextButton(
                onClick = onNavigate,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(
                    text = "查看详情",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// 4. Weight Trend Chart (Canvas-based)
// ─────────────────────────────────────────────────────────

@Composable
private fun WeightTrendChart(
    weightData: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Title
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ShowChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "近30天体重",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (weightData.size < 2) {
                // Empty state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.TrendingFlat,
                            contentDescription = null,
                            tint = Gray.copy(alpha = 0.5f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "暂无体重数据",
                            fontSize = 14.sp,
                            color = Gray
                        )
                        Text(
                            text = "记录体重后即可查看趋势图",
                            fontSize = 12.sp,
                            color = Gray.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                // Sort data by date ascending
                val sortedData = remember(weightData) {
                    weightData.sortedBy { it.date }
                }

                val minWeight = remember(sortedData) {
                    (sortedData.minOf { it.value } - 1.5).coerceAtLeast(0.0)
                }
                val maxWeight = remember(sortedData) {
                    sortedData.maxOf { it.value } + 1.5
                }
                val weightRange = remember(sortedData) { maxWeight - minWeight }

                // Chart height
                val chartHeight = 180.dp
                val primaryColor = MaterialTheme.colorScheme.primary
                val primaryAlpha = primaryColor.copy(alpha = 0.1f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                        .padding(start = 36.dp, end = 12.dp, top = 8.dp, bottom = 24.dp)
                ) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height
                    val pointCount = sortedData.size

                    if (pointCount < 2 || weightRange <= 0) return@Canvas

                    // ── Draw horizontal grid lines (4 lines) ──
                    val gridCount = 4
                    val gridColor = Color(0xFFE8E8E8)
                    for (i in 0..gridCount) {
                        val y = canvasHeight * i / gridCount
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(canvasWidth, y),
                            strokeWidth = 1f
                        )
                    }

                    // ── Draw Y-axis labels ──
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#999999")
                        textSize = 24f
                        textAlign = android.graphics.Paint.Align.RIGHT
                    }
                    for (i in 0..gridCount) {
                        val y = canvasHeight * i / gridCount
                        val value = maxWeight - weightRange * i / gridCount
                        drawContext.canvas.nativeCanvas.drawText(
                            "%.0f".format(value),
                            -6f,
                            y + 8f,
                            paint
                        )
                    }

                    // ── Draw data points & connecting lines ──
                    val stepX = canvasWidth / (pointCount - 1).coerceAtLeast(1)

                    // Map each data point to canvas coordinates
                    val points = sortedData.mapIndexed { index, point ->
                        val x = index * stepX
                        val y = ((maxWeight - point.value) / weightRange * canvasHeight).toFloat()
                        Offset(x, y)
                    }

                    // Draw connecting line path
                    val linePath = Path().apply {
                        moveTo(points[0].x, points[0].y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }

                    drawPath(
                        path = linePath,
                        color = primaryColor,
                        style = Stroke(width = 3f, cap = StrokeCap.Round)
                    )

                    // Draw gradient fill under the line
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, canvasHeight)
                        lineTo(points.first().x, canvasHeight)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        color = primaryAlpha
                    )

                    // Draw data point dots
                    points.forEach { point ->
                        drawCircle(
                            color = Color.White,
                            radius = 5f,
                            center = point
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = 4f,
                            center = point
                        )
                    }

                    // ── Draw month/day labels (show first, middle, last) ──
                    val labelPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#999999")
                        textSize = 22f
                        textAlign = android.graphics.Paint.Align.CENTER
                    }

                    val labelIndices = when {
                        pointCount <= 2 -> listOf(0, pointCount - 1)
                        pointCount <= 5 -> listOf(0, pointCount / 2, pointCount - 1)
                        else -> listOf(0, pointCount / 4, pointCount / 2, pointCount * 3 / 4, pointCount - 1)
                    }

                    labelIndices.distinct().forEach { idx ->
                        val dateStr = sortedData[idx].date
                        val displayDate = try {
                            val date = LocalDate.parse(dateStr)
                            "${date.monthValue}/${date.dayOfMonth}"
                        } catch (_: Exception) {
                            dateStr.takeLast(5)
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            displayDate,
                            points[idx].x,
                            canvasHeight + 18f,
                            labelPaint
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// 5. Health Suggestions
// ─────────────────────────────────────────────────────────

@Composable
private fun SuggestionCard(
    suggestion: HealthSuggestionEntity,
    onMarkRead: (Long) -> Unit,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val catColor = suggestionColor[suggestion.category] ?: Gray
    val catIcon = suggestionIcons[suggestion.category] ?: Icons.Default.Info
    val catLabel = suggestionLabels[suggestion.category] ?: suggestion.category

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Category icon
            Surface(
                shape = CircleShape,
                color = catColor.copy(alpha = 0.15f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = catIcon,
                        contentDescription = catLabel,
                        tint = catColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Content
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = suggestion.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = catColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = catLabel,
                            fontSize = 10.sp,
                            color = catColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = suggestion.content,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Action buttons
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onDismiss(suggestion.id) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "忽略",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("忽略", fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { onMarkRead(suggestion.id) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Done,
                            contentDescription = "已读",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("标为已读", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// 6. Quick Action Buttons
// ─────────────────────────────────────────────────────────

@Composable
private fun QuickActionButtons(
    navController: androidx.navigation.NavController,
    modifier: Modifier = Modifier
) {
    val actions = remember {
        listOf(
            QuickAction("记录经期", Icons.Default.Woman, NavRoutes.PERIOD),
            QuickAction("记录体重", Icons.Default.MonitorWeight, NavRoutes.METRICS),
            QuickAction("记录体温", Icons.Default.DeviceThermostat, NavRoutes.METRICS),
            QuickAction("孕期管理", Icons.Default.BabyChangingStation, NavRoutes.PREGNANCY)
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        actions.forEach { action ->
            QuickActionButton(
                label = action.label,
                icon = action.icon,
                onClick = { navController.navigate(action.route) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private data class QuickAction(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val route: String
)

@Composable
private fun QuickActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
// Utility
// ─────────────────────────────────────────────────────────

private fun formatDateDisplay(dateStr: String?): String {
    if (dateStr == null) return ""
    return try {
        val date = LocalDate.parse(dateStr)
        date.format(DateTimeFormatter.ofPattern("M月d日"))
    } catch (_: Exception) {
        dateStr
    }
}
