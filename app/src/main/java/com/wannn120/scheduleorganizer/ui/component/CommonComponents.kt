package com.wannn120.scheduleorganizer.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import android.app.DatePickerDialog
import androidx.compose.runtime.*
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.wannn120.scheduleorganizer.data.entity.Schedule
import com.wannn120.scheduleorganizer.data.entity.Task
import com.wannn120.scheduleorganizer.ui.MainViewModel
import com.wannn120.scheduleorganizer.util.AlarmScheduler
import com.wannn120.scheduleorganizer.util.TimePickerUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AddScheduleDialog(viewModel: MainViewModel, onDismiss: () -> Unit, snackbarHostState: SnackbarHostState? = null) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Personal") }
    var time by remember { mutableStateOf("08:00") }
    val selectedDays = remember { mutableStateListOf(1, 2, 3, 4, 5) }
    val courses by viewModel.allCourses.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val dayNames = listOf("S", "S", "R", "K", "J", "S", "M")
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Jadwal") },
        text = {
            Column(modifier = Modifier.verticalScroll(scrollState)) {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Kegiatan") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("Kategori / Mata Kuliah:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = category == "Personal",
                            onClick = { category = "Personal" },
                            label = { Text("Personal") }
                        )
                    }
                    items(courses) { course ->
                        FilterChip(
                            selected = category == course.name,
                            onClick = { category = course.name },
                            label = { Text(course.name) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Waktu:", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = {
                        TimePickerUtils.showTimePicker(context, time) { time = it }
                    }) {
                        Text(time, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Hari:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayNames.forEachIndexed { index, name ->
                        val dayNum = index + 1
                        val isSelected = selectedDays.contains(dayNum)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selectedDays.remove(dayNum) else selectedDays.add(dayNum)
                            },
                            label = { Text(name) },
                            shape = CircleShape,
                            modifier = Modifier.width(40.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && selectedDays.isNotEmpty()) {
                        coroutineScope.launch {
                            val scheduleId = viewModel.insertSchedule(title, category, time, selectedDays.sorted().joinToString(","))
                            val newSchedule = Schedule(id = scheduleId, title = title, category = category, time = time, days = selectedDays.sorted().joinToString(","))
                            AlarmScheduler.scheduleScheduleReminders(context, newSchedule)
                            snackbarHostState?.let { it.showSnackbar("Jadwal '${newSchedule.title}' ditambahkan") }
                            onDismiss()
                        }
                    }
                },
                enabled = title.isNotBlank() && selectedDays.isNotEmpty()
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
            }) { Text("Kembali") }
        }
    )
}

@Composable
fun AddTaskDialog(viewModel: MainViewModel, onDismiss: () -> Unit, snackbarHostState: SnackbarHostState? = null) {
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(0) }
    var selectedCourse by remember { mutableStateOf<Long?>(null) }
    val courses by viewModel.allCourses.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val calendar = remember { Calendar.getInstance() }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    var selectedDate by remember { mutableStateOf(dateFormat.format(calendar.time)) }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Tugas") },
        text = {
            Column(modifier = Modifier.verticalScroll(scrollState)) {
                TextField(value = title, onValueChange = { title = it }, label = { Text("Judul Tugas") })
                Spacer(modifier = Modifier.height(8.dp))
                Text("Kategori:")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = selectedCourse == null, onClick = { selectedCourse = null }, label = { Text("Personal") })
                    }
                    items(courses) { course ->
                        FilterChip(selected = selectedCourse == course.id, onClick = { selectedCourse = course.id }, label = { Text(course.name) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Deadline: $selectedDate")
                TextButton(onClick = {
                    DatePickerDialog(
                        context,
                        { _, year, month, dayOfMonth ->
                            calendar.set(year, month, dayOfMonth)
                            selectedDate = dateFormat.format(calendar.time)
                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }) {
                    Text("Pilih Tanggal")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Prioritas: ${if (priority == 0) "Rendah" else if (priority == 1) "Sedang" else "Tinggi"}")
                Slider(value = priority.toFloat(), onValueChange = { priority = it.toInt() }, valueRange = 0f..2f, steps = 1)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    calendar.set(Calendar.HOUR_OF_DAY, 8)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    val dueTimestamp = calendar.timeInMillis
                    coroutineScope.launch {
                        val taskId = viewModel.insertTask(title, selectedCourse, dueTimestamp, priority)
                        val newTask = Task(id = taskId, title = title, courseId = selectedCourse, dueDate = dueTimestamp, priority = priority)
                        AlarmScheduler.scheduleTaskReminder(context, newTask)
                        snackbarHostState?.let { it.showSnackbar("Tugas '${newTask.title}' ditambahkan") }
                        onDismiss()
                    }
                }
            }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
                if (snackbarHostState != null) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Penambahan dibatalkan")
                    }
                }
            }) { Text("Kembali") }
        }
    )
}

@Composable
fun EditTaskDialog(viewModel: MainViewModel, task: Task, onDismiss: () -> Unit, snackbarHostState: SnackbarHostState? = null) {
    var title by remember { mutableStateOf(task.title) }
    var priority by remember { mutableStateOf(task.priority) }
    var selectedCourse by remember { mutableStateOf(task.courseId) }
    val courses by viewModel.allCourses.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val calendar = remember { Calendar.getInstance().apply { timeInMillis = task.dueDate } }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    var selectedDate by remember { mutableStateOf(dateFormat.format(calendar.time)) }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Tugas") },
        text = {
            Column(modifier = Modifier.verticalScroll(scrollState)) {
                TextField(value = title, onValueChange = { title = it }, label = { Text("Judul Tugas") })
                Spacer(modifier = Modifier.height(8.dp))
                Text("Kategori:")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = selectedCourse == null, onClick = { selectedCourse = null }, label = { Text("Personal") })
                    }
                    items(courses) { course ->
                        FilterChip(selected = selectedCourse == course.id, onClick = { selectedCourse = course.id }, label = { Text(course.name) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Deadline: $selectedDate")
                TextButton(onClick = {
                    DatePickerDialog(
                        context,
                        { _, year, month, dayOfMonth ->
                            calendar.set(year, month, dayOfMonth)
                            selectedDate = dateFormat.format(calendar.time)
                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }) {
                    Text("Pilih Tanggal")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Prioritas: ${if (priority == 0) "Rendah" else if (priority == 1) "Sedang" else "Tinggi"}")
                Slider(value = priority.toFloat(), onValueChange = { priority = it.toInt() }, valueRange = 0f..2f, steps = 1)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    calendar.set(Calendar.HOUR_OF_DAY, 8)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    val dueTimestamp = calendar.timeInMillis
                    coroutineScope.launch {
                        val updatedTask = task.copy(title = title, courseId = selectedCourse, dueDate = dueTimestamp, priority = priority)
                        AlarmScheduler.cancelTaskReminder(context, task.id)
                        viewModel.updateTask(updatedTask)
                        AlarmScheduler.scheduleTaskReminder(context, updatedTask)
                        snackbarHostState?.let { it.showSnackbar("Tugas '${updatedTask.title}' berhasil diubah") }
                        onDismiss()
                    }
                }
            }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kembali") }
        }
    )
}

@Composable
fun EditScheduleDialog(viewModel: MainViewModel, schedule: Schedule, onDismiss: () -> Unit, snackbarHostState: SnackbarHostState? = null) {
    var title by remember { mutableStateOf(schedule.title) }
    var category by remember { mutableStateOf(schedule.category) }
    var time by remember { mutableStateOf(schedule.time) }
    val selectedDays = remember { mutableStateListOf<Int>().apply { addAll(schedule.days.split(",").mapNotNull { it.toIntOrNull() }) } }
    val courses by viewModel.allCourses.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val dayNames = listOf("S", "S", "R", "K", "J", "S", "M")
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Jadwal") },
        text = {
            Column(modifier = Modifier.verticalScroll(scrollState)) {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Kegiatan") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("Kategori / Mata Kuliah:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = category == "Personal",
                            onClick = { category = "Personal" },
                            label = { Text("Personal") }
                        )
                    }
                    items(courses) { course ->
                        FilterChip(
                            selected = category == course.name,
                            onClick = { category = course.name },
                            label = { Text(course.name) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Waktu:", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = {
                        TimePickerUtils.showTimePicker(context, time) { time = it }
                    }) {
                        Text(time, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Hari:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayNames.forEachIndexed { index, name ->
                        val dayNum = index + 1
                        val isSelected = selectedDays.contains(dayNum)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selectedDays.remove(dayNum) else selectedDays.add(dayNum)
                            },
                            label = { Text(name) },
                            shape = CircleShape,
                            modifier = Modifier.width(40.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank() && selectedDays.isNotEmpty()) {
                    coroutineScope.launch {
                        val updatedSchedule = schedule.copy(
                            title = title,
                            category = category,
                            time = time,
                            days = selectedDays.sorted().joinToString(",")
                        )
                        AlarmScheduler.cancelScheduleReminders(context, schedule.id)
                        viewModel.updateSchedule(updatedSchedule)
                        AlarmScheduler.scheduleScheduleReminders(context, updatedSchedule)
                        snackbarHostState?.let { it.showSnackbar("Jadwal '${updatedSchedule.title}' berhasil diubah") }
                        onDismiss()
                    }
                }
            }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kembali") }
        }
    )
}

@Composable
fun ManageCoursesDialog(viewModel: MainViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    val courses by viewModel.allCourses.collectAsState()
    val colors = listOf(Color.Red, Color.Blue, Color.Green, Color.Yellow, Color.Magenta, Color.Cyan)
    var selectedColor by remember { mutableStateOf(colors[0]) }
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kelola Kategori") },
        text = {
            Column(modifier = Modifier.verticalScroll(scrollState)) {
                TextField(value = name, onValueChange = { name = it }, label = { Text("Nama Kategori") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(colors) { color ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedColor = color }
                                .padding(4.dp)
                        ) {
                            if (selectedColor == color) {
                                Box(modifier = Modifier.fillMaxSize().clip(CircleShape).background(Color.White.copy(alpha = 0.5f)))
                            }
                        }
                    }
                }
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.insertCourse(name, selectedColor.toArgb())
                        name = ""
                    }
                }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("Tambah Kategori")
                }
                HorizontalDivider()
                Text("Daftar Kategori:", style = MaterialTheme.typography.labelLarge)
                courses.forEach { course ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(course.color)))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(course.name, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.deleteCourse(course) }) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Selesai") }
        }
    )
}
