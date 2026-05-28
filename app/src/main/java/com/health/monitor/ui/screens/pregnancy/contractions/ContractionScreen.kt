package com.health.monitor.ui.screens.pregnancy.contractions

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.health.monitor.HealthApp
import com.health.monitor.data.db.entity.ContractionEntity
import com.health.monitor.data.db.entity.PregnancyInfoEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Pink = Color(0xFFE91E63)
private val dateFmt = DateTimeFormatter.ofPattern("M/d HH:mm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContractionScreen(app: HealthApp, userId: Long) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var pregnancy by remember { mutableStateOf<PregnancyInfoEntity?>(null) }
    var history by remember { mutableStateOf<List<ContractionEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Timing state
    var isTiming by remember { mutableStateOf(false) }
    var contractionStartTime by remember { mutableStateOf(System.currentTimeMillis()) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    // Previous contraction for interval calculation
    var lastContraction by remember { mutableStateOf<ContractionEntity?>(null) }

    // Timer for active contraction
    LaunchedEffect(isTiming) {
        if (isTiming) {
            while (true) {
                delay(1000)
                elapsedSeconds++
            }
        }
    }

    // 5-1-1 alert state
    var showFiveOneOneAlert by remember { mutableStateOf(false) }

    LaunchedEffect(userId) {
        try {
            val p = app.pregnancyRepository.getActivePregnancy(userId)
            pregnancy = p
            if (p != null) {
                history = app.pregnancyRepository.getContractions(p.id)
                lastContraction = app.pregnancyRepository.getLatestContraction(p.id)
            }
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    // Computed display string for current contraction duration
    val durationFormatted = remember(elapsedSeconds) {
        val mins = elapsedSeconds / 60
        val secs = elapsedSeconds % 60
        "%02d:%02d".format(mins, secs)
    }

    // Auto intensity based on duration
    val autoIntensity = remember(elapsedSeconds) {
        when {
            elapsedSeconds < 30 -> "轻度"
            elapsedSeconds <= 60 -> "中度"
            else -> "强"
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("宫缩计时", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Pink)
            }
        } else if (pregnancy == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("请先开始孕期旅程", color = Color.Gray)
            }
        } else {
            val pregnancyId = pregnancy!!.id
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {
                // ─── Timer card ───
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isTiming) Color(0xFFFFF0F5)
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Duration display
                        Text(
                            durationFormatted,
                            fontSize = 56.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTiming) Pink else Color.Gray
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        if (isTiming) {
                            Text(
                                "强度：$autoIntensity",
                                fontSize = 18.sp,
                                color = Pink,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Text(
                                "等待开始",
                                fontSize = 16.sp,
                                color = Color.Gray
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Start/Stop button
                        Button(
                            onClick = {
                                if (!isTiming) {
                                    // Start timing
                                    isTiming = true
                                    contractionStartTime = System.currentTimeMillis()
                                    elapsedSeconds = 0
                                } else {
                                    // Stop timing - save contraction
                                    isTiming = false
                                    val now = System.currentTimeMillis()
                                    val durationSecs = elapsedSeconds
                                    val intervalSecs = lastContraction?.let {
                                        ((contractionStartTime - it.startTime) / 1000).toInt()
                                    }

                                    val intensity = when {
                                        durationSecs < 30 -> "轻度"
                                        durationSecs <= 60 -> "中度"
                                        else -> "强"
                                    }

                                    val contraction = ContractionEntity(
                                        pregnancyId = pregnancyId,
                                        startTime = contractionStartTime,
                                        endTime = now,
                                        durationSeconds = durationSecs,
                                        intervalSeconds = intervalSecs,
                                        intensity = intensity
                                    )

                                    scope.launch {
                                        try {
                                            app.pregnancyRepository.insertContraction(contraction)
                                            history = app.pregnancyRepository.getContractions(pregnancyId)
                                            lastContraction = app.pregnancyRepository.getLatestContraction(pregnancyId)

                                            // Check 5-1-1 alert
                                            val recentContractions = history.take(4)
                                            if (recentContractions.size >= 4) {
                                                val avgInterval = recentContractions.mapNotNull { it.intervalSeconds }.average().toInt()
                                                val allDurationsLong = recentContractions.all { (it.durationSeconds ?: 0) >= 60 }
                                                if (avgInterval in 1..300 && allDurationsLong && recentContractions.size >= 4) {
                                                    showFiveOneOneAlert = true
                                                }
                                            }
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar("保存失败：${e.message}")
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isTiming) Color(0xFFF44336) else Pink
                            )
                        ) {
                            Icon(
                                if (isTiming) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isTiming) "停止" else "开始计时",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // ─── 5-1-1 Alert ───
                if (showFiveOneOneAlert) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFFF3E0)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFFF9800),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    "注意：符合5-1-1规律",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE65100),
                                    fontSize = 14.sp
                                )
                                Text(
                                    "宫缩间隔≤5分钟，持续≥60秒，已出现4次以上。请联系医生或前往医院。",
                                    fontSize = 12.sp,
                                    color = Color(0xFFBF360C)
                                )
                            }
                            IconButton(onClick = { showFiveOneOneAlert = false }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "关闭",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ─── History ───
                Text(
                    "历史记录",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (history.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("暂无记录", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(history, key = { it.id }) { contraction ->
                            ContractionHistoryCard(
                                contraction = contraction,
                                onDelete = {
                                    scope.launch {
                                        try {
                                            app.pregnancyRepository.deleteContraction(contraction.id)
                                            history = history.filter { it.id != contraction.id }
                                        } catch (_: Exception) {}
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // 5-1-1 dialog
    if (showFiveOneOneAlert) {
        AlertDialog(
            onDismissRequest = { showFiveOneOneAlert = false },
            title = { Text("5-1-1 警示", fontWeight = FontWeight.Bold) },
            text = {
                Text("您的宫缩符合5-1-1规律：间隔≤5分钟，每次持续≥60秒。\n\n这可能是产前征兆，建议立即联系医生或前往医院。")
            },
            confirmButton = {
                Button(
                    onClick = { showFiveOneOneAlert = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
                ) {
                    Text("知道了", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun ContractionHistoryCard(
    contraction: ContractionEntity,
    onDelete: () -> Unit
) {
    val startTimeStr = try {
        java.time.Instant.ofEpochMilli(contraction.startTime)
            .atZone(java.time.ZoneId.systemDefault())
            .format(dateFmt)
    } catch (_: Exception) {
        "${contraction.startTime}"
    }

    val intensityColor = when (contraction.intensity) {
        "轻度" -> Color(0xFF4CAF50)
        "中度" -> Color(0xFFFF9800)
        "强" -> Color(0xFFF44336)
        else -> Color.Gray
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    startTimeStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "持续 ${contraction.durationSeconds ?: 0}秒",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = intensityColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            contraction.intensity ?: "",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = intensityColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                contraction.intervalSeconds?.let { interval ->
                    Text(
                        "间隔 ${interval}秒",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
