package com.wannn120.scheduleorganizer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wannn120.scheduleorganizer.ui.theme.*
import androidx.compose.ui.text.style.TextAlign
import com.wannn120.scheduleorganizer.ui.MainViewModel
import androidx.compose.runtime.collectAsState
import com.wannn120.scheduleorganizer.util.ConsistencyManager
import java.util.Calendar

@Composable
fun StatsScreen(viewModel: MainViewModel) {
    val tasks by viewModel.allTasks.collectAsState()
    val courses by viewModel.allCourses.collectAsState()
    val schedules by viewModel.allSchedules.collectAsState()
    val context = LocalContext.current
    val currentStreak = ConsistencyManager.getCurrentStreak(context)
    val completedTasksCount = tasks.count { it.isCompleted }
    val activeAlarmsCount = schedules.count { it.isActive }

    val dayNames = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val weeklyStats = List(7) { index ->
        tasks.count { task ->
            if (!task.isCompleted) return@count false
            val calendar = Calendar.getInstance().apply { timeInMillis = task.dueDate }
            val weekday = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
            weekday == index
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            HeaderSectionStats()
        }
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatSummaryCard(
                        modifier = Modifier.weight(1f),
                        icon = "⚡",
                        value = "$completedTasksCount",
                        label = "Tugas Selesai"
                    )
                    StatSummaryCard(
                        modifier = Modifier.weight(1f),
                        icon = "🔥",
                        value = "$currentStreak",
                        label = "Hari Streak"
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatSummaryCard(
                        modifier = Modifier.weight(1f),
                        icon = "⏰",
                        value = "$activeAlarmsCount",
                        label = "Alarm Aktif"
                    )
                    StatSummaryCard(
                        modifier = Modifier.weight(1f),
                        icon = "📚",
                        value = "${courses.size}",
                        label = "Mata Kuliah"
                    )
                }
            }
        }
        
        item {
            ChartCard(title = "Tugas Selesai Minggu Ini", labels = dayNames, values = weeklyStats)
        }
        
        item {
            Card(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Mata Kuliah Paling Aktif", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (courses.isEmpty()) {
                        Text(text = "Belum ada mata kuliah.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    } else {
                        courses.forEach { course ->
                            val totalTasks = tasks.count { it.courseId == course.id }
                            val completedTasks = tasks.count { it.courseId == course.id && it.isCompleted }
                            val progress = if (totalTasks > 0) completedTasks.toFloat() / totalTasks else 0f
                            
                            Column(modifier = Modifier.padding(bottom = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = course.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text(text = "$completedTasks/$totalTasks selesai", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = progress,
                                    modifier = Modifier.fillMaxWidth().height(8.dp).background(MaterialTheme.colorScheme.background, RoundedCornerShape(4.dp)),
                                    color = Color(course.color),
                                    trackColor = MaterialTheme.colorScheme.background
                                )
                            }
                        }
                    }
                }
            }
        }
        
        item {
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
fun HeaderSectionStats() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(TempoIndigo, TempoPurple)
                )
            )
            .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        Column {
            Text(
                text = "📊 Statistik",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "Pantau produktivitasmu",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
fun StatSummaryCard(modifier: Modifier, icon: String, value: String, label: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = icon, fontSize = 24.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
fun ChartCard(title: String, labels: List<String>, values: List<Int>) {
    val maxValue = values.maxOrNull()?.coerceAtLeast(1) ?: 1
    Card(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                values.forEachIndexed { index, value ->
                    val barHeight = (value.toFloat() / maxValue * 72).toInt().coerceAtLeast(8)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(barHeight.dp)
                                .background(
                                    brush = Brush.verticalGradient(listOf(TempoIndigo, TempoPurple)),
                                    shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                )
                        )
                        Text(
                            text = labels[index],
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
