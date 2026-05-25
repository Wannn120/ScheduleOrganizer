package com.example.scheduleorganizer.ui.screen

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
import com.example.scheduleorganizer.ui.MainViewModel
import com.example.scheduleorganizer.util.ConsistencyManager
import java.util.Calendar

@Composable
fun StatsScreen(viewModel: MainViewModel) {
    val tasks by viewModel.allTasks.collectAsState()
    val courses by viewModel.allCourses.collectAsState()
    val context = LocalContext.current
    val currentStreak = ConsistencyManager.getCurrentStreak(context)
    val bestStreak = ConsistencyManager.getBestStreak(context)
    val completedTasksCount = tasks.count { it.isCompleted }

    val dayNames = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val weeklyStats = List(7) { index ->
        tasks.count { task ->
            val calendar = Calendar.getInstance().apply { timeInMillis = task.dueDate }
            val weekday = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
            weekday == index
        }
    }

    val categories = listOf("Personal") + courses.map { it.name }
    val categoryStats = categories.map { cat ->
        tasks.count { task ->
            val course = courses.find { it.id == task.courseId }
            (cat == "Personal" && task.courseId == null) || (course?.name == cat)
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
            Row(modifier = Modifier.padding(16.dp)) {
                StatSummaryCard(
                    modifier = Modifier.weight(1f),
                    icon = "🔥",
                    value = "$currentStreak",
                    label = "Konsisten"
                )
                Spacer(modifier = Modifier.width(16.dp))
                StatSummaryCard(
                    modifier = Modifier.weight(1f),
                    icon = "✅",
                    value = "$completedTasksCount",
                    label = "Tugas Selesai"
                )
            }
        }
        if (tasks.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(text = "Belum ada statistik. Tambahkan tugas atau jadwal untuk melihat progres.", color = Color.Gray)
                }
            }
        } else {
            item {
                ChartCard(title = "Tugas per Minggu", labels = dayNames, values = weeklyStats)
            }
            item {
                val displayCats = categories.map { it.take(3) }
                ChartCard(title = "Kategori Aktivitas", labels = displayCats, values = categoryStats)
            }
            item {
                Card(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Rekor konsistensi terbaik: $bestStreak hari", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderSectionStats() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                )
            )
            .padding(24.dp)
    ) {
        Column {
            Text(
                text = "Statistik",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Lihat progres kamu",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun StatSummaryCard(modifier: Modifier, icon: String, value: String, label: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = icon, fontSize = 24.sp)
            Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(text = label, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.Bottom
            ) {
                values.forEach { value ->
                    val barHeight = (value.toFloat() / maxValue * 100).toInt().coerceAtLeast(5)
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(barHeight.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                labels.forEach { label ->
                    Text(
                        text = label, 
                        fontSize = 10.sp, 
                        modifier = Modifier.width(32.dp), 
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
