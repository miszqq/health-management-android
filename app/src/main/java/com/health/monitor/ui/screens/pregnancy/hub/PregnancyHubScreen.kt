package com.health.monitor.ui.screens.pregnancy.hub

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.health.monitor.HealthApp
import com.health.monitor.data.db.entity.PregnancyInfoEntity
import com.health.monitor.ui.navigation.NavRoutes
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val Pink = Color(0xFFE91E63)
private val PinkLight = Color(0xFFFFF0F5)
private val PinkDark = Color(0xFFD4468A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PregnancyHubScreen(app: HealthApp, userId: Long, navController: NavController) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activePregnancy by remember { mutableStateOf<PregnancyInfoEntity?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var currentWeek by remember { mutableIntStateOf(0) }
    var trimester by remember { mutableIntStateOf(1) }

    LaunchedEffect(userId) {
        try {
            val pregnancy = app.pregnancyRepository.getActivePregnancy(userId)
            activePregnancy = pregnancy
            if (pregnancy != null) {
                currentWeek = app.pregnancyRepository.getCurrentWeek(pregnancy.lmpDate)
                trimester = app.pregnancyRepository.getTrimester(currentWeek)
            }
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("孕期管理", fontWeight = FontWeight.Bold) },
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
        } else if (activePregnancy == null) {
            // No active pregnancy - show start card
            NoPregnancyContent(
                modifier = Modifier.padding(padding),
                onStart = { navController.navigate(NavRoutes.PREGNANCY_START) }
            )
        } else {
            // Active pregnancy hub
            val pregnancy = activePregnancy!!
            var showDeleteConfirm by remember { mutableStateOf(false) }

            ActivePregnancyContent(
                pregnancy = pregnancy,
                currentWeek = currentWeek,
                trimester = trimester,
                userId = userId,
                app = app,
                navController = navController,
                onDelete = { showDeleteConfirm = true },
                modifier = Modifier.padding(padding)
            )

            if (showDeleteConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text("确认删除") },
                    text = { Text("删除孕期档案后，所有相关的胎动记录、宫缩记录、产检预约和症状记录都将被永久删除。此操作不可撤销。") },
                    confirmButton = {
                        Button(
                            onClick = {
                                showDeleteConfirm = false
                                scope.launch {
                                    try {
                                        app.pregnancyRepository.deletePregnancy(pregnancy.id)
                                        activePregnancy = null
                                        snackbarHostState.showSnackbar("孕期档案已删除")
                                    } catch (e: Exception) {
                                        snackbarHostState.showSnackbar("删除失败: ${e.message}")
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) { Text("确认删除") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("取消")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun NoPregnancyContent(
    modifier: Modifier = Modifier,
    onStart: () -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = PinkLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = Pink
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "欢迎来到孕期助手",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Pink,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "记录孕期的每一个美好时刻",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = onStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Pink)
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("开始孕期旅程", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ActivePregnancyContent(
    pregnancy: PregnancyInfoEntity,
    currentWeek: Int,
    trimester: Int,
    userId: Long,
    app: HealthApp,
    navController: NavController,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trimesterLabel = when (trimester) {
        1 -> "孕早期"
        2 -> "孕中期"
        else -> "孕晚期"
    }
    val progressFraction = (currentWeek / 40f).coerceIn(0f, 1f)
    val dateFmt = remember { DateTimeFormatter.ofPattern("yyyy年M月d日") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ─── Current Week & Due Date Card ───
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PinkLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Week display
                Text("当前孕期", style = MaterialTheme.typography.titleMedium, color = Color.Gray)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "$currentWeek",
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        color = Pink
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "周",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = Pink,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                // Trimester badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Pink.copy(alpha = 0.15f)
                ) {
                    Text(
                        trimesterLabel,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        color = Pink,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Progress bar 0-40
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = Pink,
                    trackColor = Pink.copy(alpha = 0.15f),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("第1周", fontSize = 11.sp, color = Color.Gray)
                    Text("第40周", fontSize = 11.sp, color = Color.Gray)
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Due date
                val dueDateStr = try {
                    LocalDate.parse(pregnancy.dueDate).format(dateFmt)
                } catch (_: Exception) {
                    pregnancy.dueDate
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = Pink,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "预产期：$dueDateStr",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray
                    )
                }
            }
        }

        // ─── Baby Milestone Card ───
        BabyMilestoneCard(app = app, week = currentWeek)

        // ─── Nutrition Advice Card ───
        NutritionAdviceCard(app = app, trimester = trimester)

        // ─── Weight Gain Chart ───
        WeightGainChart(app = app, userId = userId)

        // ─── Quick Link Cards ───
        Text(
            "快捷功能",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        QuickLinkGrid(navController = navController)

        Spacer(modifier = Modifier.height(16.dp))

        // ─── Delete Button ───
        OutlinedButton(
            onClick = onDelete,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            )
        ) {
            Icon(
                Icons.Default.Delete,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("删除孕期档案")
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun BabyMilestoneCard(app: HealthApp, week: Int) {
    var milestone by remember { mutableStateOf<Map<String, String>?>(null) }
    LaunchedEffect(week) {
        try {
            milestone = app.pregnancyRepository.getBabyMilestone(week)
        } catch (_: Exception) {}
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.BabyChangingStation,
                    contentDescription = null,
                    tint = Pink,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "宝宝发育",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            if (milestone != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    MilestoneItem(
                        label = "相当于",
                        value = milestone!!["fruit"] ?: ""
                    )
                    MilestoneItem(
                        label = "身长",
                        value = milestone!!["length"] ?: ""
                    )
                    MilestoneItem(
                        label = "体重",
                        value = milestone!!["weight"] ?: ""
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "发育情况：${milestone!!["development"] ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "妈妈状态：${milestone!!["mother"] ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "暂无数据",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun MilestoneItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Pink)
        Text(label, fontSize = 11.sp, color = Color.Gray)
    }
}

@Composable
private fun NutritionAdviceCard(app: HealthApp, trimester: Int) {
    var adviceList by remember { mutableStateOf<List<Map<String, String>>>(emptyList()) }
    LaunchedEffect(trimester) {
        try {
            adviceList = app.pregnancyRepository.getNutritionAdvice(trimester)
        } catch (_: Exception) {}
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "营养建议",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            if (adviceList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                adviceList.forEach { advice ->
                    NutrientRow(
                        name = advice["nutrient"] ?: "",
                        dosage = advice["dosage"] ?: "",
                        sources = advice["sources"] ?: ""
                    )
                    if (advice != adviceList.last()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "暂无数据",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun NutrientRow(name: String, dosage: String, sources: String) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(dosage, fontSize = 13.sp, color = Pink)
        }
        Text(
            "来源：$sources",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun WeightGainChart(app: HealthApp, userId: Long) {
    var weightPoints by remember { mutableStateOf<List<Pair<String, Double>>>(emptyList()) }
    LaunchedEffect(userId) {
        try {
            val chartData = app.healthRepository.getWeightChart(userId, 90)
            weightPoints = chartData.map { it.date to it.value }
        } catch (_: Exception) {}
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.ShowChart,
                    contentDescription = null,
                    tint = Pink,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "体重增长趋势",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (weightPoints.size < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("暂无足够的体重数据", color = Color.Gray, fontSize = 13.sp)
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                ) {
                    val leftPad = 36f
                    val rightPad = 16f
                    val topPad = 12f
                    val bottomPad = 24f
                    val chartW = size.width - leftPad - rightPad
                    val chartH = size.height - topPad - bottomPad

                    val values = weightPoints.map { it.second }
                    val minVal = values.min()
                    val maxVal = values.max()
                    val range = (maxVal - minVal).coerceAtLeast(1.0)

                    // Grid lines
                    val gridPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#E8E8E8")
                        strokeWidth = 1f
                    }
                    val labelPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#999999")
                        textSize = 22f
                        textAlign = android.graphics.Paint.Align.RIGHT
                    }
                    for (i in 0..3) {
                        val y = topPad + chartH * i / 3
                        drawLine(
                            color = Color(0xFFE8E8E8),
                            start = Offset(leftPad, y),
                            end = Offset(size.width - rightPad, y),
                            strokeWidth = 1f
                        )
                        val v = maxVal - range * i / 3
                        drawContext.canvas.nativeCanvas.drawText(
                            "%.1f".format(v),
                            leftPad - 8f,
                            y + 8f,
                            labelPaint
                        )
                    }

                    // Data line
                    val stepX = chartW / (weightPoints.size - 1).coerceAtLeast(1)
                    val pts = weightPoints.mapIndexed { index, pair ->
                        val x = leftPad + stepX * index
                        val y = (topPad + chartH - ((pair.second - minVal) / range * chartH)).toFloat()
                        Offset(x, y)
                    }

                    val linePath = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                    }
                    drawPath(linePath, Pink, style = Stroke(width = 2.5f, cap = StrokeCap.Round))

                    // Points
                    pts.forEach { pt ->
                        drawCircle(Color.White, 5f, pt)
                        drawCircle(Pink, 3.5f, pt)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickLinkGrid(navController: NavController) {
    val links = listOf(
        QuickLink("胎动计数", Icons.Default.DirectionsRun, NavRoutes.KICKS),
        QuickLink("宫缩计时", Icons.Default.Timer, NavRoutes.CONTRACTIONS),
        QuickLink("孕期症状", Icons.Default.Healing, NavRoutes.PREGNANCY_SYMPTOMS),
        QuickLink("产检预约", Icons.Default.EventNote, NavRoutes.APPOINTMENTS)
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        links.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { link ->
                    QuickLinkCard(
                        label = link.label,
                        icon = link.icon,
                        onClick = { navController.navigate(link.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private data class QuickLink(val label: String, val icon: ImageVector, val route: String)

@Composable
private fun QuickLinkCard(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = Pink,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                label,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
