package com.health.monitor.ui.screens.metrics

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.health.monitor.HealthApp
import com.health.monitor.data.db.entity.BodyMetricEntity
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ─── Helper ───────────────────────────────────────────────────────────────────────

private fun millisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

private fun LocalDate.toMillis(): Long =
    atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

private val chartDateFmt = DateTimeFormatter.ofPattern("M/d")
private val displayDateFmt = DateTimeFormatter.ofPattern("yyyy/M/d")
private val displayTimeFmt = DateTimeFormatter.ofPattern("HH:mm")
private val timeSaveFmt = DateTimeFormatter.ofPattern("HH:mm")

// ─── Main Screen ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetricsScreen(app: HealthApp, userId: Long) {
    val scope = rememberCoroutineScope()

    val allMetrics by app.healthRepository.getAllFlow(userId).collectAsState(initial = emptyList())

    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("体重", "基础体温", "血压")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("身体指标", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTab) {
                0 -> WeightTab(records = allMetrics, userId = userId, app = app, scope = scope)
                1 -> BBTTab(records = allMetrics, userId = userId, app = app, scope = scope)
                2 -> BPTab(records = allMetrics, userId = userId, app = app, scope = scope)
            }
        }
    }
}

// ─── Range Selector ───────────────────────────────────────────────────────────────

@Composable
private fun RangeSelector(
    selected: Int,
    onSelected: (Int) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(7, 30, 90).forEach { days ->
            FilterChip(
                selected = selected == days,
                onClick = { onSelected(days) },
                label = { Text("${days}天") }
            )
        }
    }
}

// ─── Simple Line Chart (Canvas) ───────────────────────────────────────────────────

@Composable
private fun SimpleLineChart(
    dataPoints: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    gridColor: Color = MaterialTheme.colorScheme.outlineVariant
) {
    if (dataPoints.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(200.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("暂无数据", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {
        val leftPad = 52f
        val rightPad = 20f
        val topPad = 20f
        val bottomPad = 44f

        val chartW = size.width - leftPad - rightPad
        val chartH = size.height - topPad - bottomPad

        val minVal = dataPoints.min()
        val maxVal = dataPoints.max()
        val range = if (maxVal == minVal) 1f else maxVal - minVal

        val gridPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#D0D0D0")
            strokeWidth = 1f
            textSize = 22f
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#888888")
            textSize = 21f
            isAntiAlias = true
        }

        // Horizontal grid lines & Y-axis labels
        val gridLineCount = 4
        for (i in 0..gridLineCount) {
            val y = topPad + chartH * i / gridLineCount
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1f
            )
            val value = maxVal - range * i / gridLineCount
            drawContext.canvas.nativeCanvas.drawText(
                "%.1f".format(value),
                4f,
                y + 7f,
                gridPaint
            )
        }

        // Compute point positions
        val stepX = chartW / (dataPoints.size - 1).coerceAtLeast(1)
        val points = dataPoints.mapIndexed { index, value ->
            val x = leftPad + stepX * index
            val y = topPad + chartH - ((value - minVal) / range) * chartH
            Offset(x, y)
        }

        // Draw polyline
        if (points.size >= 2) {
            val path = Path().apply {
                moveTo(points[0].x, points[0].y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 3f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // Draw data dots
        points.forEach { pt ->
            drawCircle(color = Color.White, radius = 6f, center = pt)
            drawCircle(color = lineColor, radius = 4f, center = pt)
        }

        // X-axis labels (show at most ~5)
        if (labels.isNotEmpty()) {
            val labelStep = maxOf(1, labels.size / 5)
            labels.forEachIndexed { index, label ->
                if (index % labelStep == 0 || index == labels.size - 1) {
                    val x = leftPad + stepX * index
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        x,
                        size.height - 6f,
                        labelPaint.apply { textAlign = Paint.Align.CENTER }
                    )
                }
            }
        }
    }
}

// ─── Weight Tab ───────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightTab(
    records: List<BodyMetricEntity>,
    userId: Long,
    app: HealthApp,
    scope: kotlinx.coroutines.CoroutineScope
) {
    var selectedRange by remember { mutableStateOf(30) }
    var showDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<BodyMetricEntity?>(null) }

    val cutoffStr = LocalDate.now().minusDays(selectedRange.toLong()).toString()
    val filtered = records.filter { it.weightKg != null && it.metricDate >= cutoffStr }
    val sorted = filtered.sortedBy { it.metricDate }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Range
        RangeSelector(selected = selectedRange, onSelected = { selectedRange = it })
        Spacer(modifier = Modifier.height(12.dp))

        // Chart
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("体重趋势", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                SimpleLineChart(
                    dataPoints = sorted.map { it.weightKg!!.toFloat() },
                    labels = sorted.map { LocalDate.parse(it.metricDate).format(chartDateFmt) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Add button
        Button(
            onClick = { showDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("添加记录")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // History
        Text("历史记录", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Text(
                "暂无记录",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            filtered.sortedByDescending { it.metricDate }.forEach { record ->
                WeightRecordCard(
                    record = record,
                    onDelete = { deleteTarget = record }
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    // Dialog
    if (showDialog) {
        WeightRecordDialog(
            userId = userId,
            onDismiss = { showDialog = false },
            onSave = { r ->
                scope.launch {
                    app.healthRepository.insert(r)
                    showDialog = false
                }
            }
        )
    }

    // Delete confirm
    deleteTarget?.let { record ->
        DeleteConfirmDialog(
            onConfirm = {
                scope.launch {
                    app.healthRepository.deleteById(record.id)
                    deleteTarget = null
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun WeightRecordCard(record: BodyMetricEntity, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${LocalDate.parse(record.metricDate).format(displayDateFmt)} ${LocalTime.parse(record.metricTime).format(displayTimeFmt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "%.1f kg".format(record.weightKg ?: 0.0),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                if (!record.notes.isNullOrBlank()) {
                    Text(
                        text = record.notes,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// ─── BBT Tab ──────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BBTTab(
    records: List<BodyMetricEntity>,
    userId: Long,
    app: HealthApp,
    scope: kotlinx.coroutines.CoroutineScope
) {
    var selectedRange by remember { mutableStateOf(30) }
    var showDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<BodyMetricEntity?>(null) }

    val cutoffStr = LocalDate.now().minusDays(selectedRange.toLong()).toString()
    val filtered = records.filter { it.bbtCelsius != null && it.metricDate >= cutoffStr }
    val sorted = filtered.sortedBy { it.metricDate }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        RangeSelector(selected = selectedRange, onSelected = { selectedRange = it })
        Spacer(modifier = Modifier.height(12.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("基础体温趋势", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                SimpleLineChart(
                    dataPoints = sorted.map { it.bbtCelsius!!.toFloat() },
                    labels = sorted.map { LocalDate.parse(it.metricDate).format(chartDateFmt) },
                    lineColor = Color(0xFFE53935)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { showDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("添加记录")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("历史记录", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Text(
                "暂无记录",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            filtered.sortedByDescending { it.metricDate }.forEach { record ->
                BBTRecordCard(record = record, onDelete = { deleteTarget = record })
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (showDialog) {
        BBTRecordDialog(
            userId = userId,
            onDismiss = { showDialog = false },
            onSave = { r ->
                scope.launch {
                    app.healthRepository.insert(r)
                    showDialog = false
                }
            }
        )
    }

    deleteTarget?.let { record ->
        DeleteConfirmDialog(
            onConfirm = {
                scope.launch {
                    app.healthRepository.deleteById(record.id)
                    deleteTarget = null
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun BBTRecordCard(record: BodyMetricEntity, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${LocalDate.parse(record.metricDate).format(displayDateFmt)} ${LocalTime.parse(record.metricTime).format(displayTimeFmt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "%.2f °C".format(record.bbtCelsius ?: 0.0),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE53935)
                )
                if (!record.notes.isNullOrBlank()) {
                    Text(text = record.notes, style = MaterialTheme.typography.bodySmall)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// ─── Blood Pressure Tab ───────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BPTab(
    records: List<BodyMetricEntity>,
    userId: Long,
    app: HealthApp,
    scope: kotlinx.coroutines.CoroutineScope
) {
    var selectedRange by remember { mutableStateOf(30) }
    var showDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<BodyMetricEntity?>(null) }

    val cutoffStr = LocalDate.now().minusDays(selectedRange.toLong()).toString()
    val filtered = records.filter { it.systolicBp != null && it.metricDate >= cutoffStr }
    val sorted = filtered.sortedBy { it.metricDate }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        RangeSelector(selected = selectedRange, onSelected = { selectedRange = it })
        Spacer(modifier = Modifier.height(12.dp))

        // Systolic chart
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("收缩压趋势", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                SimpleLineChart(
                    dataPoints = sorted.map { it.systolicBp!!.toFloat() },
                    labels = sorted.map { LocalDate.parse(it.metricDate).format(chartDateFmt) },
                    lineColor = Color(0xFFE53935)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        // Diastolic chart
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("舒张压趋势", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                SimpleLineChart(
                    dataPoints = sorted.map { it.diastolicBp!!.toFloat() },
                    labels = sorted.map { LocalDate.parse(it.metricDate).format(chartDateFmt) },
                    lineColor = Color(0xFF42A5F5)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { showDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("添加记录")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("历史记录", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Text(
                "暂无记录",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            filtered.sortedByDescending { it.metricDate }.forEach { record ->
                BPRecordCard(record = record, onDelete = { deleteTarget = record })
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (showDialog) {
        BPRecordDialog(
            userId = userId,
            onDismiss = { showDialog = false },
            onSave = { r ->
                scope.launch {
                    app.healthRepository.insert(r)
                    showDialog = false
                }
            }
        )
    }

    deleteTarget?.let { record ->
        DeleteConfirmDialog(
            onConfirm = {
                scope.launch {
                    app.healthRepository.deleteById(record.id)
                    deleteTarget = null
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun BPRecordCard(record: BodyMetricEntity, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${LocalDate.parse(record.metricDate).format(displayDateFmt)} ${LocalTime.parse(record.metricTime).format(displayTimeFmt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${record.systolicBp}/${record.diastolicBp} mmHg",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "心率: ${record.heartRate} bpm",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!record.notes.isNullOrBlank()) {
                    Text(text = record.notes, style = MaterialTheme.typography.bodySmall)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// ─── Delete Confirmation ──────────────────────────────────────────────────────────

@Composable
private fun DeleteConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("确认删除") },
        text = { Text("确定要删除这条记录吗？此操作不可撤销。") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("删除", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

// ─── Weight Record Dialog ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightRecordDialog(
    userId: Long,
    onDismiss: () -> Unit,
    onSave: (BodyMetricEntity) -> Unit
) {
    var date by remember { mutableStateOf(LocalDate.now()) }
    var time by remember { mutableStateOf(LocalTime.now()) }
    var weightText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val weightValue = weightText.toFloatOrNull()
    val isValid = weightValue != null && weightValue in 20.0f..200.0f

    // Date picker
    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.toMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = millisToLocalDate(it) }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) { DatePicker(state = state) }
    }

    // Time picker
    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("选择时间") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    time = LocalTime.of(state.hour, state.minute)
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("取消") }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.65f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Text("添加体重记录", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(20.dp))

                // Date
                Text("日期", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                ClickableField(
                    text = date.format(displayDateFmt),
                    onClick = { showDatePicker = true },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = null) }
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Time
                Text("时间", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                ClickableField(
                    text = time.format(displayTimeFmt),
                    onClick = { showTimePicker = true },
                    icon = { Icon(Icons.Default.Schedule, contentDescription = null) }
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Weight
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("体重 (kg)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    suffix = { Text("kg") },
                    singleLine = true,
                    isError = weightText.isNotBlank() && !isValid
                )
                if (weightText.isNotBlank() && !isValid) {
                    Text(
                        "请输入20.0-200.0之间的数值",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                // Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("备注") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            weightValue?.let { w ->
                                onSave(
                                    BodyMetricEntity(
                                        userId = userId,
                                        metricDate = date.toString(),
                                        metricTime = time.format(timeSaveFmt),
                                        weightKg = w.toDouble(),
                                        notes = notes.ifBlank { null }
                                    )
                                )
                            }
                        },
                        enabled = isValid
                    ) { Text("保存") }
                }
            }
        }
    }
}

// ─── BBT Record Dialog ────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BBTRecordDialog(
    userId: Long,
    onDismiss: () -> Unit,
    onSave: (BodyMetricEntity) -> Unit
) {
    var date by remember { mutableStateOf(LocalDate.now()) }
    var time by remember { mutableStateOf(LocalTime.now()) }
    var tempText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val tempValue = tempText.toFloatOrNull()
    val isValid = tempValue != null && tempValue in 35.0f..42.0f

    // Date picker
    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.toMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = millisToLocalDate(it) }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) { DatePicker(state = state) }
    }

    // Time picker
    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("选择时间") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    time = LocalTime.of(state.hour, state.minute)
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("取消") }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.65f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Text("添加基础体温记录", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(20.dp))

                Text("日期", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                ClickableField(
                    text = date.format(displayDateFmt),
                    onClick = { showDatePicker = true },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = null) }
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("时间", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                ClickableField(
                    text = time.format(displayTimeFmt),
                    onClick = { showTimePicker = true },
                    icon = { Icon(Icons.Default.Schedule, contentDescription = null) }
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = tempText,
                    onValueChange = { tempText = it },
                    label = { Text("体温 (°C)") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    suffix = { Text("°C") },
                    singleLine = true,
                    isError = tempText.isNotBlank() && !isValid
                )
                if (tempText.isNotBlank() && !isValid) {
                    Text(
                        "请输入35.0-42.0之间的数值",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("备注") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            tempValue?.let { t ->
                                onSave(
                                    BodyMetricEntity(
                                        userId = userId,
                                        metricDate = date.toString(),
                                        metricTime = time.format(timeSaveFmt),
                                        bbtCelsius = t.toDouble(),
                                        notes = notes.ifBlank { null }
                                    )
                                )
                            }
                        },
                        enabled = isValid
                    ) { Text("保存") }
                }
            }
        }
    }
}

// ─── Blood Pressure Record Dialog ─────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BPRecordDialog(
    userId: Long,
    onDismiss: () -> Unit,
    onSave: (BodyMetricEntity) -> Unit
) {
    var date by remember { mutableStateOf(LocalDate.now()) }
    var time by remember { mutableStateOf(LocalTime.now()) }
    var systolicText by remember { mutableStateOf("") }
    var diastolicText by remember { mutableStateOf("") }
    var heartRateText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val systolic = systolicText.toIntOrNull()
    val diastolic = diastolicText.toIntOrNull()
    val heartRate = heartRateText.toIntOrNull()
    val isValid = systolic != null && systolic in 60..250 &&
            diastolic != null && diastolic in 30..150 &&
            heartRate != null && heartRate in 30..220

    // Date picker
    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.toMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = millisToLocalDate(it) }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) { DatePicker(state = state) }
    }

    // Time picker
    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("选择时间") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    time = LocalTime.of(state.hour, state.minute)
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("取消") }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.80f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Text("添加血压记录", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(20.dp))

                Text("日期", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                ClickableField(
                    text = date.format(displayDateFmt),
                    onClick = { showDatePicker = true },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = null) }
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("时间", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                ClickableField(
                    text = time.format(displayTimeFmt),
                    onClick = { showTimePicker = true },
                    icon = { Icon(Icons.Default.Schedule, contentDescription = null) }
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Systolic & Diastolic side by side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = systolicText,
                        onValueChange = { systolicText = it },
                        label = { Text("收缩压") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        suffix = { Text("mmHg") },
                        singleLine = true,
                        isError = systolicText.isNotBlank() && (systolic == null || systolic !in 60..250)
                    )
                    OutlinedTextField(
                        value = diastolicText,
                        onValueChange = { diastolicText = it },
                        label = { Text("舒张压") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        suffix = { Text("mmHg") },
                        singleLine = true,
                        isError = diastolicText.isNotBlank() && (diastolic == null || diastolic !in 30..150)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = heartRateText,
                    onValueChange = { heartRateText = it },
                    label = { Text("心率") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    suffix = { Text("bpm") },
                    singleLine = true,
                    isError = heartRateText.isNotBlank() && (heartRate == null || heartRate !in 30..220)
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("备注") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            systolic?.let { s ->
                                diastolic?.let { d ->
                                    heartRate?.let { hr ->
                                        onSave(
                                            BodyMetricEntity(
                                                userId = userId,
                                                metricDate = date.toString(),
                                                metricTime = time.format(timeSaveFmt),
                                                systolicBp = s,
                                                diastolicBp = d,
                                                heartRate = hr,
                                                notes = notes.ifBlank { null }
                                            )
                                        )
                                    }
                                }
                            }
                        },
                        enabled = isValid
                    ) { Text("保存") }
                }
            }
        }
    }
}

// ─── Clickable read-only field ────────────────────────────────────────────────────

@Composable
private fun ClickableField(
    text: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = icon
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = onClick)
        )
    }
}
