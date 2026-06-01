package com.example.scheduleorganizer.ui.screen

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.scheduleorganizer.ui.MainViewModel
import com.example.scheduleorganizer.ui.component.ManageCoursesDialog
import com.example.scheduleorganizer.util.AlarmPreferences
import com.example.scheduleorganizer.util.AISettings
import com.example.scheduleorganizer.util.ConsistencyManager

@Composable
fun ProfilScreen(viewModel: MainViewModel) {
    val userProfile by viewModel.userProfile.collectAsState()
    val tasks by viewModel.allTasks.collectAsState()
    
    var showNameDialog by remember { mutableStateOf(false) }
    var showCourseDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var showFocusDurationDialog by remember { mutableStateOf(false) }
    var showAIConfigDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val alarmSounds = remember { mutableStateListOf<Pair<String, Uri>>() }
    var currentSoundLabel by remember { mutableStateOf(AlarmPreferences.getAlarmSoundTitle(context)) }
    var selectedSoundUri by remember { mutableStateOf(AlarmPreferences.getAlarmSoundUri(context)) }

    LaunchedEffect(Unit) {
        val ringtoneManager = RingtoneManager(context).apply {
            setType(RingtoneManager.TYPE_ALARM)
        }
        val cursor = ringtoneManager.cursor
        while (cursor.moveToNext()) {
            val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) ?: "Suara Alarm"
            val uri = ringtoneManager.getRingtoneUri(cursor.position)
            if (uri != null) {
                alarmSounds.add(title to uri)
            }
        }
        cursor.close()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportData(it) }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importData(it) }
    }

    val exportChatLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportChatHistory(context, it) }
    }

    val importChatLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importChatHistory(context, it) }
    }

    if (showNameDialog) {
        var newName by remember { mutableStateOf(userProfile?.name ?: "") }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Ubah Nama") },
            text = {
                TextField(value = newName, onValueChange = { newName = it }, label = { Text("Nama Baru") })
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.insertUserProfile(newName)
                    showNameDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Kembali") }
            }
        )
    }

    if (showCourseDialog) {
        ManageCoursesDialog(viewModel) { showCourseDialog = false }
    }

    if (showSoundDialog) {
        AlertDialog(
            onDismissRequest = { showSoundDialog = false },
            title = { Text("Pilih Suara Alarm") },
            text = {
                Column {
                    alarmSounds.forEach { (title, uri) ->
                        ListItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedSoundUri = uri
                                    AlarmPreferences.setAlarmSoundUri(context, uri)
                                    currentSoundLabel = title
                                    showSoundDialog = false
                                },
                            headlineContent = { Text(title) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSoundDialog = false }) {
                    Text("Kembali")
                }
            }
        )
    }

    if (showFocusDurationDialog) {
        var durationInput by remember { mutableStateOf(viewModel.focusDuration.value.toString()) }
        AlertDialog(
            onDismissRequest = { showFocusDurationDialog = false },
            title = { Text("Durasi Fokus") },
            text = {
                Column {
                    Text("Atur durasi fokus dalam menit (1-120):")
                    Spacer(modifier = Modifier.height(12.dp))
                    TextField(
                        value = durationInput,
                        onValueChange = { durationInput = it },
                        label = { Text("Menit") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = android.text.InputType.TYPE_NUMBER_FLAG_SIGNED.let {
                            androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                        }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val duration = durationInput.toIntOrNull() ?: 25
                    viewModel.setFocusDuration(duration)
                    showFocusDurationDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showFocusDurationDialog = false }) { Text("Kembali") }
            }
        )
    }

    if (showAIConfigDialog) {
        var selectedProvider by remember { mutableStateOf(AISettings.getProvider(context)) }
        var apiKeyInput by remember { mutableStateOf(AISettings.getApiKey(context)) }
        var modelInput by remember { mutableStateOf(AISettings.getModel(context)) }

        AlertDialog(
            onDismissRequest = { showAIConfigDialog = false },
            title = { Text("Konfigurasi AI Assistant") },
            text = {
                Column {
                    Text("Pilih provider:" )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        if (selectedProvider == AISettings.Provider.LOCAL) {
                            Button(onClick = { selectedProvider = AISettings.Provider.LOCAL }) { Text("Local") }
                        } else {
                            OutlinedButton(onClick = { selectedProvider = AISettings.Provider.LOCAL }) { Text("Local") }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (selectedProvider == AISettings.Provider.OPENAI) {
                            Button(onClick = { selectedProvider = AISettings.Provider.OPENAI }) { Text("OpenAI") }
                        } else {
                            OutlinedButton(onClick = { selectedProvider = AISettings.Provider.OPENAI }) { Text("OpenAI") }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (selectedProvider == AISettings.Provider.OPENAI) {
                        Text("API Key:" )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(value = apiKeyInput, onValueChange = { apiKeyInput = it }, label = { Text("OpenAI API Key") }, singleLine = true)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Model (opsional):")
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(value = modelInput, onValueChange = { modelInput = it }, label = { Text("Model e.g. gpt-3.5-turbo") }, singleLine = true)
                    } else {
                        Text("Local fallback akan digunakan (offline, respons terbatas).", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    AISettings.setProvider(context, selectedProvider)
                    if (selectedProvider == AISettings.Provider.OPENAI) {
                        AISettings.setApiKey(context, apiKeyInput)
                        AISettings.setModel(context, modelInput.ifBlank { "gpt-3.5-turbo" })
                    }
                    showAIConfigDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAIConfigDialog = false }) { Text("Kembali") }
            }
        )
    }

    // show UI events (snackbars) from ViewModel
    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            HeaderSectionProfil(userProfile?.name ?: "Pengguna")
        }
        item {
            val context = LocalContext.current
            ProfilSummarySection(
                consistency = ConsistencyManager.getCurrentStreak(context),
                totalTasks = tasks.size,
                completed = tasks.filter { it.isCompleted }.size,
                bestStreak = ConsistencyManager.getBestStreak(context)
            )
        }
        item {
            Card(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box { SnackbarHost(hostState = snackbarHostState) }
                Column {
                    ProfileMenuItem(icon = Icons.Default.Edit, label = "Ubah Nama") { 
                        showNameDialog = true
                    }
                    HorizontalDivider()
                    ProfileMenuItem(icon = Icons.Default.Book, label = "Kelola Mata Kuliah") { 
                        showCourseDialog = true
                    }
                    HorizontalDivider()
                    ProfileMenuItem(
                        icon = if (viewModel.themeMode.value == 2) Icons.Default.BrightnessHigh else Icons.Default.Brightness4, 
                        label = "Mode: ${when(viewModel.themeMode.value) { 1 -> "Terang" 2 -> "Gelap" else -> "Sistem" }}"
                    ) { 
                        viewModel.themeMode.value = (viewModel.themeMode.value + 1) % 3
                    }
                    HorizontalDivider()
                    ProfileMenuItem(icon = Icons.Default.Backup, label = "Backup Data") {
                        exportLauncher.launch("schedule_organizer_backup.json")
                    }
                    HorizontalDivider()
                    ProfileMenuItem(icon = Icons.Default.Restore, label = "Import Data") {
                        importLauncher.launch(arrayOf("application/json"))
                    }
                    HorizontalDivider()
                    ProfileMenuItem(icon = Icons.Default.Backup, label = "Export Chat History") {
                        exportChatLauncher.launch("chat_history.json")
                    }
                    HorizontalDivider()
                    ProfileMenuItem(icon = Icons.Default.Restore, label = "Import Chat History") {
                        importChatLauncher.launch(arrayOf("application/json"))
                    }
                    HorizontalDivider()
                    ProfileMenuItem(icon = Icons.Default.Notifications, label = "Suara Alarm: $currentSoundLabel") {
                        showSoundDialog = true
                    }
                    HorizontalDivider()
                    ProfileMenuItem(icon = Icons.Default.Timer, label = "Durasi Fokus: ${viewModel.focusDuration.value} menit") {
                        showFocusDurationDialog = true
                    }
                    HorizontalDivider()
                    ProfileMenuItem(icon = Icons.Default.ChatBubble, label = "AI Assistant: ${AISettings.getProvider(context).name}") {
                        showAIConfigDialog = true
                    }
                    HorizontalDivider()
                    ProfileMenuItem(icon = Icons.Default.Refresh, label = "Reset Data", color = Color.Red) {
                        viewModel.resetData()
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderSectionProfil(name: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.White)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Preferensi", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = name, color = Color.White.copy(alpha = 0.9f), fontSize = 18.sp)
        }
    }
}

@Composable
fun ProfilSummarySection(consistency: Int, totalTasks: Int, completed: Int, bestStreak: Int) {
    Card(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .offset(y = (-40).dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfilSummaryItem(value = "$consistency", label = "Konsisten")
                ProfilSummaryItem(value = "$totalTasks", label = "Total Tugas")
                ProfilSummaryItem(value = "$completed", label = "Selesai")
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "Rekor konsistensi terbaik: $bestStreak hari", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ProfilSummaryItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ProfileMenuItem(icon: ImageVector, label: String, color: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = label, color = color, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
    }
}
