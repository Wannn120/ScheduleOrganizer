package com.wannn120.scheduleorganizer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wannn120.scheduleorganizer.data.entity.Task
import com.wannn120.scheduleorganizer.ui.MainViewModel
import com.wannn120.scheduleorganizer.ui.component.EditTaskDialog
import com.wannn120.scheduleorganizer.util.AlarmScheduler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.BorderStroke
import com.wannn120.scheduleorganizer.ui.theme.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Calendar

@Composable
fun TugasScreen(viewModel: MainViewModel) {
    val tasks by viewModel.allTasks.collectAsState()
    val courses by viewModel.allCourses.collectAsState()
    val selectedCourseId by viewModel.selectedCourseId
    val context = LocalContext.current
    var editingTask by remember { mutableStateOf<Task?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val filteredTasks = if (selectedCourseId == null) {
        tasks
    } else {
        tasks.filter { it.courseId == selectedCourseId }
    }

    val activeTasks = filteredTasks.filter { !it.isCompleted }.sortedBy { it.dueDate }
    val completedTasks = filteredTasks.filter { it.isCompleted }.sortedByDescending { it.dueDate }

    val removingMap = remember { mutableStateMapOf<Long, Boolean>() }
    var confirmDeleteTask by remember { mutableStateOf<Task?>(null) }

    editingTask?.let { task ->
        EditTaskDialog(viewModel = viewModel, task = task, onDismiss = { editingTask = null }, snackbarHostState = snackbarHostState)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            HeaderSectionTugas()
        }
        item {
            MataKuliahSectionTugas(
                courses = courses,
                selectedCourseId = selectedCourseId,
                onCourseSelected = { viewModel.selectedCourseId.value = it }
            )
        }
        item {
            Text(
                text = "📌 Semua Tugas",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        
        if (activeTasks.isEmpty()) {
            item {
                EmptyStateView(icon = "🎉", message = "Semua tugas selesai!")
            }
        } else {
            items(activeTasks) { task ->
                val isVisible = removingMap[task.id] != true
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { it / 4 }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it / 4 })
                ) {
                    TaskItem(
                        task = task,
                        course = courses.find { it.id == task.courseId },
                        onToggle = { viewModel.updateTask(task.copy(isCompleted = !task.isCompleted)) },
                        onEdit = { editingTask = task },
                        onDelete = { confirmDeleteTask = task }
                    )
                }
            }
        }
        
        item {
            Text(
                text = "✅ Selesai",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.outlineVariant,
                fontSize = 13.sp
            )
        }
        
        if (completedTasks.isEmpty()) {
            item {
                EmptyStateView(icon = "📋", message = "Belum ada tugas selesai.")
            }
        } else {
            items(completedTasks) { task ->
                val isVisible = removingMap[task.id] != true
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { it / 4 }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it / 4 })
                ) {
                    TaskItem(
                        task = task,
                        course = courses.find { it.id == task.courseId },
                        onToggle = { viewModel.updateTask(task.copy(isCompleted = !task.isCompleted)) },
                        onEdit = { editingTask = task },
                        onDelete = { confirmDeleteTask = task }
                    )
                }
            }
        }
        item {
            Spacer(modifier = Modifier.height(100.dp))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }

    confirmDeleteTask?.let { task ->
        AlertDialog(
            onDismissRequest = { confirmDeleteTask = null },
            title = { Text("Konfirmasi Hapus") },
            text = { Text("Hapus tugas '${task.title}'?") },
            confirmButton = {
                Button(onClick = {
                    confirmDeleteTask = null
                    coroutineScope.launch {
                        removingMap[task.id] = true
                        kotlinx.coroutines.delay(300)
                        AlarmScheduler.cancelTaskReminder(context, task.id)
                        viewModel.deleteTask(task)
                        val result = snackbarHostState.showSnackbar("Tugas '${task.title}' dihapus", actionLabel = "Urungkan")
                        if (result == SnackbarResult.ActionPerformed) {
                            val newId = viewModel.insertTask(task.title, task.courseId, task.dueDate, task.priority)
                            val restored = task.copy(id = newId)
                            AlarmScheduler.scheduleTaskReminder(context, restored)
                        }
                        removingMap.remove(task.id)
                    }
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTask = null }) { Text("Kembali") }
            }
        )
    }
}

@Composable
fun EmptyStateView(icon: String, message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = icon, fontSize = 48.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun HeaderSectionTugas() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(TempoIndigo, TempoPurple)
                )
            )
            .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 20.dp)
    ) {
        Column {
            Text(
                text = "✅ Tugas",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "Diurutkan berdasarkan deadline terdekat",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun MataKuliahSectionTugas(courses: List<com.wannn120.scheduleorganizer.data.entity.Course>, selectedCourseId: Long?, onCourseSelected: (Long?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SubjectChip(name = "Semua", isActive = selectedCourseId == null, onClick = { onCourseSelected(null) })
        }
        items(courses) { course ->
            SubjectChip(name = course.name, isActive = selectedCourseId == course.id, color = Color(course.color), onClick = { onCourseSelected(course.id) })
        }
    }
}

@Composable
fun TaskItem(
    task: Task,
    course: com.wannn120.scheduleorganizer.data.entity.Course?,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val priorityColor = when (task.priority) {
        2 -> TempoRed
        1 -> TempoAmber
        else -> TempoGreen
    }
    
    val now = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    val diff = (task.dueDate - now) / (1000 * 60 * 60 * 24)
    val (countdownText, countdownStyle) = when {
        diff < 0 -> "Terlambat ${Math.abs(diff)}h" to (RedPriorityBg to TempoRed)
        diff == 0L -> "Hari ini!" to (AmberPriorityBg to TempoAmber)
        diff <= 3 -> "${diff}h lagi" to (RedPriorityBg to TempoRed)
        else -> "${diff} hari lagi" to (GreenPriorityBg to TempoGreen)
    }

    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (task.isCompleted) 0.5f else 1f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(priorityColor)
            )
            Spacer(modifier = Modifier.width(12.dp))
            
            Surface(
                modifier = Modifier
                    .size(22.dp)
                    .clickable { onToggle() },
                shape = RoundedCornerShape(7.dp),
                color = if (task.isCompleted) TempoIndigo else Color.Transparent,
                border = if (task.isCompleted) null else BorderStroke(2.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                if (task.isCompleted) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                
                Row(
                    modifier = Modifier.padding(top = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val courseColor = course?.let { Color(it.color) } ?: TempoIndigo
                    Surface(
                        color = courseColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = course?.name ?: "Personal",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = courseColor
                        )
                    }
                    
                    Text(
                        text = "📅 ${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(task.dueDate)}",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    if (!task.isCompleted) {
                        Surface(
                            color = countdownStyle.first,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = countdownText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = countdownStyle.second
                            )
                        }
                    }
                }
            }
            
            IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                Text("×", fontSize = 18.sp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}
