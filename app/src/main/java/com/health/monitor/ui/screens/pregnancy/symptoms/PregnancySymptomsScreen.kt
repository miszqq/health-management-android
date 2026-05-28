package com.health.monitor.ui.screens.pregnancy.symptoms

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
import com.health.monitor.data.db.entity.PregnancyInfoEntity
import com.health.monitor.data.db.entity.PregnancySymptomEntity
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Pink = Color(0xFFE91E63)
private val dateFmt = DateTimeFormatter.ofPattern("M月d日")

private val symptomList = listOf(
    "恶心呕吐" to "🤢",
    "疲劳" to "😴",
    "头晕" to "😵",
    "水肿" to "🦶",
    "腰背痛" to "🔙",
    "胃灼热" to "🔥",
    "便秘" to "💩",
    "失眠" to "🌙"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PregnancySymptomsScreen(app: HealthApp, userId: Long) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var pregnancy by remember { mutableStateOf<PregnancyInfoEntity?>(null) }
    var currentPregnancyId by remember { mutableStateOf(-1L) }
    var symptomHistory by remember { mutableStateOf<List<PregnancySymptomEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Log new symptom state
    var showLogDialog by remember { mutableStateOf(false) }
    var selectedSymptom by remember { mutableStateOf("") }
    var selectedSeverity by remember { mutableIntStateOf(1) }

    LaunchedEffect(userId) {
        try {
            val p = app.pregnancyRepository.getActivePregnancy(userId)
            pregnancy = p
            if (p != null) {
                currentPregnancyId = p.id
                symptomHistory = app.pregnancyRepository.getSymptoms(p.id)
            }
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    // Compute statistics
    val stats = remember(symptomHistory) {
        symptomHistory
            .groupBy { it.symptomType }
            .map { (type, entries) ->
                Triple(
                    type,
                    entries.size,
                    entries.map { it.severity }.average().let { avg ->
                        if (avg.isNaN()) 0.0 else avg
                    }
                )
            }
            .sortedByDescending { it.second }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("孕期症状记录", fontWeight = FontWeight.Bold) },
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ─── Symptom Grid ───
                item {
                    Text(
                        "记录症状",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    // Grid of 8 symptoms
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        symptomList.chunked(4).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { (name, emoji) ->
                                    SymptomGridItem(
                                        name = name,
                                        emoji = emoji,
                                        onClick = {
                                            selectedSymptom = name
                                            selectedSeverity = 1
                                            showLogDialog = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                // Fill empty slots if row is incomplete
                                repeat(4 - row.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // ─── Statistics ───
                if (stats.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "症状统计",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                stats.forEach { (type, count, avgSev) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(type, modifier = Modifier.weight(1f), fontSize = 14.sp)
                                        Text(
                                            "${count}次",
                                            fontSize = 13.sp,
                                            color = Pink,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "平均${"%.1f".format(avgSev)}级",
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }
                                    if (type != stats.last().first) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ─── History ───
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "历史记录",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (symptomHistory.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("暂无记录", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(symptomHistory.sortedByDescending { it.createdAt }, key = { it.id }) { symptom ->
                        SymptomHistoryCard(
                            symptom = symptom,
                            onDelete = {
                                scope.launch {
                                    try {
                                        app.pregnancyRepository.deleteSymptom(symptom.id)
                                        symptomHistory = symptomHistory.filter { it.id != symptom.id }
                                    } catch (_: Exception) {}
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // ─── Log Symptom Dialog ───
    if (showLogDialog) {
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = {
                Text("记录症状", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        selectedSymptom,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Text("严重程度（1-5）", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { level ->
                            IconButton(onClick = { selectedSeverity = level }) {
                                Icon(
                                    if (level <= selectedSeverity) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "$level 级",
                                    tint = if (level <= selectedSeverity) Color(0xFFFFC107) else Color.Gray,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "${selectedSeverity} 级",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = Color.Gray
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                val symptom = PregnancySymptomEntity(
                                    pregnancyId = currentPregnancyId,
                                    symptomDate = LocalDate.now().toString(),
                                    symptomType = selectedSymptom,
                                    severity = selectedSeverity
                                )
                                app.pregnancyRepository.insertSymptom(symptom)
                                symptomHistory = app.pregnancyRepository.getSymptoms(currentPregnancyId)
                                showLogDialog = false
                                snackbarHostState.showSnackbar("记录成功")
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("记录失败：${e.message}")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Pink)
                ) {
                    Text("确认记录")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun SymptomGridItem(
    name: String,
    emoji: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 28.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(name, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SymptomHistoryCard(
    symptom: PregnancySymptomEntity,
    onDelete: () -> Unit
) {
    val dateStr = try {
        LocalDate.parse(symptom.symptomDate).format(dateFmt)
    } catch (_: Exception) {
        symptom.symptomDate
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
                    dateStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    symptom.symptomType,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Row {
                    repeat(5) { i ->
                        Icon(
                            if (i < symptom.severity) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = if (i < symptom.severity) Color(0xFFFFC107) else Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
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
