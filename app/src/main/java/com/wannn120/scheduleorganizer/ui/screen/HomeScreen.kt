package com.wannn120.scheduleorganizer.ui.screen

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import com.wannn120.scheduleorganizer.ui.theme.TempoViolet
import com.wannn120.scheduleorganizer.ui.theme.TempoGreen
import com.wannn120.scheduleorganizer.ui.theme.TempoPink
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wannn120.scheduleorganizer.data.entity.Schedule
import com.wannn120.scheduleorganizer.data.entity.UserProfile
import com.wannn120.scheduleorganizer.ui.MainViewModel
import com.wannn120.scheduleorganizer.ui.component.EditScheduleDialog
import com.wannn120.scheduleorganizer.ui.theme.GreenPriorityBg
import com.wannn120.scheduleorganizer.ui.theme.RedPriorityBg
import com.wannn120.scheduleorganizer.ui.theme.TempoAmber
import com.wannn120.scheduleorganizer.ui.theme.TempoIndigo
import com.wannn120.scheduleorganizer.ui.theme.TempoPurple
import com.wannn120.scheduleorganizer.ui.theme.TempoRed
import com.wannn120.scheduleorganizer.util.AlarmScheduler
import com.wannn120.scheduleorganizer.util.ConsistencyManager
import com.wannn120.scheduleorganizer.util.DailyNotesManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val dateStr = SimpleDateFormat("EEEE, d MMM", Locale("id")).format(Date())
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour in 4..10 -> "Selamat Pagi"
        hour in 11..14 -> "Selamat Siang"
        hour in 15..17 -> "Selamat Sore"
        else -> "Selamat Malam"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(TempoIndigo, TempoPurple)
                )
            )
            .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 28.dp)
    ) {
        Column {
            Text(
                text = "⏱ Schedule Organizer",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "Atur Harimu, Tingkatkan Produktivitasmu",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "$greeting, ${profile?.name ?: "Rizky"} 👋",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TimeChip(text = dateStr)
                TimeChip(text = timeStr)
            }
        }
    }
}

@Composable
fun TimeChip(text: String) {
    Surface(
        color = Color.White.copy(alpha = 0.15f),
        shape = RoundedCornerShape(20.dp)
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun DailyNotesPreview(note: String, onOpenNotes: () -> Unit) {
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .clickable { onOpenNotes() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "📝", fontSize = 18.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Catatan Harian", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (note.isBlank()) "Tulis catatan harianmu di halaman Notes." else note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Ketuk untuk membuka Notes",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun ConsistencySection(count: Int) {
    Card(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = "🔥", fontSize = 32.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$count",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Hari Produktif Berturut-turut",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val activeDots = count % 7.let { if (it == 0 && count > 0) 7 else it }
                    repeat(7) { index ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (index < activeDots) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }
            }
            Text(
                text = "\"Konsistensi adalah kunci.\"",
                modifier = Modifier.width(120.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                textAlign = TextAlign.End,
                lineHeight = 14.sp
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val minutes = time / 60
                val seconds = time % 60
                Text(
                    text = String.format("%02d:%02d", minutes, seconds),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
                Text(text = "Fokus Session", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                ) {
                    Text(if (isRunning) "⏸" else "▶", color = Color.White, fontSize = 16.sp)
                }
                IconButton(
                    onClick = onReset,
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                ) {
                    Text("↺", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                }
                Surface(
                    modifier = Modifier
                        .height(36.dp)
                        .clickable { onAdjustDuration() },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text("${durationMinutes}m", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun MataKuliahSection(courses: List<com.wannn120.scheduleorganizer.data.entity.Course>, selectedCourseId: Long?, onCourseSelected: (Long?) -> Unit) {
    Column {
        Text(
            text = "📚 Kategori",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                SubjectChip(
                    name = "Semua",
                    isActive = selectedCourseId == null,
                    onClick = { onCourseSelected(null) }
                )
            }
            items(courses) { course ->
                SubjectChip(
                    name = course.name,
                    isActive = selectedCourseId == course.id,
                    color = Color(course.color),
                    onClick = { onCourseSelected(course.id) }
                )
            }
        }
    }
}

@Composable
fun SubjectChip(name: String, isActive: Boolean, color: Color? = null, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = if (isActive) (color ?: MaterialTheme.colorScheme.primary) else Color.Transparent,
        border = if (isActive) null else BorderStroke(2.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = name,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ScheduleItem(schedule: Schedule, onDelete: () -> Unit, onEdit: () -> Unit, onToggleActive: (Boolean) -> Unit, onAdhere: () -> Unit) {
    val categoryColor = when (schedule.category.lowercase()) {
        "study" -> TempoIndigo
        "class" -> TempoViolet
        "sport" -> TempoGreen
        "rest" -> TempoAmber
        "personal" -> TempoPink
        else -> TempoIndigo
    }

    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box {
            // Left colored border
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .align(Alignment.CenterStart)
                    .background(categoryColor)
            )

            Row(
                modifier = Modifier
                    .padding(14.dp)
                    .padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.width(72.dp)) {
                    val timeParts = schedule.time.split(":")
                    val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: 0
                    val amPm = if (hour < 12) "AM" else "PM"
                    Text(
                        text = schedule.time,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = amPm,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = schedule.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = schedule.category,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        val activeDays = schedule.days.split(",").mapNotNull { it.trim().toIntOrNull() }
                        listOf("M", "S", "S", "R", "K", "J", "S").forEachIndexed { index, label ->
                            val isDayActive = activeDays.contains(if (index == 0) 7 else index)
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (isDayActive) categoryColor else MaterialTheme.colorScheme.background),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDayActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Switch(
                        checked = schedule.isActive,
                        onCheckedChange = onToggleActive,
                        modifier = Modifier.scale(0.8f)
                    )
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = TempoRed.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                        }
                    }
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
