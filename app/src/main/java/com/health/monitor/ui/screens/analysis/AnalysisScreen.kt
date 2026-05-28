package com.health.monitor.ui.screens.analysis

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.health.monitor.HealthApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// region Data Models

data class HealthSuggestion(
    val id: Long,
    val category: String,
    val title: String,
    val content: String,
    val date: String,
    val isRead: Boolean
)

data class CycleAnalysisData(
    val cycleLengths: List<Int>,
    val averageLength: Double,
    val minLength: Int,
    val maxLength: Int,
    val regularity: String
)

// endregion

// region Color Helpers

private val CategoryColors = mapOf(
    "提示" to Color(0xFF2196F3),
    "警告" to Color(0xFFFF9800),
    "警报" to Color(0xFFF44336),
    "提醒" to Color(0xFF4CAF50),
    "成就" to Color(0xFF9C27B0)
)

private val Pink = Color(0xFFE91E63)

private fun categoryColor(category: String): Color =
    CategoryColors[category] ?: Color.Gray

private fun mapCategoryLabel(cat: String): String = when (cat.lowercase()) {
    "tip" -> "提示"
    "warning" -> "警告"
    "alert" -> "警报"
    "reminder" -> "提醒"
    "achievement" -> "成就"
    else -> cat
}

// endregion

// region Main Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(app: HealthApp, userId: Long) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var suggestions by remember { mutableStateOf<List<HealthSuggestion>>(emptyList()) }
    var cycleData by remember { mutableStateOf<CycleAnalysisData?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(userId) {
        isLoading = true
        try {
            val entities = app.suggestionRepository.getActiveFlow(userId).first()
            suggestions = entities.map { e ->
                HealthSuggestion(
                    id = e.id,
                    category = mapCategoryLabel(e.category),
                    title = e.title,
                    content = e.content,
                    date = java.text.SimpleDateFormat("MM/dd", java.util.Locale.getDefault()).format(java.util.Date(e.createdAt)),
                    isRead = e.isRead
                )
            }
            val analysis = app.cycleRepository.analyze(userId)
            cycleData = CycleAnalysisData(
                cycleLengths = analysis.cycleLengths,
                averageLength = analysis.averageCycleLength,
                minLength = analysis.minCycleLength,
                maxLength = analysis.maxCycleLength,
                regularity = analysis.regularity
            )
            errorMessage = null
        } catch (e: Exception) {
            errorMessage = "加载数据失败"
            snackbarHostState.showSnackbar("加载数据失败: ${e.message}")
        } finally {
            isLoading = false
        }
    }

    val unreadCount = suggestions.count { !it.isRead }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text("健康分析", fontWeight = FontWeight.Bold)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Run analysis button
            Button(
                onClick = {
                    scope.launch {
                        isAnalyzing = true
                        try {
                            val logs = app.cycleRepository.getAll(userId)
                            val metrics = app.healthRepository.getAllFlow(userId).first()
                            val pregnancy = app.pregnancyRepository.getActivePregnancy(userId)
                            app.suggestionRepository.runAnalysis(userId, logs, metrics, pregnancy)
                            val entities = app.suggestionRepository.getActiveFlow(userId).first()
                            suggestions = entities.map { e ->
                                HealthSuggestion(
                                    id = e.id,
                                    category = mapCategoryLabel(e.category),
                                    title = e.title,
                                    content = e.content,
                                    date = java.text.SimpleDateFormat("MM/dd", java.util.Locale.getDefault()).format(java.util.Date(e.createdAt)),
                                    isRead = e.isRead
                                )
                            }
                            snackbarHostState.showSnackbar("分析完成")
                        } catch (e: Exception) {
                            snackbarHostState.showSnackbar("分析失败: ${e.message}")
                        } finally {
                            isAnalyzing = false
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(48.dp),
                enabled = !isAnalyzing,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Pink)
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("运行分析", fontSize = 16.sp)
            }

            // Tabs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = Pink
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        if (unreadCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = Pink
                                    ) {
                                        Text(
                                            text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            ) {
                                Text("建议列表")
                            }
                        } else {
                            Text("建议列表")
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("周期分析") }
                )
            }

            // Tab content
            when (selectedTab) {
                0 -> SuggestionsTab(
                    suggestions = suggestions,
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    onMarkRead = { id ->
                        scope.launch {
                            try {
                                app.suggestionRepository.markAsRead(id)
                                suggestions = suggestions.map { s ->
                                    if (s.id == id) s.copy(isRead = true) else s
                                }
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("操作失败")
                            }
                        }
                    },
                    onIgnore = { id ->
                        scope.launch {
                            try {
                                app.suggestionRepository.dismiss(id)
                                suggestions = suggestions.filter { s -> s.id != id }
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("操作失败")
                            }
                        }
                    },
                    onRunAnalysis = {
                        scope.launch {
                            isAnalyzing = true
                            try {
                                val logs = app.cycleRepository.getAll(userId)
                                val metrics = app.healthRepository.getAllFlow(userId).first()
                                val pregnancy = app.pregnancyRepository.getActivePregnancy(userId)
                                app.suggestionRepository.runAnalysis(userId, logs, metrics, pregnancy)
                                val entities = app.suggestionRepository.getActiveFlow(userId).first()
                                suggestions = entities.map { e ->
                                    HealthSuggestion(
                                        id = e.id,
                                        category = mapCategoryLabel(e.category),
                                        title = e.title,
                                        content = e.content,
                                        date = java.text.SimpleDateFormat("MM/dd", java.util.Locale.getDefault()).format(java.util.Date(e.createdAt)),
                                        isRead = e.isRead
                                    )
                                }
                            } catch (_: Exception) {
                            } finally {
                                isAnalyzing = false
                            }
                        }
                    }
                )
                1 -> CycleAnalysisTab(
                    cycleData = cycleData,
                    isLoading = isLoading,
                    errorMessage = errorMessage
                )
            }
        }
    }
}

// endregion

// region Suggestions Tab

@Composable
private fun SuggestionsTab(
    suggestions: List<HealthSuggestion>,
    isLoading: Boolean,
    errorMessage: String?,
    onMarkRead: (Long) -> Unit,
    onIgnore: (Long) -> Unit,
    onRunAnalysis: () -> Unit
) {
    when {
        isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Pink)
            }
        }

        errorMessage != null && suggestions.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Pink.copy(alpha = 0.5f)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        errorMessage,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(onClick = onRunAnalysis) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("重新加载")
                    }
                }
            }
        }

        suggestions.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        tint = Pink.copy(alpha = 0.4f)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "暂无健康建议",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "点击上方按钮运行分析以获取个性化建议",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.height(24.dp))
                    OutlinedButton(onClick = onRunAnalysis) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("运行分析")
                    }
                }
            }
        }

        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(suggestions, key = { it.id }) { suggestion ->
                    SuggestionCard(
                        suggestion = suggestion,
                        onMarkRead = { onMarkRead(suggestion.id) },
                        onIgnore = { onIgnore(suggestion.id) }
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

// endregion

// region Suggestion Card

@Composable
private fun SuggestionCard(
    suggestion: HealthSuggestion,
    onMarkRead: () -> Unit,
    onIgnore: () -> Unit
) {
    val catColor = categoryColor(suggestion.category)
    val surfaceColor by animateColorAsState(
        targetValue = if (suggestion.isRead)
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        else
            MaterialTheme.colorScheme.surface,
        label = "cardBg"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (suggestion.isRead) 0.dp else 2.dp
        )
    ) {
        Row(modifier = Modifier.heightIn(min = 88.dp)) {
            // Colored left border strip
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(catColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp)
            ) {
                // Category badge + date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = catColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = suggestion.category,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            color = catColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = suggestion.date,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(6.dp))

                // Title
                Text(
                    text = suggestion.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                // Content preview
                Text(
                    text = suggestion.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(8.dp))

                // Actions
                if (!suggestion.isRead) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onMarkRead,
                            modifier = Modifier.height(32.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Pink.copy(alpha = 0.1f),
                                contentColor = Pink
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                        ) {
                            Text("标记已读", fontSize = 12.sp)
                        }
                        TextButton(
                            onClick = onIgnore,
                            modifier = Modifier.height(32.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                        ) {
                            Text(
                                "忽略",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Text(
                        text = "已读",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

// endregion

// region Cycle Analysis Tab

@Composable
private fun CycleAnalysisTab(
    cycleData: CycleAnalysisData?,
    isLoading: Boolean,
    errorMessage: String?
) {
    when {
        isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Pink)
            }
        }

        cycleData == null || cycleData.cycleLengths.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.EventNote,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Pink.copy(alpha = 0.5f)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "暂无周期数据",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (errorMessage != null) "加载失败: $errorMessage"
                        else "记录更多周期后即可查看分析",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        else -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                CycleStatsRow(cycleData)
                Spacer(Modifier.height(16.dp))
                RegularityCard(cycleData.regularity)
                Spacer(Modifier.height(24.dp))
                SectionTitle("近12次周期长度（天）")
                Spacer(Modifier.height(12.dp))
                CycleBarChart(
                    data = cycleData.cycleLengths,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                )
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun CycleStatsRow(data: CycleAnalysisData) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            title = "平均周期",
            value = String.format("%.1f", data.averageLength),
            unit = "天",
            color = Pink
        )
        StatCard(
            modifier = Modifier.weight(1f),
            title = "最短周期",
            value = "${data.minLength}",
            unit = "天",
            color = Color(0xFFFF9800)
        )
        StatCard(
            modifier = Modifier.weight(1f),
            title = "最长周期",
            value = "${data.maxLength}",
            unit = "天",
            color = Color(0xFF9C27B0)
        )
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    unit: String,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = unit,
                fontSize = 12.sp,
                color = color.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun RegularityCard(regularity: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Pink.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = Pink,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "周期规律性",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    regularity,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = Pink
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
    )
}

// endregion

// region Bar Chart

@Composable
private fun CycleBarChart(
    data: List<Int>,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) return

    val maxValue = data.max().toFloat().coerceAtLeast(1f)

    Column(modifier = modifier) {
        // Canvas area for bars
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val chartWidth = size.width
            val chartHeight = size.height - 24f
            val barCount = data.size
            val totalGap = chartWidth * 0.35f
            val gapPerBar = totalGap / barCount
            val barWidth = (chartWidth - totalGap) / barCount

            data.forEachIndexed { index, value ->
                val barHeight = (value / maxValue) * (chartHeight - 8f)
                val x = index * (barWidth + gapPerBar)
                val y = chartHeight - barHeight

                // Draw bar with rounded top
                drawRoundRect(
                    color = Pink,
                    topLeft = Offset(x, y),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(
                        x = (barWidth / 2).coerceAtMost(6f),
                        y = 6f
                    )
                )

                // Value labels omitted (compatibility with Compose version)
            }
        }

        // X-axis month labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 0.dp, end = 0.dp)
        ) {
            val totalGapFraction = 0.35f
            data.forEachIndexed { index, _ ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

// endregion
