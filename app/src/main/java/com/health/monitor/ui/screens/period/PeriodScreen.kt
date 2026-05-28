package com.health.monitor.ui.screens.period

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.health.monitor.HealthApp
import com.health.monitor.data.db.entity.CycleLogEntity
import com.health.monitor.domain.model.CycleAnalysis
import com.health.monitor.domain.model.CyclePrediction
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

// ─── Helper ───────────────────────────────────────────────────────────────────────

private fun millisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

private fun LocalDate.toMillis(): Long =
    atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

private fun computePeriodDays(logs: List<CycleLogEntity>): Set<LocalDate> {
    val days = mutableSetOf<LocalDate>()
    for (log in logs) {
        var date = LocalDate.parse(log.startDate)
        val end = LocalDate.parse(log.endDate)
        while (!date.isAfter(end)) {
            days.add(date)
            date = date.plusDays(1)
        }
    }
    return days
}

private val dateLabelFmt = DateTimeFormatter.ofPattern("M月d日")
private val fullDateFmt = DateTimeFormatter.ofPattern("yyyy年M月d日")

// ─── Main Screen ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PeriodScreen(app: HealthApp, userId: Long) {
    val scope = rememberCoroutineScope()

    val cycleLogs by app.cycleRepository.getAllFlow(userId).collectAsState(initial = emptyList())
    var prediction by remember { mutableStateOf<CyclePrediction?>(null) }
    var analysis by remember { mutableStateOf<CycleAnalysis?>(null) }

    LaunchedEffect(userId) {
        prediction = app.cycleRepository.predictNextPeriod(userId)
        analysis = app.cycleRepository.analyze(userId)
    }

    val predictedDays = remember(prediction, cycleLogs) {
        val nextStart = prediction?.nextPeriodDate?.let { LocalDate.parse(it) } ?: return@remember emptySet<LocalDate>()
        val avgLen = cycleLogs.mapNotNull { it.periodLength }.average().toInt().coerceAtLeast(1)
        (0 until avgLen).map { nextStart.plusDays(it.toLong()) }.toSet()
    }

    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var showLogDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<CycleLogEntity?>(null) }
    var defaultDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDeleteConfirm by remember { mutableStateOf<CycleLogEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("经期追踪", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingLog = null
                    defaultDate = null
                    showLogDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "添加记录")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Month navigation
            MonthNavigation(
                currentMonth = currentMonth,
                onPrevMonth = { currentMonth = currentMonth.minusMonths(1) },
                onNextMonth = { currentMonth = currentMonth.plusMonths(1) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar
            MonthCalendar(
                yearMonth = currentMonth,
                periodDays = computePeriodDays(cycleLogs),
                predictedDays = predictedDays,
                ovulationDay = prediction?.ovulationDate?.let { LocalDate.parse(it) },
                onDayClick = { date ->
                    val existing = cycleLogs.find { log ->
                        val s = LocalDate.parse(log.startDate)
                        val e = LocalDate.parse(log.endDate)
                        !s.isAfter(date) && !e.isBefore(date)
                    }
                    if (existing != null) {
                        editingLog = existing
                    } else {
                        editingLog = null
                        defaultDate = date
                    }
                    showLogDialog = true
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Prediction
            prediction?.let { CyclePredictionBar(it) }

            Spacer(modifier = Modifier.height(16.dp))

            // Analysis
            analysis?.let { CycleAnalysisSection(it) }

            Spacer(modifier = Modifier.height(16.dp))

            // History
            Text(
                "历史记录",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (cycleLogs.isEmpty()) {
                Text(
                    "暂无记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                cycleLogs
                    .sortedByDescending { it.startDate }
                    .forEach { log ->
                        CycleLogCard(
                            log = log,
                            onEdit = {
                                editingLog = log
                                defaultDate = null
                                showLogDialog = true
                            },
                            onDelete = { showDeleteConfirm = log }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
            }
        }
    }

    // Cycle Log Dialog
    if (showLogDialog) {
        CycleLogDialog(
            log = editingLog,
            defaultDate = defaultDate,
            userId = userId,
            onDismiss = {
                showLogDialog = false
                editingLog = null
                defaultDate = null
            },
            onSave = { log ->
                scope.launch {
                    val logToSave = if (log.id == 0L) {
                        // Calculate period length from dates
                        val periodLen = try {
                            ChronoUnit.DAYS.between(
                                LocalDate.parse(log.startDate),
                                LocalDate.parse(log.endDate)
                            ).toInt() + 1
                        } catch (_: Exception) { null }

                        // Calculate cycle length from previous log
                        val prevLogs = app.cycleRepository.getAll(userId)
                            .filter { it.id != log.id }
                            .sortedByDescending { it.startDate }
                        val cycleLen = prevLogs.firstOrNull()?.let { prev ->
                            try {
                                ChronoUnit.DAYS.between(
                                    LocalDate.parse(prev.startDate),
                                    LocalDate.parse(log.startDate)
                                ).toInt()
                            } catch (_: Exception) { null }
                        }

                        log.copy(periodLength = periodLen, cycleLength = cycleLen)
                    } else {
                        // Update: recalculate period length if dates changed
                        val periodLen = try {
                            ChronoUnit.DAYS.between(
                                LocalDate.parse(log.startDate),
                                LocalDate.parse(log.endDate)
                            ).toInt() + 1
                        } catch (_: Exception) { null }
                        log.copy(periodLength = periodLen)
                    }
                    if (logToSave.id == 0L) app.cycleRepository.insert(logToSave)
                    else app.cycleRepository.update(logToSave)
                    showLogDialog = false
                    editingLog = null
                    defaultDate = null
                }
            }
        )
    }

    // Delete confirmation
    showDeleteConfirm?.let { log ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = { Text("确认删除") },
            text = { Text("确定要删除这条经期记录吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            app.cycleRepository.deleteById(log.id)
                            showDeleteConfirm = null
                        }
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) {
                    Text("取消")
                }
            }
        )
    }
}

// ─── Month Navigation ─────────────────────────────────────────────────────────────

@Composable
private fun MonthNavigation(
    currentMonth: YearMonth,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevMonth) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "上一个月")
        }
        Text(
            text = "${currentMonth.year}年${currentMonth.monthValue}月",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        IconButton(onClick = onNextMonth) {
            Icon(Icons.Default.ChevronRight, contentDescription = "下一个月")
        }
    }
}

// ─── Calendar ─────────────────────────────────────────────────────────────────────

@Composable
private fun MonthCalendar(
    yearMonth: YearMonth,
    periodDays: Set<LocalDate>,
    predictedDays: Set<LocalDate>,
    ovulationDay: LocalDate?,
    onDayClick: (LocalDate) -> Unit
) {
    val daysInMonth = yearMonth.lengthOfMonth()
    // DayOfWeek.value: Mon=1 … Sun=7 → offset 0=Mon … 6=Sun (Monday-start calendar)
    val firstDayOffset = (yearMonth.atDay(1).dayOfWeek.value - 1 + 7) % 7
    val dayLabels = listOf("一", "二", "三", "四", "五", "六", "日")

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Day-of-week headers
            Row(modifier = Modifier.fillMaxWidth()) {
                dayLabels.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Day grid
            var dayNum = 1
            for (row in 0..5) {
                if (dayNum > daysInMonth) break
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0..6) {
                        if ((row == 0 && col < firstDayOffset) || dayNum > daysInMonth) {
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val date = yearMonth.atDay(dayNum)
                            DayCell(
                                day = dayNum,
                                isPeriodDay = date in periodDays,
                                isPredictedDay = date in predictedDays,
                                isOvulationDay = date == ovulationDay,
                                isToday = date == LocalDate.now(),
                                onClick = { onDayClick(date) }
                            )
                            dayNum++
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(
    day: Int,
    isPeriodDay: Boolean,
    isPredictedDay: Boolean,
    isOvulationDay: Boolean,
    isToday: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        isOvulationDay -> Color(0xFFCE93D8).copy(alpha = 0.50f)
        isPeriodDay -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        isPredictedDay -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        else -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (isToday) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.toString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isPeriodDay || isOvulationDay || isToday) FontWeight.Bold else FontWeight.Normal
        )
    }
}

// ─── Prediction Bar ───────────────────────────────────────────────────────────────

@Composable
private fun CyclePredictionBar(prediction: CyclePrediction) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "周期预测",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                PredictionItem(
                    value = prediction.nextPeriodDate?.let { LocalDate.parse(it).format(dateLabelFmt) } ?: "--",
                    label = "下次经期"
                )
                PredictionItem(
                    value = prediction.ovulationDate?.let { LocalDate.parse(it).format(dateLabelFmt) } ?: "--",
                    label = "排卵日"
                )
                PredictionItem(
                    value = prediction.phaseLabel ?: "--",
                    label = "当前阶段"
                )
                PredictionItem(
                    value = "${prediction.confidence}%",
                    label = "置信度"
                )
            }
        }
    }
}

@Composable
private fun PredictionItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─── Analysis Section ─────────────────────────────────────────────────────────────

@Composable
private fun CycleAnalysisSection(analysis: CycleAnalysis) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "周期分析",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AnalysisItem(value = "${analysis.averageCycleLength}天", label = "平均周期")
                AnalysisItem(value = "${analysis.averagePeriodLength}天", label = "经期长度")
                AnalysisItem(value = analysis.regularity, label = "规律性")
                AnalysisItem(value = "%.1f".format(analysis.standardDeviation), label = "标准差")
            }
        }
    }
}

@Composable
private fun AnalysisItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ─── Cycle Log Dialog ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CycleLogDialog(
    log: CycleLogEntity?,
    defaultDate: LocalDate?,
    userId: Long,
    onDismiss: () -> Unit,
    onSave: (CycleLogEntity) -> Unit
) {
    val initialStartDate = log?.startDate?.let { try { LocalDate.parse(it) } catch (_: Exception) { LocalDate.now() } } ?: defaultDate ?: LocalDate.now()
    val initialEndDate = log?.endDate?.let { try { LocalDate.parse(it) } catch (_: Exception) { LocalDate.now() } } ?: defaultDate ?: LocalDate.now()

    var startDate by remember { mutableStateOf(initialStartDate) }
    var endDate by remember { mutableStateOf(initialEndDate) }
    var flowLevel by remember { mutableStateOf(log?.flowLevel ?: "") }
    var symptoms by remember { mutableStateOf(log?.symptoms?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()) }
    var moods by remember { mutableStateOf(log?.mood?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()) }
    var notes by remember { mutableStateOf(log?.notes ?: "") }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val title = if (log == null) "添加经期记录" else "编辑经期记录"
    val isEndValid = !endDate.isBefore(startDate)

    // ── Date picker dialogs ──
    if (showStartPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = startDate.toMillis())
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { startDate = millisToLocalDate(it) }
                    showStartPicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text("取消") }
            }
        ) { DatePicker(state = state) }
    }

    if (showEndPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = endDate.toMillis())
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { endDate = millisToLocalDate(it) }
                    showEndPicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) { Text("取消") }
            }
        ) { DatePicker(state = state) }
    }

    // ── Dialog body ──
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(20.dp))

                // Start date
                Text("开始日期", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                ClickableDateField(
                    text = startDate.format(fullDateFmt),
                    onClick = { showStartPicker = true }
                )
                Spacer(modifier = Modifier.height(12.dp))

                // End date
                Text("结束日期", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                ClickableDateField(
                    text = endDate.format(fullDateFmt),
                    onClick = { showEndPicker = true }
                )
                if (!isEndValid) {
                    Text(
                        "结束日期不能早于开始日期",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Flow level
                Text("流量", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("少", "中", "多", "很多").forEach { level ->
                        FilterChip(
                            selected = flowLevel == level,
                            onClick = { flowLevel = if (flowLevel == level) "" else level },
                            label = { Text(level) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Symptoms
                Text("症状（可多选）", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                MultiSelectChipGroup(
                    options = listOf("腹痛", "头痛", "腹胀", "腰酸", "疲劳", "恶心", "乳房胀痛", "失眠"),
                    selected = symptoms,
                    onToggle = { s ->
                        symptoms = if (s in symptoms) symptoms - s else symptoms + s
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Moods
                Text("心情（可多选）", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                MultiSelectChipGroup(
                    options = listOf("开心", "平静", "疲惫", "烦躁", "焦虑", "悲伤"),
                    selected = moods,
                    onToggle = { m ->
                        moods = if (m in moods) moods - m else moods + m
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("备注") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            if (isEndValid) {
                                onSave(
                                    CycleLogEntity(
                                        userId = userId,
                                        id = log?.id ?: 0L,
                                        startDate = startDate.toString(),
                                        endDate = endDate.toString(),
                                        flowLevel = flowLevel.ifBlank { null },
                                        symptoms = if (symptoms.isNotEmpty()) symptoms.joinToString(",") else null,
                                        mood = if (moods.isNotEmpty()) moods.joinToString(",") else null,
                                        notes = notes.ifBlank { null }
                                    )
                                )
                            }
                        },
                        enabled = isEndValid
                    ) { Text("保存") }
                }
            }
        }
    }
}

// ─── Clickable read-only date field ───────────────────────────────────────────────

@Composable
private fun ClickableDateField(text: String, onClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                Icon(Icons.Default.DateRange, contentDescription = "选择日期")
            }
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = onClick)
        )
    }
}

// ─── Multi-select chip group ──────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiSelectChipGroup(
    options: List<String>,
    selected: List<String>,
    onToggle: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { option ->
            val isSelected = option in selected
            FilterChip(
                selected = isSelected,
                onClick = { onToggle(option) },
                label = { Text(option) },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null
            )
        }
    }
}

// ─── History List ─────────────────────────────────────────────────────────────────

@Composable
private fun CycleLogCard(
    log: CycleLogEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val startParsed = try { LocalDate.parse(log.startDate).format(dateLabelFmt) } catch (_: Exception) { log.startDate }
                val endParsed = try { LocalDate.parse(log.endDate).format(dateLabelFmt) } catch (_: Exception) { log.endDate }
                Text(
                    text = "$startParsed - $endParsed",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                if (!log.flowLevel.isNullOrBlank()) {
                    Text(
                        text = "流量: ${log.flowLevel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!log.symptoms.isNullOrBlank()) {
                    val symList = log.symptoms!!.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    Text(
                        text = "症状: ${symList.joinToString("、")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!log.mood.isNullOrBlank()) {
                    val moodList = log.mood!!.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    Text(
                        text = "心情: ${moodList.joinToString("、")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!log.notes.isNullOrBlank()) {
                    Text(
                        text = log.notes,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "编辑",
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "删除",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
