package com.health.monitor.ui.screens.pregnancy.kicks

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import com.health.monitor.data.db.entity.KickCountEntity
import com.health.monitor.data.db.entity.PregnancyInfoEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val Pink = Color(0xFFE91E63)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KickCountScreen(app: HealthApp, userId: Long) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var pregnancy by remember { mutableStateOf<PregnancyInfoEntity?>(null) }
    var pastSessions by remember { mutableStateOf<List<KickCountEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Session state
    var isSessionActive by remember { mutableStateOf(false) }
    var sessionKickCount by remember { mutableIntStateOf(0) }
    var sessionStartTime by remember { mutableStateOf(LocalTime.now()) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    // Load pregnancy and past sessions
    LaunchedEffect(userId) {
        try {
            val p = app.pregnancyRepository.getActivePregnancy(userId)
            pregnancy = p
            if (p != null) {
                pastSessions = app.pregnancyRepository.getKicks(p.id)
            }
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    // Timer for active session
    LaunchedEffect(isSessionActive) {
        if (isSessionActive) {
            while (true) {
                delay(1000)
                elapsedSeconds++
            }
        }
    }

    // Format elapsed time
    val elapsedFormatted = remember(elapsedSeconds) {
        val mins = elapsedSeconds / 60
        val secs = elapsedSeconds % 60
        "%02d:%02d".format(mins, secs)
    }

    // Duration in minutes for display
    val durationMinutes = remember(elapsedSeconds) { if (elapsedSeconds >= 60) elapsedSeconds / 60 else 0 }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("胎动计数", fontWeight = FontWeight.Bold) },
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
                // ─── Session area ───
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSessionActive) Pink.copy(alpha = 0.08f)
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Start/Stop toggle button
                        Button(
                            onClick = {
                                if (!isSessionActive) {
                                    // Start session
                                    isSessionActive = true
                                    sessionKickCount = 0
                                    sessionStartTime = LocalTime.now()
                                    elapsedSeconds = 0
                                } else {
                                    // Stop session - save
                                    isSessionActive = false
                                    val now = LocalDate.now()
                                    val kick = KickCountEntity(
                                        pregnancyId = pregnancyId,
                                        countDate = now.toString(),
                                        startTime = sessionStartTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                                        endTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                                        kickCount = sessionKickCount,
                                        durationMinutes = durationMinutes.coerceAtLeast(1)
                                    )
                                    scope.launch {
                                        try {
                                            app.pregnancyRepository.insertKick(kick)
                                            pastSessions = app.pregnancyRepository.getKicks(pregnancyId)
                                            snackbarHostState.showSnackbar("记录已保存")
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar("保存失败：${e.message}")
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.size(120.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSessionActive) Color(0xFFF44336) else Pink
                            )
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    if (isSessionActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    if (isSessionActive) "停止记录" else "开始记录",
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Session mode: big number display
                        if (isSessionActive) {
                            // Timer
                            Text(
                                elapsedFormatted,
                                fontSize = 16.sp,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            // Kick count big number
                            Text(
                                "$sessionKickCount",
                                fontSize = 72.sp,
                                fontWeight = FontWeight.Bold,
                                color = Pink
                            )
                            Text(
                                "次胎动",
                                fontSize = 18.sp,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(20.dp))

                            // +1 button
                            Button(
                                onClick = { sessionKickCount++ },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Pink)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("+1", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Session result feedback
                        if (!isSessionActive && sessionKickCount > 0) {
                            val feedbackText = if (sessionKickCount >= 10) {
                                "胎动正常，请继续保持"
                            } else {
                                "胎动较少，建议持续观察"
                            }
                            val feedbackColor = if (sessionKickCount >= 10) Color(0xFF4CAF50) else Color(0xFFFF9800)
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = feedbackColor.copy(alpha = 0.1f)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (sessionKickCount >= 10) Icons.Default.CheckCircle else Icons.Default.Info,
                                        contentDescription = null,
                                        tint = feedbackColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        feedbackText,
                                        color = feedbackColor,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ─── Past sessions list ───
                Text(
                    "历史记录",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (pastSessions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "暂无记录",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pastSessions, key = { it.id }) { session ->
                            KickSessionCard(
                                session = session,
                                onDelete = {
                                    scope.launch {
                                        try {
                                            app.pregnancyRepository.deleteKick(session.id)
                                            pastSessions = pastSessions.filter { it.id != session.id }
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
}

@Composable
private fun KickSessionCard(
    session: KickCountEntity,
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
                Text(
                    "${session.countDate} ${session.startTime}-${session.endTime ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${session.kickCount} 次胎动",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                session.durationMinutes?.let { mins ->
                    Text(
                        "持续 ${mins} 分钟",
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
