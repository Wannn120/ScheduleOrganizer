package com.example.scheduleorganizer.ui.screen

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
import com.example.scheduleorganizer.data.entity.Task
import com.example.scheduleorganizer.ui.MainViewModel
import com.example.scheduleorganizer.ui.component.EditTaskDialog
import com.example.scheduleorganizer.util.AlarmScheduler
import java.text.SimpleDateFormat
import java.util.Locale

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

    val sortedActiveTasks = filteredTasks
        .filter { !it.isCompleted }
        .sortedWith(compareByDescending<Task> { it.priority }.thenBy { it.dueDate })
        .groupBy { it.priority }

    val sortedCompletedTasks = filteredTasks
        .filter { it.isCompleted }
        .sortedWith(compareByDescending<Task> { it.priority }.thenBy { it.dueDate })

    val priorityLabel = mapOf(2 to "Prioritas Tinggi", 1 to "Prioritas Sedang", 0 to "Prioritas Rendah")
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
                fontWeight = FontWeight.Bold
            )
        }
        for (priority in listOf(2, 1, 0)) {
            val tasksForPriority = sortedActiveTasks[priority].orEmpty()
            if (tasksForPriority.isNotEmpty()) {
                item {
                    Text(
                        text = priorityLabel[priority] ?: "Prioritas",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(tasksForPriority) { task ->
                    val isVisible = removingMap[task.id] != true
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = fadeIn() + slideInHorizontally(initialOffsetX = { it / 4 }),
                        exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it / 4 })
                    ) {
                        TaskItem(
                            task = task,
                            courseName = courses.find { it.id == task.courseId }?.name,
                            onToggle = { viewModel.updateTask(task.copy(isCompleted = !task.isCompleted)) },
                            onEdit = { editingTask = task },
                            onDelete = { confirmDeleteTask = task }
                        )
                    }
                }
            }
        }
        item {
            Text(
                text = "✅ Selesai",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.Bold,
                color = Color.Gray
            )
        }
        val completedTasks = sortedCompletedTasks
        if (completedTasks.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(text = "Tidak ada tugas.", color = Color.Gray)
                }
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
                            courseName = courses.find { it.id == task.courseId }?.name,
                            onToggle = { viewModel.updateTask(task.copy(isCompleted = !task.isCompleted)) },
                            onEdit = { editingTask = task },
                            onDelete = { confirmDeleteTask = task }
                        )
                    }
                }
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
                        // wait for animation to play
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
fun HeaderSectionTugas() {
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
        Text(
            text = "Tugas",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}

@Composable
fun MataKuliahSectionTugas(courses: List<com.example.scheduleorganizer.data.entity.Course>, selectedCourseId: Long?, onCourseSelected: (Long?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(16.dp),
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

@Composable
fun TaskItem(
    task: Task,
    courseName: String?,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = task.isCompleted, onClick = onToggle)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = task.title, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(text = courseName ?: "Personal", color = Color.White, fontSize = 10.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Priority: ${if (task.priority == 0) "Rendah" else if (task.priority == 1) "Sedang" else "Tinggi"}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Deadline: ${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(task.dueDate)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit Tugas")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus Tugas", tint = Color.Red)
            }
        }
    }
}
