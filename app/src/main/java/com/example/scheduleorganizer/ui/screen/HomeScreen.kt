package com.example.scheduleorganizer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.scheduleorganizer.data.entity.Schedule
import com.example.scheduleorganizer.data.entity.UserProfile
import com.example.scheduleorganizer.ui.MainViewModel
import com.example.scheduleorganizer.ui.component.EditScheduleDialog
import com.example.scheduleorganizer.util.AlarmScheduler
import com.example.scheduleorganizer.util.ConsistencyManager
import com.example.scheduleorganizer.util.DailyNotesManager

@Composable
fun HomeScreen(viewModel: MainViewModel, onOpenNotes: () -> Unit) {
    val userProfile by viewModel.userProfile.collectAsState()
    val schedules by viewModel.allSchedules.collectAsState()
    val courses by viewModel.allCourses.collectAsState()
    val selectedCourseId by viewModel.selectedCourseId
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var editingSchedule by remember { mutableStateOf<Schedule?>(null) }
    val removingMap = remember { mutableStateMapOf<Long, Boolean>() }
    var confirmDeleteSchedule by remember { mutableStateOf<Schedule?>(null) }
    var consistency by remember { mutableStateOf(ConsistencyManager.getCurrentStreak(context)) }

    editingSchedule?.let { schedule ->
        EditScheduleDialog(viewModel = viewModel, schedule = schedule, onDismiss = { editingSchedule = null }, snackbarHostState = snackbarHostState)
    }

    val filteredSchedules = if (selectedCourseId == null) {
        schedules
    } else {
        val courseName = courses.find { it.id == selectedCourseId }?.name
        schedules.filter { it.category == courseName }
    }
    var showFocusDurationDialog by remember { mutableStateOf(false) }
    var focusDurationInput by remember { mutableStateOf(viewModel.focusDuration.value.toString()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            HeaderSection(userProfile)
        }
        item {
            DailyNotesPreview(
                note = DailyNotesManager.getDailyNote(LocalContext.current),
                onOpenNotes = onOpenNotes
            )
        }
        item {
            ConsistencySection(ConsistencyManager.getCurrentStreak(LocalContext.current))
        }
        item {
            FocusSessionSection(
                time = viewModel.focusTimeRemaining.value,
                durationMinutes = viewModel.focusDuration.value,
                isRunning = viewModel.isFocusRunning.value,
                onToggle = { viewModel.startFocusSession() },
                onReset = { viewModel.resetFocusSession() },
                onAdjustDuration = { showFocusDurationDialog = true }
            )
        }
        item {
            MataKuliahSection(
                courses = courses,
                selectedCourseId = selectedCourseId,
                onCourseSelected = { viewModel.selectedCourseId.value = it }
            )
        }
        item {
            Text(
                text = "⏰ Aktivitas Harian",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.Bold
            )
        }
        items(filteredSchedules) { schedule ->
                val isVisible = removingMap[schedule.id] != true
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { it / 4 }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it / 4 })
                ) {
                    ScheduleItem(
                        schedule = schedule,
                        onDelete = { confirmDeleteSchedule = schedule },
                        onEdit = { editingSchedule = schedule },
                        onToggleActive = { enabled ->
                            if (enabled) {
                                AlarmScheduler.scheduleScheduleReminders(context, schedule.copy(isActive = enabled))
                            } else {
                                AlarmScheduler.cancelScheduleReminders(context, schedule.id)
                            }
                            viewModel.updateSchedule(schedule.copy(isActive = enabled))
                        },
                        onAdhere = {
                            ConsistencyManager.markActivity(context)
                            consistency = ConsistencyManager.getCurrentStreak(context)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Jadwal '${schedule.title}' ditandai dipatuhi. Konsistensi: $consistency hari")
                            }
                        }
                    )
                }
        }
        item {
            // Larger spacer to fully clear the FAB
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
    // Snackbar host placed outside LazyColumn so it appears above content
    Box(modifier = Modifier.fillMaxSize()) {
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }

    if (showFocusDurationDialog) {
        AlertDialog(
            onDismissRequest = { showFocusDurationDialog = false },
            title = { Text("Durasi Fokus") },
            text = {
                Column {
                    Text("Atur durasi fokus dalam menit (1-120):")
                    Spacer(modifier = Modifier.height(12.dp))
                    TextField(
                        value = focusDurationInput,
                        onValueChange = { focusDurationInput = it.filter { char -> char.isDigit() } },
                        label = { Text("Menit") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val duration = focusDurationInput.toIntOrNull()?.coerceIn(1, 120) ?: viewModel.focusDuration.value
                    viewModel.setFocusDuration(duration)
                    focusDurationInput = duration.toString()
                    showFocusDurationDialog = false
                }) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFocusDurationDialog = false }) { Text("Kembali") }
            }
        )
    }

    confirmDeleteSchedule?.let { schedule ->
        AlertDialog(
            onDismissRequest = { confirmDeleteSchedule = null },
            title = { Text("Konfirmasi Hapus") },
            text = { Text("Hapus jadwal '${schedule.title}'?") },
            confirmButton = {
                Button(onClick = {
                    confirmDeleteSchedule = null
                    coroutineScope.launch {
                        removingMap[schedule.id] = true
                        kotlinx.coroutines.delay(300)
                        AlarmScheduler.cancelScheduleReminders(context, schedule.id)
                        viewModel.deleteSchedule(schedule)
                        val result = snackbarHostState.showSnackbar("Jadwal '${schedule.title}' dihapus", actionLabel = "Urungkan")
                        if (result == SnackbarResult.ActionPerformed) {
                            val newId = viewModel.insertSchedule(schedule.title, schedule.category, schedule.time, schedule.days)
                            val restored = schedule.copy(id = newId)
                            AlarmScheduler.scheduleScheduleReminders(context, restored)
                        }
                        removingMap.remove(schedule.id)
                    }
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSchedule = null }) { Text("Kembali") }
            }
        )
    }
}

@Composable
fun HeaderSection(profile: UserProfile?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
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
                text = "Schedule Organizer",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Manajemen waktu yang efisien",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Selamat Siang, ${profile?.name ?: "User"} 👋",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DailyNotesPreview(note: String, onOpenNotes: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .clickable { onOpenNotes() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "📝 Catatan Harian", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (note.isBlank()) "Tulis catatan harianmu di halaman Notes." else note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Ketuk untuk membuka Notes", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun ConsistencySection(count: Int) {
    Card(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "🔥", fontSize = 24.sp)
                Text(text = "$count", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(text = "Konsisten", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "\"Mulai sekarang, bukan nanti.\"",
                modifier = Modifier.weight(2f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FocusSessionSection(time: Int, durationMinutes: Int, isRunning: Boolean, onToggle: () -> Unit, onReset: () -> Unit, onAdjustDuration: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.5f)) {
                val minutes = time / 60
                val seconds = time % 60
                Text(
                    text = String.format("%02d:%02d", minutes, seconds),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
                Text(text = "Fokus Session", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
            ) {
                Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onReset,
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(onClick = onAdjustDuration) {
                Text("Durasi: ${durationMinutes}m")
            }
        }
    }
}

@Composable
fun MataKuliahSection(courses: List<com.example.scheduleorganizer.data.entity.Course>, selectedCourseId: Long?, onCourseSelected: (Long?) -> Unit) {
    Column {
        Text(
            text = "📚 Mata Kuliah",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(16.dp),
            fontWeight = FontWeight.Bold
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCourseId == null,
                    onClick = { onCourseSelected(null) },
                    label = { Text("Semua") },
                    shape = RoundedCornerShape(20.dp)
                )
            }
            items(courses) { course ->
                FilterChip(
                    selected = selectedCourseId == course.id,
                    onClick = { onCourseSelected(course.id) },
                    label = { Text(course.name) },
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }
    }
}

@Composable
fun ScheduleItem(schedule: Schedule, onDelete: () -> Unit, onEdit: () -> Unit, onToggleActive: (Boolean) -> Unit, onAdhere: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.width(100.dp)) {
                    Text(
                        text = "${schedule.time} WIB",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = schedule.title,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "🏫 ${schedule.category}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(horizontalAlignment = Alignment.End) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Jadwal")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus Jadwal", tint = Color.Red.copy(alpha = 0.5f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatScheduleDays(schedule.days),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Clip
                )
                Spacer(modifier = Modifier.weight(1f))
                Switch(
                    checked = schedule.isActive,
                    onCheckedChange = onToggleActive
                )
                IconButton(onClick = onAdhere) {
                    Icon(Icons.Default.Check, contentDescription = "Tandai Dipatuhi", tint = Color.Green)
                }
            }
        }
    }
}

private fun formatScheduleDays(days: String): String {
    if (days.isBlank()) return "Setiap hari"
    val dayLabels = mapOf(
        "1" to "Sen",
        "2" to "Sel",
        "3" to "Rab",
        "4" to "Kam",
        "5" to "Jum",
        "6" to "Sab",
        "7" to "Min"
    )
    return days.split(",")
        .mapNotNull { dayLabels[it.trim()] }
        .joinToString(" ")
        .ifBlank { "Setiap hari" }
}
